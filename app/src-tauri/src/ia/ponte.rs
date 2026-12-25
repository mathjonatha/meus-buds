pub use super::protocolo::Acesso;
use super::protocolo::{falha, responde};
use super::{texto, Ordem};
use crate::motor::{AvisoDeFora, Evento, Pedido, Visao};
use crate::{diario, Central};
use b4_windows::cano::{self, Ponta};
use b4_windows::sistema::abre_fora_do_pacote;
use serde_json::{json, Value};
use std::io::{BufRead, Read, Write};
use std::sync::mpsc::channel;
use std::time::Duration;
use tauri::{AppHandle, Manager};

pub const PEDIDO: &str = "--mcp";
pub const AVISAR: &str = "--avisar";
const NOME: &str = "MeusBuds";
const RESPOSTA: Duration = Duration::from_secs(8);
const SUBINDO: Duration = Duration::from_secs(15);

struct SemApp;

impl Acesso for SemApp {
    fn visao(&self) -> Option<Visao> {
        None
    }
    fn ordena(&self, _: Ordem) -> Result<Value, String> {
        Err(texto("sem_app").into())
    }
}

fn dispensa_o_app(linha: &str) -> Option<String> {
    let m: Value = serde_json::from_str(linha).ok()?;
    (m["method"] != "tools/call" && m.is_object()).then(|| responde(linha, &SemApp))
}

struct DoApp(AppHandle);

impl Acesso for DoApp {
    fn visao(&self) -> Option<Visao> {
        self.0.state::<Central>().visao.lock().ok()?.clone()
    }

    fn ordena(&self, o: Ordem) -> Result<Value, String> {
        let (tx, rx) = channel();
        self.0.state::<Central>().pede(Pedido::DaIa(o, tx));
        rx.recv_timeout(RESPOSTA).unwrap_or_else(|_| Err(texto("sem_app").into()))
    }
}

fn caminho() -> String {
    #[cfg(debug_assertions)]
    if let Ok(n) = std::env::var("MEUSBUDS_CANO") {
        return cano::endereco(&n);
    }
    cano::endereco(NOME)
}

pub fn serve(app: &AppHandle) {
    let (h, a) = (app.clone(), std::sync::Arc::new(DoApp(app.clone())));
    let pronto = atende(caminho(), a, move |v| h.state::<Central>().evento(Evento::DeFora(v)));
    if !pronto {
        diario::escreve("IA: o canal local já estava em uso");
    }
}

fn atende(caminho: String, a: std::sync::Arc<dyn Acesso>, avisa: impl Fn(AvisoDeFora) + Send + Sync + Clone + 'static) -> bool {
    cano::atende(caminho, move |linha| {
        if let Some(v) = serde_json::from_str::<Value>(linha).ok().and_then(|v| v.get("avisar").cloned()) {
            if let Ok(v) = serde_json::from_value(v) {
                avisa(v);
            }
            return String::new();
        }
        responde(linha, a.as_ref())
    })
}

fn tenta(ponta: &mut Option<Ponta>, linha: &str) -> std::io::Result<String> {
    if let Some(p) = ponta {
        if let Ok(r) = p.pede(linha) {
            return Ok(r);
        }
        *ponta = None;
    }
    let c = caminho();
    let mut p = Ponta::liga(&c, Duration::from_millis(300)).or_else(|_| {
        if std::env::var_os("MEUSBUDS_CANO").is_none() {
            let _ = abre_fora_do_pacote(&std::env::current_exe()?.display().to_string(), "--bandeja");
        }
        Ponta::liga(&c, SUBINDO)
    })?;
    let r = p.pede(linha)?;
    *ponta = Some(p);
    Ok(r)
}

pub fn roda() {
    let mut ponta = None;
    let mut saida = std::io::stdout();
    for linha in std::io::stdin().lock().lines().map_while(Result::ok).filter(|l| !l.trim().is_empty()) {
        let r = dispensa_o_app(linha.trim()).map_or_else(|| tenta(&mut ponta, linha.trim()), Ok).unwrap_or_else(|_| {
            let id = serde_json::from_str::<Value>(&linha).ok().and_then(|v| v.get("id").cloned());
            id.map(|id| falha(&id, -32000, texto("sem_app")).to_string()).unwrap_or_default()
        });
        if !r.is_empty() && (writeln!(saida, "{r}").is_err() || saida.flush().is_err()) {
            return;
        }
    }
}

pub fn avisa() {
    let mut entrada = String::new();
    let _ = std::io::stdin().take(256 * 1024).read_to_string(&mut entrada);
    let v: Value = serde_json::from_str(&entrada).unwrap_or_default();
    let pasta = v["cwd"].as_str().and_then(|p| p.rsplit(['\\', '/']).find(|p| !p.is_empty())).unwrap_or_default();
    let aviso = json!({ "avisar": { "evento": v["hook_event_name"], "sessao": v["session_id"], "pasta": pasta, "tipo": v["notification_type"] } });
    if let Ok(mut p) = Ponta::liga(&caminho(), Duration::from_millis(200)) {
        let _ = p.pede(&aviso.to_string());
    }
}

#[cfg(test)]
pub mod testes {
    use super::*;

    #[test]
    fn so_usar_uma_ferramenta_chama_o_app() {
        let d = |m: &str| dispensa_o_app(&json!({ "jsonrpc": "2.0", "id": 1, "method": m, "params": {} }).to_string());
        assert!(d("initialize").unwrap().contains("meus-buds") && d("tools/list").unwrap().contains("ler_estado"));
        assert_eq!(dispensa_o_app(r#"{"jsonrpc":"2.0","method":"notifications/initialized"}"#).as_deref(), Some(""));
        assert!(d("tools/call").is_none() && dispensa_o_app("lixo").is_none());
    }

    pub fn atende_em(nome: &str, a: std::sync::Arc<dyn Acesso>, avisa: impl Fn(AvisoDeFora) + Send + Sync + Clone + 'static) -> bool {
        atende(cano::endereco(nome), a, avisa)
    }
}
