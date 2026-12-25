mod ambiente;
mod capturas;
mod conexao;
mod escuta;
mod fonte;
mod microfone;
mod saida;
mod volume;

pub use ambiente::{Ambiente, Som};
pub use capturas::usando_o_microfone;
pub use conexao::{conecta, desconecta};
pub use escuta::{microfones, Escuta, Fim, Microfone};
pub use microfone::{alterna_microfone, microfone, EstadoDoMicrofone};
pub use saida::SaidaDoFone;
pub use volume::volume_do_fone;

use windows::core::Result;
use windows::Win32::Media::Audio::{IMMDeviceEnumerator, MMDeviceEnumerator};
use windows::Win32::System::Com::{CoCreateInstance, CLSCTX_ALL};

fn aparelhos() -> Result<IMMDeviceEnumerator> {
    unsafe { CoCreateInstance(&MMDeviceEnumerator, None, CLSCTX_ALL) }
}
