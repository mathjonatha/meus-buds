pub mod audio;
pub mod bluetooth;
mod desenho;
pub mod letreiro;
pub mod midia;
pub mod miniatura;
pub mod sistema;

pub fn inicia_com() {
    use windows::Win32::System::Com::{CoInitializeEx, COINIT_MULTITHREADED};
    unsafe {
        let _ = CoInitializeEx(None, COINIT_MULTITHREADED);
    }
}

pub(crate) fn largo(s: &str) -> Vec<u16> {
    s.encode_utf16().chain([0]).collect()
}
