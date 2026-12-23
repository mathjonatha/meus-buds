mod capturas;
mod conexao;
mod escuta;
mod microfone;
mod saida;

pub use capturas::usando_o_microfone;
pub use conexao::{conecta, desconecta};
pub use escuta::{microfones, Escuta, Fim, Microfone};
pub use microfone::{alterna_microfone, microfone, EstadoDoMicrofone};
pub use saida::SaidaDoFone;

use windows::core::Result;
use windows::Win32::Media::Audio::{IMMDeviceEnumerator, MMDeviceEnumerator};
use windows::Win32::System::Com::{CoCreateInstance, CLSCTX_ALL};

fn aparelhos() -> Result<IMMDeviceEnumerator> {
    unsafe { CoCreateInstance(&MMDeviceEnumerator, None, CLSCTX_ALL) }
}
