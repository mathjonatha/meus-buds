use super::administrador::roda_como_administrador;
use windows::core::{w, HSTRING};
use windows::Management::Deployment::PackageManager;
use windows::Win32::System::Registry::{RegGetValueW, HKEY_LOCAL_MACHINE, RRF_RT_REG_DWORD};

pub fn modo_de_desenvolvedor() -> bool {
    let (mut v, mut n) = (0u32, 4u32);
    unsafe {
        RegGetValueW(
            HKEY_LOCAL_MACHINE,
            w!("SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\AppModelUnlock"),
            w!("AllowDevelopmentWithoutDevLicense"),
            RRF_RT_REG_DWORD,
            None,
            Some((&raw mut v).cast()),
            Some(&mut n),
        )
        .is_ok()
            && v == 1
    }
}

pub fn pacote_instalado(nome: &str) -> bool {
    let f = || -> windows::core::Result<bool> {
        let l = PackageManager::new()?.FindPackagesByUserSecurityId(&HSTRING::new())?;
        Ok(l.into_iter().any(|p| p.Id().and_then(|i| i.Name()).is_ok_and(|n| n == nome)))
    };
    f().unwrap_or(false)
}

pub fn instala_pacote(nome: &str, caminho: &str) -> bool {
    let comando = format!(
        "$ErrorActionPreference='Stop'; try {{ Get-AppxPackage {nome} | Remove-AppxPackage; \
         Add-AppxPackage -Path '{caminho}' -AllowUnsigned -ForceApplicationShutdown; exit 0 }} catch {{ exit 1 }}"
    );
    roda_como_administrador(
        "WindowsPowerShell\\v1.0\\powershell.exe",
        &format!("-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command \"{comando}\""),
        120_000,
    )
}
