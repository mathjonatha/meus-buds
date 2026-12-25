pub mod audio;
pub mod bluetooth;
pub mod cano;
mod desenho;
pub mod letreiro;
pub mod midia;
pub mod miniatura;
pub mod sistema;
pub mod voz;
pub mod web;

pub fn inicia_com() {
    use windows::Win32::System::Com::{CoInitializeEx, COINIT_MULTITHREADED};
    unsafe {
        let _ = CoInitializeEx(None, COINIT_MULTITHREADED);
    }
}

pub(crate) fn largo(s: &str) -> Vec<u16> {
    s.encode_utf16().chain([0]).collect()
}
