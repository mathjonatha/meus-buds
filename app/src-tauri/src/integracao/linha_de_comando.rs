use crate::motor::Pedido;
use crate::{janelas, pede};
use tauri::AppHandle;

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
            "--bandeja" => fez = true,
            _ => {}
        }
    }
    if !fez || (!repetida && args.is_empty()) {
        janelas::principal::abre(app);
    }
}

fn permitida(a: &str) -> bool {
    let nome = a.split(':').next().unwrap_or("");
    matches!(nome, "modo" | "ruido" | "eq" | "conversa" | "trazer" | "conectar" | "desconectar" | "microfone" | "ouvir" | "tocar" | "proxima" | "anterior" | "painel" | "janela" | "perfil")
}

#[cfg(test)]
mod testes {
    #[test]
    fn so_acoes_simples() {
        assert!(super::permitida("modo:1"));
        for a in ["abrir:calc.exe", "teclas:Ctrl+C", "pareamento", ""] {
            assert!(!super::permitida(a), "{a}");
        }
    }
}
