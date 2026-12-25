use super::saida;
use windows::Win32::Media::Audio::Endpoints::IAudioEndpointVolume;
use windows::Win32::System::Com::CLSCTX_ALL;

pub fn volume_do_fone(endereco: u64) -> Option<u8> {
    unsafe {
        let v: IAudioEndpointVolume = saida::endpoint(endereco)?.Activate(CLSCTX_ALL, None).ok()?;
        v.GetMasterVolumeLevelScalar().ok().map(|n| (n * 100.0).round() as u8)
    }
}
