use super::administrador::roda_como_administrador;
use windows::core::w;
use windows::Win32::System::Registry::{RegGetValueW, HKEY_LOCAL_MACHINE, RRF_RT_REG_DWORD};

pub fn sbc_forcado() -> bool {
    let (mut v, mut n) = (1u32, 4u32);
    unsafe {
        RegGetValueW(
            HKEY_LOCAL_MACHINE,
            w!("SYSTEM\\CurrentControlSet\\Services\\BthA2dp\\Parameters"),
            w!("BluetoothAacEnable"),
            RRF_RT_REG_DWORD,
            None,
            Some((&raw mut v).cast()),
            Some(&mut n),
        )
        .is_ok()
            && v == 0
    }
}

pub fn define_sbc(forcar: bool) -> bool {
    let argumentos = format!(
        "add HKLM\\SYSTEM\\CurrentControlSet\\Services\\BthA2dp\\Parameters /v BluetoothAacEnable /t REG_DWORD /d {} /f",
        u8::from(!forcar)
    );
    roda_como_administrador("reg.exe", &argumentos, 60_000)
}
