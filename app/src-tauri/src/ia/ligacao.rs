use super::texto;
use serde::Serialize;
use serde_json::{json, Map, Value};
use std::os::windows::process::CommandExt;
use std::path::{Path, PathBuf};
use std::process::Command;

const NOME: &str = "meus-buds";
const COPIA: &str = "antes-do-meus-buds";
const SEM_JANELA: u32 = 0x0800_0000;
const PACOTE_DO_CLAUDE: &str = "Claude_pzs8sxrjxfjjc";

#[derive(Debug, Clone, PartialEq, Serialize)]
pub struct Programa {
    pub id: &'static str,
    pub nome: &'static str,
    pub ligado: bool,
    pub responde: bool,
    pub conta: Option<bool>,
}

enum Jeito {
    Comando(PathBuf, PathBuf),
    Arquivo { onde: PathBuf, chave: &'static str, em_lista: bool },
}

pub fn acha(nome: &str) -> Option<PathBuf> {
    let casa = casa();
    let extras = [casa.join(".local\\bin"), casa.join(".lmstudio\\bin"), casa.join("AppData\\Roaming\\npm"), casa.join("AppData\\Local\\Programs\\Ollama")];
    let caminhos = std::env::var_os("PATH").unwrap_or_default();
    let pastas: Vec<_> = std::env::split_paths(&caminhos).chain(extras).collect();
    pastas.iter().flat_map(|p| ["exe", "cmd"].map(|f| p.join(format!("{nome}.{f}")))).find(|p| p.is_file())
}

pub fn casa() -> PathBuf {
    std::env::var_os("USERPROFILE").map(PathBuf::from).unwrap_or_default()
}

pub fn escondido(programa: &Path) -> Command {
    let mut c = Command::new(programa);
    c.creation_flags(SEM_JANELA);
    for (k, _) in std::env::vars_os() {
        let n = k.to_string_lossy();
        if n.starts_with("CLAUDE") && n != "CLAUDE_CONFIG_DIR" || matches!(&*n, "ANTHROPIC_API_KEY" | "ANTHROPIC_AUTH_TOKEN") {
            c.env_remove(&k);
        }
    }
    c
}

fn eu() -> String {
    std::env::current_exe().map(|p| p.display().to_string()).unwrap_or_default()
}

fn do_claude_app() -> Option<PathBuf> {
    let base = |v: &str| std::env::var_os(v).map(PathBuf::from).unwrap_or_default();
    let do_pacote = base("LOCALAPPDATA").join("Packages").join(PACOTE_DO_CLAUDE).join("LocalCache\\Roaming\\Claude");
    let comum = base("APPDATA").join("Claude");
    let pasta = [&do_pacote, &comum].into_iter().find(|p| p.join("claude_desktop_config.json").is_file()).or_else(|| [&do_pacote, &comum].into_iter().find(|p| p.is_dir()))?;
    Some(pasta.join("claude_desktop_config.json"))
}

fn jeito(id: &str) -> Option<Jeito> {
    let c = casa();
    let arquivo = |onde: PathBuf| Some(Jeito::Arquivo { onde, chave: "mcpServers", em_lista: false });
    let se = |pasta: &str, resto: &str| c.join(pasta).is_dir().then(|| c.join(pasta).join(resto)).and_then(arquivo);
    match id {
        "claude_app" => do_claude_app().and_then(arquivo),
        "claude_code" => Some(Jeito::Comando(acha("claude")?, c.join(".claude.json"))),
        "codex" => Some(Jeito::Comando(acha("codex")?, c.join(".codex\\config.toml"))),
        "gemini" => acha("gemini").and_then(|_| arquivo(c.join(".gemini\\settings.json"))),
        "antigravity" => se(".gemini\\config", "mcp_config.json").or_else(|| se(".gemini\\antigravity-ide", "mcp_config.json")),
        "cursor" => se(".cursor", "mcp.json"),
        "lmstudio" => se(".lmstudio", "mcp.json"),
        "opencode" => {
            acha("opencode")?;
            let p = c.join(".config\\opencode");
            let onde = if p.join("opencode.jsonc").is_file() { p.join("opencode.jsonc") } else { p.join("opencode.json") };
            Some(Jeito::Arquivo { onde, chave: "mcp", em_lista: true })
        }
        _ => None,
    }
}

const PROGRAMAS: [(&str, &str); 8] = [
    ("claude_code", "Claude Code"),
    ("claude_app", "Claude"),
    ("codex", "Codex"),
    ("gemini", "Gemini CLI"),
    ("antigravity", "Antigravity"),
    ("cursor", "Cursor"),
    ("opencode", "OpenCode"),
    ("lmstudio", "LM Studio"),
];

pub fn le_json(p: &Path) -> Result<Value, ()> {
    match std::fs::read(p) {
        Err(e) if e.kind() == std::io::ErrorKind::NotFound => Ok(json!({})),
        Err(_) => Err(()),
        Ok(b) => {
            let b = b.strip_prefix(b"\xef\xbb\xbf").unwrap_or(&b);
            if b.trim_ascii().is_empty() {
                return Ok(json!({}));
            }
            serde_json::from_slice::<Value>(b).ok().filter(Value::is_object).ok_or(())
        }
    }
}

pub fn grava_json(p: &Path, v: &Value) -> bool {
    let Some(nome) = p.file_name().and_then(|n| n.to_str()) else { return false };
    let copia = p.with_file_name(format!("{nome}.{COPIA}"));
    if p.is_file() && !copia.exists() && std::fs::copy(p, copia).is_err() {
        return false;
    }
    let novo = p.with_file_name(format!("{nome}.novo"));
    let _ = p.parent().map(std::fs::create_dir_all);
    let texto = format!("{v:#}\n");
    std::fs::write(&novo, texto).and_then(|()| std::fs::rename(&novo, p)).is_ok()
}

fn ligado(j: &Jeito) -> bool {
    match j {
        Jeito::Comando(_, onde) if onde.extension().is_some_and(|e| e == "toml") => std::fs::read_to_string(onde).is_ok_and(|t| t.contains(&format!("[mcp_servers.{NOME}]"))),
        Jeito::Comando(_, onde) => le_json(onde).is_ok_and(|v| v["mcpServers"].get(NOME).is_some()),
        Jeito::Arquivo { onde, chave, .. } => le_json(onde).is_ok_and(|v| v[*chave].get(NOME).is_some()),
    }
}

fn conta_do_claude() -> Option<bool> {
    let s = escondido(&acha("claude")?).args(["auth", "status"]).output().ok()?;
    serde_json::from_slice::<Value>(&s.stdout).ok()?["loggedIn"].as_bool()
}

pub fn programas() -> Vec<Programa> {
    let mut l: Vec<_> = PROGRAMAS
        .iter()
        .filter_map(|(id, nome)| {
            let j = jeito(id)?;
            let conta = (*id == "claude_code").then(conta_do_claude).flatten();
            Some(Programa { id, nome, ligado: ligado(&j), responde: matches!(*id, "claude_code" | "codex" | "lmstudio"), conta })
        })
        .collect();
    if acha("ollama").is_some() {
        l.push(Programa { id: "ollama", nome: "Ollama", ligado: false, responde: true, conta: None });
    }
    l
}

fn poe(mut v: Value, chave: &str, em_lista: bool, exe: &str) -> Option<Value> {
    let servidor = if em_lista { json!({ "type": "local", "command": [exe, "--mcp"], "enabled": true }) } else { json!({ "command": exe, "args": ["--mcp"] }) };
    v.as_object_mut()?.entry(chave).or_insert_with(|| Map::new().into()).as_object_mut()?.insert(NOME.into(), servidor);
    Some(v)
}

fn tira(mut v: Value, chave: &str) -> Value {
    if let Some(o) = v[chave].as_object_mut() {
        o.shift_remove(NOME);
    }
    v
}

pub fn liga(id: &str, sim: bool) -> bool {
    let Some(j) = jeito(id) else { return false };
    if ligado(&j) == sim && !sim {
        return true;
    }
    let feito = match &j {
        Jeito::Comando(exe, _) => {
            let roda = |args: &[&str]| escondido(exe).args(args).current_dir(std::env::temp_dir()).output().is_ok_and(|s| s.status.success());
            let escopo: &[&str] = if id == "claude_code" { &["--scope", "user"] } else { &[] };
            let sai = || roda(&[&["mcp", "remove"], escopo, &[NOME]].concat());
            if sim {
                let _ = ligado(&j) && sai();
                roda(&[&["mcp", "add"], escopo, &[NOME, "--", &eu(), "--mcp"]].concat())
            } else {
                sai()
            }
        }
        Jeito::Arquivo { onde, chave, em_lista } => match le_json(onde) {
            Err(()) => false,
            Ok(v) if sim => poe(v, chave, *em_lista, &eu()).is_some_and(|v| grava_json(onde, &v)),
            Ok(v) => grava_json(onde, &tira(v, chave)),
        },
    };
    crate::diario::escreve(&format!("IA: {id} {} {}", if sim { "ligar" } else { "desligar" }, if feito { "feito" } else { "falhou" }));
    feito && ligado(&j) == sim
}

pub fn desliga_todos() {
    for (id, _) in PROGRAMAS {
        if jeito(id).is_some_and(|j| ligado(&j)) {
            liga(id, false);
        }
    }
}

pub fn prompt() -> String {
    texto("prompt").replace("{exe}", &eu())
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn entra_e_sai_sem_mexer_no_resto_nem_na_ordem() {
        let antes: Value = serde_json::from_str(r#"{"z":1,"mcpServers":{"outro":{"command":"x"},"a":{"command":"y"}},"b":[1,2]}"#).unwrap();
        let com = poe(antes.clone(), "mcpServers", false, r"C:\Meus Buds\meus-buds.exe").unwrap();
        assert_eq!(com["mcpServers"][NOME], json!({"command": r"C:\Meus Buds\meus-buds.exe", "args": ["--mcp"]}));
        assert_eq!(tira(com, "mcpServers").to_string(), antes.to_string());
        assert_eq!(poe(json!({}), "mcp", true, "x").unwrap()["mcp"][NOME]["command"], json!(["x", "--mcp"]));
        assert!(poe(json!({"mcpServers": []}), "mcpServers", false, "x").is_none(), "formato estranho não é trocado");
    }

    #[test]
    fn arquivo_ilegivel_nao_e_sobrescrito_e_a_copia_guarda_o_primeiro() {
        let d = std::env::temp_dir().join(format!("meus-buds-ligacao-{}", std::process::id()));
        std::fs::create_dir_all(&d).unwrap();
        let p = d.join("c.json");
        std::fs::write(&p, "{ // comentado\n}").unwrap();
        assert!(le_json(&p).is_err());
        std::fs::write(&p, "\u{feff}{\"a\":1}").unwrap();
        assert!(grava_json(&p, &json!({"a": 2})) && grava_json(&p, &json!({"a": 3})));
        assert_eq!(le_json(&p), Ok(json!({"a": 3})));
        assert_eq!(le_json(&d.join(format!("c.json.{COPIA}"))), Ok(json!({"a": 1})));
        assert_eq!(le_json(&d.join("nao-existe.json")), Ok(json!({})));
        std::fs::remove_dir_all(&d).unwrap();
    }
}
