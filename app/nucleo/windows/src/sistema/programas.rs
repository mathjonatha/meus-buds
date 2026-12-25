use crate::largo;
use serde::Serialize;
use std::collections::BTreeMap;
use windows::core::{BOOL, PCWSTR, PWSTR};
use windows::Win32::Foundation::{CloseHandle, HWND, LPARAM};
use windows::Win32::System::Threading::*;
use windows::Win32::UI::Shell::ShellExecuteW;
use windows::Win32::UI::WindowsAndMessaging::*;

#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct Programa {
    pub exe: String,
    pub titulo: String,
}

unsafe fn exe_da_janela(h: HWND) -> Option<String> {
    let mut pid = 0;
    GetWindowThreadProcessId(h, Some(&mut pid));
    exe_do_processo(pid)
}

#[derive(Debug, Clone, PartialEq, Eq, Default)]
pub struct Frente {
    pub exe: String,
    pub caminho: String,
    pub titulo: String,
}

pub fn janela_da_frente() -> Option<Frente> {
    unsafe {
        let h = GetForegroundWindow();
        if h.is_invalid() {
            return None;
        }
        let mut pid = 0;
        GetWindowThreadProcessId(h, Some(&mut pid));
        let caminho = caminho_do_processo(pid)?;
        let mut t = [0u16; 512];
        let n = GetWindowTextW(h, &mut t).max(0) as usize;
        let exe = caminho.rsplit('\\').next().unwrap_or_default().to_lowercase();
        Some(Frente { exe, caminho, titulo: String::from_utf16_lossy(&t[..n]) })
    }
}

pub fn exe_do_processo(pid: u32) -> Option<String> {
    caminho_do_processo(pid)?.rsplit('\\').next().map(str::to_lowercase)
}

fn caminho_do_processo(pid: u32) -> Option<String> {
    let mut b = [0u16; 1024];
    let mut n = b.len() as u32;
    unsafe {
        let p = OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, false, pid).ok()?;
        let r = QueryFullProcessImageNameW(p, PROCESS_NAME_WIN32, PWSTR(b.as_mut_ptr()), &mut n);
        let _ = CloseHandle(p);
        r.ok()?;
    }
    Some(String::from_utf16_lossy(&b[..n as usize]))
}

pub fn em_primeiro_plano() -> Option<String> {
    unsafe {
        let h = GetForegroundWindow();
        if h.is_invalid() {
            None
        } else {
            exe_da_janela(h)
        }
    }
}

pub fn programas_abertos() -> Vec<Programa> {
    unsafe extern "system" fn cada(h: HWND, l: LPARAM) -> BOOL {
        let m = &mut *(l.0 as *mut BTreeMap<String, String>);
        let mut t = [0u16; 256];
        if IsWindowVisible(h).as_bool() {
            let n = GetWindowTextW(h, &mut t);
            if n > 0 {
                if let Some(e) = exe_da_janela(h) {
                    m.entry(e).or_insert_with(|| String::from_utf16_lossy(&t[..n as usize]));
                }
            }
        }
        true.into()
    }
    let mut m = BTreeMap::<String, String>::new();
    unsafe {
        let _ = EnumWindows(Some(cada), LPARAM(&raw mut m as isize));
    }
    m.into_iter()
        .filter(|(e, _)| !matches!(e.as_str(), "explorer.exe" | "applicationframehost.exe" | "textinputhost.exe" | "systemsettings.exe"))
        .map(|(exe, titulo)| Programa { exe, titulo })
        .collect()
}

pub fn abre(alvo: &str) -> bool {
    let a = largo(alvo);
    let r = unsafe { ShellExecuteW(None, windows::core::w!("open"), PCWSTR(a.as_ptr()), None, None, SW_SHOWNORMAL) };
    r.0 as isize > 32
}
