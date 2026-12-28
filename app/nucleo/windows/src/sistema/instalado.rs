use std::path::{Path, PathBuf};
use windows::core::{w, HSTRING};
use windows::Win32::Storage::FileSystem::{GetFileVersionInfoSizeW, GetFileVersionInfoW, VerQueryValueW, VS_FIXEDFILEINFO};
use windows::Win32::System::Registry::{RegGetValueW, HKEY_CURRENT_USER, RRF_RT_REG_SZ};

pub fn pasta_do_app() -> PathBuf {
    registrada().filter(|p| p.is_absolute()).unwrap_or_else(|| PathBuf::from(std::env::var_os("LOCALAPPDATA").unwrap_or_default()).join("Meus Buds"))
}

fn registrada() -> Option<PathBuf> {
    let mut texto = [0u16; 1024];
    let mut bytes = size_of_val(&texto) as u32;
    let r = unsafe {
        RegGetValueW(
            HKEY_CURRENT_USER,
            w!(r"Software\Microsoft\Windows\CurrentVersion\Uninstall\Meus Buds"),
            w!("InstallLocation"),
            RRF_RT_REG_SZ,
            None,
            Some(texto.as_mut_ptr().cast()),
            Some(&mut bytes),
        )
    };
    r.ok().ok()?;
    let fim = texto.iter().position(|c| *c == 0).unwrap_or(texto.len());
    let p = String::from_utf16_lossy(&texto[..fim]);
    let p = p.trim_matches('"').trim_end_matches('\\');
    (!p.is_empty()).then(|| p.into())
}

pub fn versao_do_programa(p: &Path) -> Option<[u32; 3]> {
    let nome = HSTRING::from(p);
    unsafe {
        let n = GetFileVersionInfoSizeW(&nome, None);
        let mut dados = vec![0u8; n as usize];
        GetFileVersionInfoW(&nome, None, n, dados.as_mut_ptr().cast()).ok()?;
        let (mut ficha, mut tamanho) = (std::ptr::null_mut(), 0);
        if !VerQueryValueW(dados.as_ptr().cast(), w!("\\"), &mut ficha, &mut tamanho).as_bool() || (tamanho as usize) < size_of::<VS_FIXEDFILEINFO>() {
            return None;
        }
        let f = ficha.cast::<VS_FIXEDFILEINFO>().read_unaligned();
        Some([f.dwFileVersionMS >> 16, f.dwFileVersionMS & 0xFFFF, f.dwFileVersionLS >> 16])
    }
}

const RASCUNHO: &str = "meus-buds-";

pub fn rascunho_do_instalador() -> PathBuf {
    std::env::temp_dir().join(format!("{RASCUNHO}{}", std::process::id()))
}

pub fn limpa_rascunhos() {
    let Ok(l) = std::fs::read_dir(std::env::temp_dir()) else { return };
    let meu = rascunho_do_instalador();
    for p in l.filter_map(|e| e.ok()).map(|e| e.path()).filter(|p| *p != meu && e_rascunho(p)) {
        let _ = std::fs::remove_dir_all(p);
    }
}

fn e_rascunho(p: &std::path::Path) -> bool {
    let numero = p.file_name().and_then(|n| n.to_str()).and_then(|n| n.strip_prefix(RASCUNHO));
    numero.is_some_and(|n| !n.is_empty() && n.bytes().all(|b| b.is_ascii_digit())) && p.join("tela").is_dir()
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn le_a_versao_de_um_programa() {
        let windows = PathBuf::from(std::env::var_os("SystemRoot").unwrap());
        assert!(versao_do_programa(&windows.join("explorer.exe")).is_some_and(|v| v[0] >= 6));
        assert_eq!(versao_do_programa(&windows.join("não existe.exe")), None);
    }

    #[test]
    #[ignore = "precisa do app instalado"]
    fn le_a_versao_do_app_instalado() {
        let v = versao_do_programa(&pasta_do_app().join("meus-buds.exe"));
        println!("instalado: {v:?}");
        assert!(v.is_some());
    }

    #[test]
    fn so_reconhece_a_pasta_do_instalador() {
        let base = std::env::temp_dir().join(format!("teste-rascunho-{}", std::process::id()));
        for n in ["meus-buds-123/tela", "meus-buds-123a/tela", "meus-buds-/tela", "meus-buds-9", "outra-1/tela"] {
            std::fs::create_dir_all(base.join(n)).unwrap();
        }
        let sim: Vec<_> = ["meus-buds-123", "meus-buds-123a", "meus-buds-", "meus-buds-9", "outra-1"].into_iter().filter(|n| e_rascunho(&base.join(n))).collect();
        assert_eq!(sim, ["meus-buds-123"]);
        std::fs::remove_dir_all(base).unwrap();
    }
}
