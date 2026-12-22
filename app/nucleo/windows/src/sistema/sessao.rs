use windows::Win32::System::Shutdown::LockWorkStation;
use windows::Win32::UI::Shell::*;

pub fn bloqueia_tela() -> bool {
    unsafe { LockWorkStation().is_ok() }
}

pub fn nao_incomodar() -> bool {
    unsafe {
        SHQueryUserNotificationState().is_ok_and(|e| {
            matches!(e, QUNS_NOT_PRESENT | QUNS_BUSY | QUNS_RUNNING_D3D_FULL_SCREEN | QUNS_PRESENTATION_MODE)
        })
    }
}
