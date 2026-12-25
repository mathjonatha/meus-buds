use crate::motor::Pedido;
use crate::{janelas, pede, Central};
use tauri::{AppHandle, Manager};

pub const ESQUEMA: &str = "meusbuds";

pub fn executa(app: &AppHandle, args: &[String], repetida: bool) {
    let mut it = args.iter();
    let mut fez = false;
    while let Some(a) = it.next() {
        match a.as_str() {
            "--agir" => {
                if let Some(acao) = it.next().filter(|a| permitida(a)) {
                    pede(app, Pedido::Agir(acao.clone()));
                    fez = true;
                }
            }
            "--link" => {
                if let Some(curva) = it.next().and_then(|l| curva_do_link(l)) {
                    if let Ok(mut c) = app.state::<Central>().curva.lock() {
                        *c = Some(curva.into());
                    }
                    janelas::principal::abre_em(app, "som");
                    fez = true;
                }
            }
            "--bandeja" => fez = true,
            _ => {}
        }
    }
    if !fez || (!repetida && args.is_empty()) {
        janelas::principal::abre(app);
    }
}

fn curva_do_link(link: &str) -> Option<&str> {
    let c = link.strip_prefix(ESQUEMA)?.strip_prefix(':')?.trim_start_matches('/');
    (c.starts_with("curva=") && c.len() < 300).then_some(c)
}

fn permitida(a: &str) -> bool {
    let nome = a.split(':').next().unwrap_or("");
    matches!(nome, "modo" | "ruido" | "eq" | "conversa" | "trazer" | "conectar" | "desconectar" | "microfone" | "ouvir" | "pausar_em" | "tocar" | "proxima" | "anterior" | "painel" | "janela" | "perfil" | "foco" | "ambiente" | "mistura" | "conversar" | "traduzir" | "gravar")
}

#[cfg(test)]
mod testes {
    #[test]
    fn link_so_traz_curva() {
        assert_eq!(super::curva_do_link("meusbuds:curva=abc&nome=x"), Some("curva=abc&nome=x"));
        assert_eq!(super::curva_do_link("meusbuds://curva=abc"), Some("curva=abc"));
        for l in ["meusbuds:abrir:calc.exe", "https://curva=abc", "meusbuds:", &format!("meusbuds:curva={}", "a".repeat(400))] {
            assert_eq!(super::curva_do_link(l), None);
        }
    }

    #[test]
    fn so_acoes_simples() {
        assert!(super::permitida("modo:1"));
        assert!(super::permitida("pausar_em:30"));
        for a in ["abrir:calc.exe", "teclas:Ctrl+C", "pareamento", ""] {
            assert!(!super::permitida(a), "{a}");
        }
    }
}
