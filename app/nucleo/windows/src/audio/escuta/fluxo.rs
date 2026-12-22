use super::fila::{Fila, CANAIS, TAXA};
use super::{microfones, Controle, Fim};
use crate::audio::saida;
use std::sync::atomic::Ordering::Relaxed;
use std::time::Duration;
use windows::core::{Error, Interface};
use windows::Win32::Foundation::E_ACCESSDENIED;
use windows::Win32::Media::Audio::*;
use windows::Win32::System::Com::CLSCTX_ALL;

const MS: i64 = 10_000;

fn formato() -> WAVEFORMATEX {
    let quadro = (CANAIS * size_of::<f32>()) as u16;
    WAVEFORMATEX {
        wFormatTag: 3,
        nChannels: CANAIS as u16,
        nSamplesPerSec: TAXA as u32,
        nAvgBytesPerSec: TAXA as u32 * u32::from(quadro),
        nBlockAlign: quadro,
        wBitsPerSample: 32,
        cbSize: 0,
    }
}

fn abre(d: &IMMDevice, folga: i64, cru: bool) -> Result<IAudioClient, Error> {
    unsafe {
        let c: IAudioClient2 = d.Activate(CLSCTX_ALL, None)?;
        if cru {
            let _ = c.SetClientProperties(&AudioClientProperties {
                cbSize: size_of::<AudioClientProperties>() as u32,
                bIsOffload: false.into(),
                eCategory: AudioCategory_Other,
                Options: AUDCLNT_STREAMOPTIONS_RAW,
            });
        }
        let sinais = AUDCLNT_STREAMFLAGS_AUTOCONVERTPCM | AUDCLNT_STREAMFLAGS_SRC_DEFAULT_QUALITY;
        c.Initialize(AUDCLNT_SHAREMODE_SHARED, sinais, folga, 0, &formato(), None)?;
        c.cast()
    }
}

struct Tocando(IAudioClient);
impl Drop for Tocando {
    fn drop(&mut self) {
        let _ = unsafe { self.0.Stop() };
    }
}
fn toca(c: &IAudioClient) -> Result<Tocando, Error> {
    unsafe { c.Start()? };
    Ok(Tocando(c.clone()))
}

fn do_microfone(e: Error) -> Fim {
    match e.code() {
        E_ACCESSDENIED => Fim::SemPermissao,
        AUDCLNT_E_DEVICE_INVALIDATED => Fim::SemMicrofone,
        c => Fim::Falhou(c.0),
    }
}
fn do_fone(e: Error) -> Fim {
    match e.code() {
        AUDCLNT_E_DEVICE_INVALIDATED => Fim::SemFone,
        c => Fim::Falhou(c.0),
    }
}

pub(super) fn roda(microfone: &str, endereco: u64, ctl: &Controle) -> Result<(), Fim> {
    let fone = saida::endpoint(endereco).ok_or(Fim::SemFone)?;
    let mic = microfones::acha(microfone, endereco).ok_or(Fim::SemMicrofone)?;
    let entrada = abre(&mic, 100 * MS, true).map_err(do_microfone)?;
    let saida = abre(&fone, 40 * MS, false).map_err(do_fone)?;
    let (le, escreve, cabe): (IAudioCaptureClient, IAudioRenderClient, u32) = unsafe {
        (entrada.GetService().map_err(do_microfone)?, saida.GetService().map_err(do_fone)?, saida.GetBufferSize().map_err(do_fone)?)
    };
    let _entrada = toca(&entrada).map_err(do_microfone)?;
    let _saida = toca(&saida).map_err(do_fone)?;
    let mut fila = Fila::default();
    while !ctl.para.load(Relaxed) {
        unsafe {
            capta(&le, &mut fila, ctl.volume.load(Relaxed) as f32 / 100.0).map_err(do_microfone)?;
            entrega(&saida, &escreve, cabe, &mut fila).map_err(do_fone)?;
        }
        std::thread::sleep(Duration::from_millis(5));
    }
    Ok(())
}

unsafe fn capta(le: &IAudioCaptureClient, fila: &mut Fila, volume: f32) -> Result<(), Error> {
    while le.GetNextPacketSize()? > 0 {
        let (mut p, mut quadros, mut sinais) = (std::ptr::null_mut(), 0, 0);
        le.GetBuffer(&mut p, &mut quadros, &mut sinais, None, None)?;
        let n = quadros as usize * CANAIS;
        if sinais & AUDCLNT_BUFFERFLAGS_SILENT.0 as u32 != 0 || p.is_null() {
            fila.poe(std::iter::repeat_n(0.0, n), volume);
        } else {
            fila.poe(std::slice::from_raw_parts(p.cast::<f32>(), n).iter().copied(), volume);
        }
        le.ReleaseBuffer(quadros)?;
    }
    Ok(())
}

unsafe fn entrega(saida: &IAudioClient, escreve: &IAudioRenderClient, cabe: u32, fila: &mut Fila) -> Result<(), Error> {
    let livre = cabe - saida.GetCurrentPadding()?;
    if livre > 0 {
        let p = escreve.GetBuffer(livre)?;
        fila.tira(std::slice::from_raw_parts_mut(p.cast::<f32>(), livre as usize * CANAIS));
        escreve.ReleaseBuffer(livre, 0)?;
    }
    Ok(())
}
