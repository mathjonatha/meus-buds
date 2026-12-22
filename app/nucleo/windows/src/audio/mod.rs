mod conexao;
mod escuta;
mod microfone;
mod saida;

pub use conexao::{conecta, desconecta};
pub use escuta::{microfones, Escuta, Fim, Microfone};
pub use microfone::{alterna_microfone, microfone_mudo};
pub use saida::SaidaDoFone;

use windows::core::Result;
use windows::Win32::Media::Audio::{IMMDeviceEnumerator, MMDeviceEnumerator};
use windows::Win32::System::Com::{CoCreateInstance, CLSCTX_ALL};

fn aparelhos() -> Result<IMMDeviceEnumerator> {
    unsafe { CoCreateInstance(&MMDeviceEnumerator, None, CLSCTX_ALL) }
}
