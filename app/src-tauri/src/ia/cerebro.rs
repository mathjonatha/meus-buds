use super::ligacao::{acha, escondido};
use super::texto;
use b4_windows::web;
use serde_json::{json, Value};
use std::io::{BufRead, BufReader, Write};
use std::path::PathBuf;
use std::process::{Child, ChildStdin, Stdio};
use std::sync::atomic::{AtomicBool, Ordering::Relaxed};
use std::sync::mpsc::{channel, Receiver, RecvTimeoutError};
use std::time::{Duration, Instant};

const LIMITE: Duration = Duration::from_secs(75);
const PASSO: Duration = Duration::from_millis(80);
const OLLAMA: &str = "http://127.0.0.1:11434";
const LMSTUDIO: &str = "http://127.0.0.1:1234";
const LEMBRA: usize = 12;

#[derive(Debug, Clone, PartialEq)]
pub enum Papel {
    Classifica,
    Conversa,
    Traduz { de: &'static str, para: &'static str },
    Sugere { idioma: &'static str },
    Gravacao { idioma: &'static str },
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Falha {
    SemPrograma,
    Parou,
    Demorou,
    Recusou,
}

struct Claude {
    filho: Child,
    escreve: ChildStdin,
    le: Receiver<Value>,
}

impl Drop for Claude {
    fn drop(&mut self) {
        let _ = self.filho.kill();
        let _ = self.filho.wait();
    }
}

enum Jeito {
    Claude(Box<Claude>),
    Codex(PathBuf),
    Local { base: &'static str, modelo: String },
}

pub struct Cerebro {
    pub papel: Papel,
    jeito: Jeito,
    sistema: String,
    falas: Vec<(&'static str, String)>,
}

fn pasta() -> PathBuf {
    let p = std::env::temp_dir().join("meus-buds-ia");
    let _ = std::fs::create_dir_all(&p);
    p
}

fn sistema(p: &Papel, com_ferramentas: bool) -> String {
    match p {
        Papel::Classifica => texto("classifica").into(),
        Papel::Conversa => texto(if com_ferramentas { "conversa" } else { "conversa_sem_ferramentas" }).into(),
        Papel::Traduz { de, para } => texto("traduz").replace("{de}", de).replace("{para}", para),
        Papel::Gravacao { idioma } => texto("gravacao").replace("{idioma}", idioma),
        Papel::Sugere { idioma } => texto("sugere").replace("{idioma}", idioma),
    }
}

fn abre_claude(papel: &Papel, sistema: &str) -> Option<Claude> {
    let mut c = escondido(&acha("claude")?);
    let modelo = if matches!(papel, Papel::Classifica | Papel::Traduz { .. }) { "haiku" } else { "sonnet" };
    c.args(["-p", "--model", modelo, "--setting-sources", "", "--strict-mcp-config", "--no-session-persistence"]);
    c.args(["--input-format", "stream-json", "--output-format", "stream-json", "--verbose", "--system-prompt", sistema]);
    if *papel == Papel::Conversa {
        let eu = std::env::current_exe().ok()?.display().to_string();
        let servidores = json!({ "mcpServers": { "meus-buds": { "command": eu, "args": ["--mcp"] } } }).to_string();
        c.args(["--tools", "WebSearch", "--allowedTools", "WebSearch,mcp__meus-buds", "--mcp-config", &servidores]);
    } else {
        c.args(["--tools", ""]);
    }
    let mut filho = c.current_dir(pasta()).stdin(Stdio::piped()).stdout(Stdio::piped()).stderr(Stdio::null()).spawn().ok()?;
    let (escreve, saida) = (filho.stdin.take()?, filho.stdout.take()?);
    let (tx, le) = channel();
    std::thread::spawn(move || {
        for l in BufReader::new(saida).lines().map_while(Result::ok) {
            if let Some(v) = serde_json::from_str::<Value>(&l).ok().filter(|v| v["type"] == "result") {
                if tx.send(v).is_err() {
                    return;
                }
            }
        }
    });
    Some(Claude { filho, escreve, le })
}

fn modelo_local(base: &str) -> Option<String> {
    let v: Value = serde_json::from_str(&web::busca(&format!("{base}/v1/models"))?).ok()?;
    let l = v["data"].as_array()?;
    l.iter().filter_map(|m| m["id"].as_str()).find(|m| !m.contains("embed")).map(String::from)
}

impl Cerebro {
    pub fn novo(tipo: &str, papel: Papel) -> Result<Self, Falha> {
        let com_ferramentas = tipo == "claude_code";
        let sistema = sistema(&papel, com_ferramentas);
        let jeito = match tipo {
            "claude_code" => abre_claude(&papel, &sistema).map(|c| Jeito::Claude(Box::new(c))),
            "codex" => acha("codex").map(Jeito::Codex),
            "ollama" => modelo_local(OLLAMA).map(|modelo| Jeito::Local { base: OLLAMA, modelo }),
            "lmstudio" => modelo_local(LMSTUDIO).map(|modelo| Jeito::Local { base: LMSTUDIO, modelo }),
            _ => None,
        };
        Ok(Self { papel, jeito: jeito.ok_or(Falha::SemPrograma)?, sistema, falas: Vec::new() })
    }

    pub fn pergunta(&mut self, fala: &str, para: &AtomicBool) -> Result<String, Falha> {
        let ate = Instant::now() + LIMITE;
        if let Jeito::Claude(c) = &mut self.jeito {
            return c.pergunta(fala, para, ate);
        }
        self.falas.push(("user", fala.into()));
        let r = match &self.jeito {
            Jeito::Codex(exe) => pelo_codex(exe, &self.sistema, &self.falas, para, ate),
            Jeito::Local { base, modelo } => pelo_local(base, modelo, &self.sistema, &self.falas, para, ate),
            Jeito::Claude(_) => Err(Falha::SemPrograma),
        };
        match &r {
            Ok(x) if matches!(self.papel, Papel::Conversa) => self.falas.push(("assistant", x.clone())),
            Ok(_) => self.falas.clear(),
            Err(_) => drop(self.falas.pop()),
        }
        let sobra = self.falas.len().saturating_sub(LEMBRA);
        self.falas.drain(..sobra);
        r
    }
}

impl Claude {
    fn pergunta(&mut self, fala: &str, para: &AtomicBool, ate: Instant) -> Result<String, Falha> {
        let m = json!({ "type": "user", "message": { "role": "user", "content": fala } });
        writeln!(self.escreve, "{m}").and_then(|()| self.escreve.flush()).map_err(|_| Falha::Recusou)?;
        loop {
            match self.le.recv_timeout(PASSO) {
                Ok(v) if v["is_error"] == true => return Err(Falha::Recusou),
                Ok(v) => return Ok(v["result"].as_str().unwrap_or_default().trim().into()),
                Err(RecvTimeoutError::Disconnected) => return Err(Falha::Recusou),
                Err(RecvTimeoutError::Timeout) if para.load(Relaxed) => return Err(Falha::Parou),
                Err(RecvTimeoutError::Timeout) if Instant::now() >= ate => return Err(Falha::Demorou),
                Err(RecvTimeoutError::Timeout) => {}
            }
        }
    }
}

fn pelo_codex(exe: &PathBuf, sistema: &str, falas: &[(&str, String)], para: &AtomicBool, ate: Instant) -> Result<String, Falha> {
    let saida = pasta().join(format!("codex-{}.txt", std::process::id()));
    let _ = std::fs::remove_file(&saida);
    let mut filho = escondido(exe)
        .args(["exec", "--skip-git-repo-check", "--sandbox", "read-only", "--output-last-message"])
        .arg(&saida)
        .arg("-")
        .current_dir(pasta())
        .stdin(Stdio::piped())
        .stdout(Stdio::null())
        .stderr(Stdio::null())
        .spawn()
        .map_err(|_| Falha::SemPrograma)?;
    let conversa: String = falas.iter().map(|(q, t)| format!("\n[{q}]\n{t}\n")).collect();
    if let Some(mut e) = filho.stdin.take() {
        let _ = write!(e, "{sistema}\n{conversa}");
    }
    let fim = loop {
        if let Ok(Some(s)) = filho.try_wait() {
            break s;
        }
        let parou = para.load(Relaxed);
        if parou || Instant::now() >= ate {
            let _ = filho.kill();
            let _ = filho.wait();
            return Err(if parou { Falha::Parou } else { Falha::Demorou });
        }
        std::thread::sleep(PASSO);
    };
    let r = std::fs::read_to_string(&saida).unwrap_or_default();
    let _ = std::fs::remove_file(&saida);
    (fim.success() && !r.trim().is_empty()).then(|| r.trim().into()).ok_or(Falha::Recusou)
}

fn pelo_local(base: &'static str, modelo: &str, sistema: &str, falas: &[(&str, String)], para: &AtomicBool, ate: Instant) -> Result<String, Falha> {
    let mensagens = std::iter::once(json!({ "role": "system", "content": sistema })).chain(falas.iter().map(|(q, t)| json!({ "role": q, "content": t })));
    let corpo = json!({ "model": modelo, "messages": mensagens.collect::<Value>(), "stream": false, "temperature": 0.3 }).to_string();
    let (tx, rx) = channel();
    std::thread::spawn(move || {
        b4_windows::inicia_com();
        let _ = tx.send(web::envia_json(&format!("{base}/v1/chat/completions"), &corpo));
    });
    loop {
        match rx.recv_timeout(PASSO) {
            Ok(r) => {
                let v: Value = r.and_then(|r| serde_json::from_str(&r).ok()).ok_or(Falha::Recusou)?;
                let t = v["choices"][0]["message"]["content"].as_str().unwrap_or_default();
                return Ok(sem_pensamento(t).trim().into());
            }
            Err(RecvTimeoutError::Disconnected) => return Err(Falha::Recusou),
            Err(_) if para.load(Relaxed) => return Err(Falha::Parou),
            Err(_) if Instant::now() >= ate => return Err(Falha::Demorou),
            Err(_) => {}
        }
    }
}

fn sem_pensamento(t: &str) -> &str {
    t.rsplit("</think>").next().unwrap_or(t)
}

pub fn json_da(resposta: &str) -> Option<Value> {
    let (a, b) = (resposta.find('{')?, resposta.rfind('}')?);
    serde_json::from_str(resposta.get(a..=b)?).ok()
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn acha_o_json_no_meio_da_conversa() {
        assert_eq!(json_da("Claro:\n```json\n{\"a\":{\"b\":1}}\n```"), Some(json!({"a": {"b": 1}})));
        assert_eq!((json_da("nada"), json_da("} {")), (None, None));
        assert_eq!(sem_pensamento("<think>hum</think>Oi"), "Oi");
    }

    #[test]
    #[ignore = "usa a conta do Claude Code"]
    fn o_claude_code_classifica_de_verdade() {
        let mut c = Cerebro::novo("claude_code", Papel::Classifica).unwrap();
        let p = AtomicBool::new(false);
        for (t, quer) in [("Clair de Lune, Claude Debussy", "classica"), ("Garota de Ipanema, Tom Jobim", "brasileira"), ("Interestelar, Trailer Oficial Dublado", "filme")] {
            let i = Instant::now();
            let r = c.pergunta(t, &p).unwrap();
            println!("{t}: {r} em {:?}", i.elapsed());
            assert_eq!(json_da(&r).unwrap()["categoria"], quer);
        }
    }
}
