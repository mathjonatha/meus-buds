use crate::estado::Estado;
use std::path::Path;
use windows::Win32::Foundation::CloseHandle;
use windows::Win32::System::Threading::{
    CreateProcessW, DeleteProcThreadAttributeList, InitializeProcThreadAttributeList, UpdateProcThreadAttribute, EXTENDED_STARTUPINFO_PRESENT,
    LPPROC_THREAD_ATTRIBUTE_LIST, PROCESS_INFORMATION, PROC_THREAD_ATTRIBUTE_DESKTOP_APP_POLICY, STARTUPINFOEXW,
};
use windows_core::{Result, HSTRING, PWSTR};

static FORA_DO_PACOTE: u32 = 1;

fn permitida(a: &str) -> bool {
    let nome = a.split(':').next().unwrap_or("");
    matches!(nome, "modo" | "ruido" | "trazer" | "conectar" | "microfone" | "tocar" | "proxima" | "anterior" | "janela" | "perfil") && !a.contains('"')
}

pub fn pede(acao: &str) -> bool {
    let programa = Estado::le().programa;
    let certo = Path::new(&programa).file_name().is_some_and(|n| n.eq_ignore_ascii_case("meus-buds.exe"));
    permitida(acao) && certo && abre(&programa, &format!("\"{programa}\" --agir \"{acao}\"")).is_ok()
}

fn abre(programa: &str, linha: &str) -> Result<()> {
    let mut linha: Vec<u16> = linha.encode_utf16().chain([0]).collect();
    unsafe {
        let mut n = 0;
        let _ = InitializeProcThreadAttributeList(None, 1, None, &mut n);
        let mut memoria = vec![0u8; n];
        let lista = LPPROC_THREAD_ATTRIBUTE_LIST(memoria.as_mut_ptr().cast());
        InitializeProcThreadAttributeList(Some(lista), 1, None, &mut n)?;
        UpdateProcThreadAttribute(
            lista, 0, PROC_THREAD_ATTRIBUTE_DESKTOP_APP_POLICY as usize, Some((&raw const FORA_DO_PACOTE).cast()), size_of::<u32>(), None, None,
        )?;
        let mut inicio = STARTUPINFOEXW { lpAttributeList: lista, ..Default::default() };
        inicio.StartupInfo.cb = size_of::<STARTUPINFOEXW>() as u32;
        let mut p = PROCESS_INFORMATION::default();
        let r = CreateProcessW(
            &HSTRING::from(programa), Some(PWSTR(linha.as_mut_ptr())), None, None, false, EXTENDED_STARTUPINFO_PRESENT, None, None,
            &inicio.StartupInfo, &mut p,
        );
        DeleteProcThreadAttributeList(lista);
        r?;
        let _ = CloseHandle(p.hProcess);
        let _ = CloseHandle(p.hThread);
    }
    Ok(())
}

#[cfg(test)]
mod testes {
    #[test]
    fn so_acoes_conhecidas() {
        assert!(super::permitida("modo:1") && super::permitida("perfil:Música"));
        for a in ["abrir:calc.exe", "pareamento", "", "perfil:a\" --outra"] {
            assert!(!super::permitida(a), "{a}");
        }
    }
}
