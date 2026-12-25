use super::{aparelhos, conexao};
use windows::Win32::Media::Audio::Endpoints::IAudioMeterInformation;
use windows::Win32::Media::Audio::{eRender, IMMDevice, DEVICE_STATE_ACTIVE};
use windows::Win32::System::Com::CLSCTX_ALL;

pub struct SaidaDoFone(IAudioMeterInformation);

unsafe impl Send for SaidaDoFone {}

pub(super) fn endpoint(endereco: u64) -> Option<IMMDevice> {
    unsafe {
        let l = aparelhos().ok()?.EnumAudioEndpoints(eRender, DEVICE_STATE_ACTIVE).ok()?;
        (0..l.GetCount().ok()?)
            .filter_map(|i| l.Item(i).ok())
            .find(|d| conexao::filtro(d).is_some_and(|f| conexao::e_do_fone(&f, endereco)))
    }
}

impl SaidaDoFone {
    pub fn acha(endereco: u64) -> Option<Self> {
        unsafe { endpoint(endereco)?.Activate(CLSCTX_ALL, None).ok().map(Self) }
    }

    pub fn tem_som(&self) -> Option<bool> {
        unsafe { self.0.GetPeakValue() }.ok().map(|p| p > 0.002)
    }
}
