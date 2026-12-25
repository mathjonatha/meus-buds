use windows::core::{Result, HSTRING, PWSTR};
use windows::Win32::Foundation::CloseHandle;
use windows::Win32::System::Threading::{
    CreateProcessW, DeleteProcThreadAttributeList, InitializeProcThreadAttributeList, UpdateProcThreadAttribute, EXTENDED_STARTUPINFO_PRESENT,
    LPPROC_THREAD_ATTRIBUTE_LIST, PROCESS_INFORMATION, PROC_THREAD_ATTRIBUTE_DESKTOP_APP_POLICY, STARTUPINFOEXW,
};

static FORA_DO_PACOTE: u32 = 1;

pub fn abre_fora_do_pacote(programa: &str, argumentos: &str) -> Result<()> {
    let mut linha: Vec<u16> = format!("\"{programa}\" {argumentos}").encode_utf16().chain([0]).collect();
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
