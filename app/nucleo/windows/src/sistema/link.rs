use crate::largo;
use windows::core::{w, PCWSTR};
use windows::Win32::System::Registry::{RegSetKeyValueW, HKEY_CURRENT_USER, REG_SZ};

pub fn registra_link(esquema: &str, nome: &str) {
    let Ok(programa) = std::env::current_exe() else { return };
    let raiz = format!("Software\\Classes\\{esquema}");
    grava(&raiz, w!(""), &format!("URL:{nome}"));
    grava(&raiz, w!("URL Protocol"), "");
    grava(&format!("{raiz}\\shell\\open\\command"), w!(""), &format!("\"{}\" --link \"%1\"", programa.display()));
}

fn grava(chave: &str, nome: PCWSTR, valor: &str) {
    let (chave, v) = (largo(chave), largo(valor));
    unsafe {
        let _ = RegSetKeyValueW(HKEY_CURRENT_USER, PCWSTR(chave.as_ptr()), nome, REG_SZ.0, Some(v.as_ptr().cast()), (v.len() * 2) as u32);
    }
}
