use b4_windows::{audio, bluetooth};
use windows::Win32::Media::Audio::Endpoints::{IAudioEndpointVolume, IAudioMeterInformation};
use windows::Win32::Media::Audio::*;
use windows::Win32::System::Com::{CoCreateInstance, CLSCTX_ALL};

fn picos(tipo: EDataFlow) -> Vec<(String, f32, f32)> {
    unsafe {
        let e: IMMDeviceEnumerator = CoCreateInstance(&MMDeviceEnumerator, None, CLSCTX_ALL).unwrap();
        let l = e.EnumAudioEndpoints(tipo, DEVICE_STATE_ACTIVE).unwrap();
        (0..l.GetCount().unwrap())
            .map(|i| {
                let d = l.Item(i).unwrap();
                let m: IAudioMeterInformation = d.Activate(CLSCTX_ALL, None).unwrap();
                let v: IAudioEndpointVolume = d.Activate(CLSCTX_ALL, None).unwrap();
                let mut pico = 0f32;
                for _ in 0..25 {
                    pico = pico.max(m.GetPeakValue().unwrap_or(0.0));
                    std::thread::sleep(std::time::Duration::from_millis(8));
                }
                (d.GetId().unwrap().to_string().unwrap()[17..25].to_string(), pico, v.GetMasterVolumeLevel().unwrap_or(0.0))
            })
            .collect()
    }
}

fn main() {
    b4_windows::inicia_com();
    let f = bluetooth::procura_fone(None).expect("fone não pareado");
    for m in audio::microfones(f.endereco) {
        println!("{}  {}", m.id, m.nome);
    }
    println!("padrão mudo: {:?}", audio::microfone_mudo());
    let id = std::env::args().nth(1).unwrap_or_default();
    let _e = audio::Escuta::comeca(id, f.endereco, 100, |m| println!("terminou: {m:?}"));
    for _ in 0..6 {
        std::thread::sleep(std::time::Duration::from_millis(200));
        println!("entrada {:?}  saída {:?}", picos(eCapture), picos(eRender));
    }
}
