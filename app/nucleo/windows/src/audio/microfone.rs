use super::aparelhos;
use windows::core::Result;
use windows::Win32::Media::Audio::Endpoints::IAudioEndpointVolume;
use windows::Win32::Media::Audio::{eCapture, eCommunications};
use windows::Win32::System::Com::CLSCTX_ALL;

fn volume() -> Result<IAudioEndpointVolume> {
    unsafe { aparelhos()?.GetDefaultAudioEndpoint(eCapture, eCommunications)?.Activate(CLSCTX_ALL, None) }
}

pub fn microfone_mudo() -> Option<bool> {
    unsafe { volume().ok()?.GetMute().ok().map(|b| b.as_bool()) }
}

pub fn alterna_microfone() -> Option<bool> {
    unsafe {
        let v = volume().ok()?;
        let novo = !v.GetMute().ok()?.as_bool();
        v.SetMute(novo, std::ptr::null()).ok()?;
        Some(novo)
    }
}
