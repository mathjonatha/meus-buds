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

pub fn versao_do_pacote(nome: &str) -> Option<[u16; 3]> {
    let l = PackageManager::new().ok()?.FindPackagesByUserSecurityId(&HSTRING::new()).ok()?;
    let id = l.into_iter().filter_map(|p| p.Id().ok()).find(|i| i.Name().is_ok_and(|n| n == nome))?;
    let v = id.Version().ok()?;
    Some([v.Major, v.Minor, v.Build])
}

pub fn remove_pacote(nome: &str) -> windows::core::Result<()> {
    let g = PackageManager::new()?;
    for p in g.FindPackagesByUserSecurityId(&HSTRING::new())? {
        let id = p.Id()?;
        if id.Name()? == nome {
            g.RemovePackageAsync(&id.FullName()?)?.get()?.ExtendedErrorCode()?.ok()?;
        }
    }
    Ok(())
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
