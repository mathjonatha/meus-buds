use b4_idioma::{marca, tr};
use serde::Deserialize;
use std::path::PathBuf;
use windows::Win32::Foundation::{CloseHandle, WAIT_TIMEOUT};
use windows::Win32::System::Threading::{OpenProcess, WaitForSingleObject, PROCESS_SYNCHRONIZE};

pub const MODOS: [(u8, &str); 4] = [(1, "ANC"), (2, marca("Som ambiente")), (3, marca("Adaptativo")), (0, marca("Desligado"))];

#[derive(Debug, Clone, PartialEq, Deserialize)]
#[serde(default)]
pub struct Estado {
    pub programa: String,
    pub processo: u32,
    pub idioma: String,
    pub paleta: bool,
    pub widget: bool,
    pub conectado: bool,
    pub modo: u8,
    pub nivel: String,
    pub bateria_e: Option<u8>,
    pub bateria_d: Option<u8>,
    pub bateria_estojo: Option<u8>,
    pub aqui: bool,
    pub tocando: Option<String>,
    pub perfil: Option<String>,
    pub perfis: Vec<String>,
}

impl Default for Estado {
    fn default() -> Self {
        Self {
            programa: String::new(),
            processo: 0,
            idioma: String::new(),
            paleta: true,
            widget: true,
            conectado: false,
            modo: 0,
            nivel: String::new(),
            bateria_e: None,
            bateria_d: None,
            bateria_estojo: None,
            aqui: false,
            tocando: None,
            perfil: None,
            perfis: Vec::new(),
        }
    }
}

impl Estado {
    pub fn le() -> Self {
        let pasta = std::env::var_os("APPDATA").map(PathBuf::from).unwrap_or_default();
        let lido = std::fs::read(pasta.join("MeusBuds").join("estado.json")).ok();
        let mut e: Self = lido.and_then(|b| serde_json::from_slice(&b).ok()).unwrap_or_default();
        b4_idioma::define(&e.idioma);
        e.conectado &= vivo(e.processo);
        e
    }

    pub fn nome_do_modo(&self) -> &'static str {
        MODOS.iter().find(|(m, _)| *m == self.modo).map_or(tr("Desligado"), |m| tr(m.1))
    }

    pub fn baterias(&self) -> String {
        [(tr("Esquerdo"), self.bateria_e), (tr("Direito"), self.bateria_d), (tr("Estojo"), self.bateria_estojo)]
            .into_iter()
            .filter_map(|(n, b)| b.map(|b| format!("{n} {b}%")))
            .collect::<Vec<_>>()
            .join(", ")
    }
}

fn vivo(processo: u32) -> bool {
    unsafe {
        let Ok(h) = OpenProcess(PROCESS_SYNCHRONIZE, false, processo) else { return false };
        let r = WaitForSingleObject(h, 0) == WAIT_TIMEOUT;
        let _ = CloseHandle(h);
        r
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn estado_antigo_ou_vazio_nao_quebra() {
        let e: Estado = serde_json::from_str("{}").unwrap();
        assert!(e.paleta && e.widget && !e.conectado);
        let e: Estado = serde_json::from_str(r#"{"modo":2,"bateria_e":80,"bateria_d":79}"#).unwrap();
        assert_eq!((e.nome_do_modo(), e.baterias().as_str()), ("Som ambiente", "Esquerdo 80%, Direito 79%"));
    }

    #[test]
    fn sabe_se_o_app_esta_aberto() {
        assert!(vivo(std::process::id()));
        assert!(!vivo(0));
    }
}
