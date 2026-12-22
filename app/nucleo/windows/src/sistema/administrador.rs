use crate::largo;
use windows::core::{w, HSTRING, PCWSTR};
use windows::Win32::Foundation::{CloseHandle, WAIT_OBJECT_0};
use windows::Win32::System::Threading::{GetExitCodeProcess, WaitForSingleObject};
use windows::Win32::UI::Shell::{ShellExecuteExW, SEE_MASK_NOCLOSEPROCESS, SHELLEXECUTEINFOW};

pub fn roda_como_administrador(programa: &str, argumentos: &str, espera_ms: u32) -> bool {
    let raiz = std::env::var("SystemRoot").unwrap_or_else(|_| "C:\\Windows".into());
    let exe = HSTRING::from(format!("{raiz}\\System32\\{programa}"));
    let args = largo(argumentos);
    unsafe {
        let mut i = SHELLEXECUTEINFOW {
            cbSize: size_of::<SHELLEXECUTEINFOW>() as u32,
            fMask: SEE_MASK_NOCLOSEPROCESS,
            lpVerb: w!("runas"),
            lpFile: PCWSTR(exe.as_ptr()),
            lpParameters: PCWSTR(args.as_ptr()),
            nShow: 0,
            ..Default::default()
        };
        if ShellExecuteExW(&mut i).is_err() || i.hProcess.is_invalid() {
            return false;
        }
        let mut codigo = 1;
        let acabou = WaitForSingleObject(i.hProcess, espera_ms) == WAIT_OBJECT_0;
        let leu = GetExitCodeProcess(i.hProcess, &mut codigo).is_ok();
        let _ = CloseHandle(i.hProcess);
        acabou && leu && codigo == 0
    }
}
