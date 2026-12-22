use std::path::PathBuf;
use tauri::{AppHandle, Manager};

fn arquivo(app: &AppHandle) -> Option<PathBuf> {
    let p = app.path().resource_dir().ok()?.join("integracao.msix");
    p.is_file().then_some(p)
}

pub fn instalado() -> bool {
    b4_windows::sistema::pacote_instalado("MeusBuds.Integracao")
}

pub fn instala(app: &AppHandle) -> bool {
    let Some(p) = arquivo(app) else {
        crate::diario::escreve("pacote de integração: arquivo não encontrado");
        return false;
    };
    let caminho = p.display().to_string().trim_start_matches(r"\\?\").replace('\'', "''");
    let ok = b4_windows::sistema::instala_pacote("MeusBuds.Integracao", &caminho) && instalado();
    crate::diario::escreve(if ok { "pacote de integração instalado" } else { "pacote de integração não instalado" });
    ok
}
