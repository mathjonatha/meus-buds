use super::aparelhos;
use windows::core::Result;
use windows::Win32::Media::Audio::Endpoints::IAudioEndpointVolume;
use windows::Win32::Media::Audio::{eCapture, eCommunications, IMMDevice};
use windows::Win32::System::Com::{CoTaskMemFree, CLSCTX_ALL};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct EstadoDoMicrofone {
    pub aparelho: String,
    pub mudo: bool,
}

fn padrao() -> Result<(IMMDevice, IAudioEndpointVolume)> {
    unsafe {
        let d = aparelhos()?.GetDefaultAudioEndpoint(eCapture, eCommunications)?;
        let v = d.Activate(CLSCTX_ALL, None)?;
        Ok((d, v))
    }
}

pub fn microfone() -> Option<EstadoDoMicrofone> {
    unsafe {
        let (d, v) = padrao().ok()?;
        let mudo = v.GetMute().ok()?.as_bool();
        let id = d.GetId().ok()?;
        let aparelho = id.to_string().unwrap_or_default();
        CoTaskMemFree(Some(id.0.cast()));
        Some(EstadoDoMicrofone { aparelho, mudo })
    }
}

pub fn alterna_microfone() -> Option<bool> {
    unsafe {
        let v = padrao().ok()?.1;
        let novo = !v.GetMute().ok()?.as_bool();
        v.SetMute(novo, std::ptr::null()).ok()?;
        Some(novo)
    }
}
