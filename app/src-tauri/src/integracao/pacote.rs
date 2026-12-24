use serde::Serialize;
use std::path::PathBuf;
use tauri::{AppHandle, Manager};

pub const PACOTE: &str = "MeusBuds.Integracao";

fn arquivo(app: &AppHandle) -> Option<PathBuf> {
    let p = app.path().resource_dir().ok()?.join("integracao.msix");
    p.is_file().then_some(p)
}

#[derive(Debug, Clone, Copy, PartialEq, Serialize)]
#[serde(rename_all = "snake_case")]
pub enum Situacao {
    Falta,
    Antigo,
    EmDia,
}

fn compara(instalada: Option<[u16; 3]>, deste_app: &str) -> Situacao {
    let (Some(i), Ok(app)) = (instalada, semver::Version::parse(deste_app)) else { return Situacao::Falta };
    if i.map(u64::from) < [app.major, app.minor, app.patch] {
        Situacao::Antigo
    } else {
        Situacao::EmDia
    }
}

pub fn situacao() -> Situacao {
    compara(b4_windows::sistema::versao_do_pacote(PACOTE), crate::VERSAO)
}

pub fn instala(app: &AppHandle) -> bool {
    let Some(p) = arquivo(app) else {
        crate::diario::escreve("pacote de integração: arquivo não encontrado");
        return false;
    };
    let caminho = p.display().to_string().trim_start_matches(r"\\?\").replace('\'', "''");
    let ok = b4_windows::sistema::instala_pacote(PACOTE, &caminho) && situacao() == Situacao::EmDia;
    crate::diario::escreve(if ok { "pacote de integração instalado" } else { "pacote de integração não instalado" });
    ok
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn percebe_a_parte_antiga() {
        assert_eq!(compara(None, "0.1.4"), Situacao::Falta);
        assert_eq!(compara(Some([0, 1, 0]), "0.1.4"), Situacao::Antigo);
        assert_eq!(compara(Some([0, 1, 4]), "0.1.4-teste.2"), Situacao::EmDia);
        assert_eq!(compara(Some([0, 1, 10]), "0.1.4"), Situacao::EmDia);
    }
}
