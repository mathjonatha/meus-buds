use super::{aparelhos, saida};
use std::sync::atomic::{AtomicBool, Ordering::Relaxed};
use std::time::Duration;
use windows::core::Result;
use windows::Win32::Media::Audio::Endpoints::IAudioEndpointVolume;
use windows::Win32::Media::Audio::*;
use windows::Win32::System::Com::CLSCTX_ALL;

const FOLGA: i64 = 200 * 10_000;
const TAXA: u32 = 24_000;

#[derive(Debug, Clone, PartialEq)]
pub struct Trecho {
    taxa: u32,
    canais: u16,
    amostras: Vec<i16>,
}

impl Trecho {
    pub fn de_amostras(taxa: u32, amostras: Vec<i16>) -> Self {
        Self { taxa, canais: 1, amostras }
    }

    pub fn do_wav(b: &[u8]) -> Option<Self> {
        if b.get(..4)? != b"RIFF" || b.get(8..12)? != b"WAVE" {
            return None;
        }
        let n16 = |i: usize| Some(u16::from_le_bytes(b.get(i..i + 2)?.try_into().ok()?));
        let n32 = |i: usize| Some(u32::from_le_bytes(b.get(i..i + 4)?.try_into().ok()?));
        let (mut i, mut jeito) = (12, None);
        while let Some(tamanho) = n32(i + 4) {
            let (dentro, fim) = (i + 8, (i + 8).saturating_add(tamanho as usize).min(b.len()));
            match &b[i..i + 4] {
                b"fmt " if n16(dentro + 14)? == 16 => jeito = Some((n16(dentro + 2)?, n32(dentro + 4)?)),
                b"data" => {
                    let (canais, taxa) = jeito?;
                    let amostras = b[dentro..fim].chunks_exact(2).map(|p| i16::from_le_bytes([p[0], p[1]])).collect();
                    return Some(Self { taxa, canais, amostras });
                }
                _ => {}
            }
            i = fim + (tamanho as usize & 1);
        }
        None
    }

    pub fn notas(l: &[(f32, u32)]) -> Self {
        let mut amostras = Vec::new();
        for &(tom, ms) in l {
            let n = TAXA * ms / 1000;
            amostras.extend((0..n).map(|i| {
                let t = i as f32 / TAXA as f32;
                let borda = (i as f32 / 240.0).min(1.0) * (1.0 - i as f32 / n as f32);
                ((t * tom * std::f32::consts::TAU).sin() * borda * 7_000.0) as i16
            }));
        }
        Self { taxa: TAXA, canais: 1, amostras }
    }

    pub fn wav(&self) -> Vec<u8> {
        let dados = self.amostras.len() as u32 * 2;
        let quadro = self.canais * 2;
        let mut b = cabeca_wav(self.taxa, self.canais, quadro, dados);
        b.extend(self.amostras.iter().flat_map(|a| a.to_le_bytes()));
        b
    }

    pub fn dura(&self) -> Duration {
        Duration::from_millis(self.amostras.len() as u64 * 1000 / (u64::from(self.taxa) * u64::from(self.canais)).max(1))
    }
}

pub(super) fn cabeca_wav(taxa: u32, canais: u16, quadro: u16, dados: u32) -> Vec<u8> {
    let mut b = Vec::with_capacity(44);
    b.extend(b"RIFF");
    b.extend((dados + 36).to_le_bytes());
    b.extend(b"WAVEfmt ");
    b.extend(16u32.to_le_bytes());
    b.extend(1u16.to_le_bytes());
    b.extend(canais.to_le_bytes());
    b.extend(taxa.to_le_bytes());
    b.extend((taxa * u32::from(quadro)).to_le_bytes());
    b.extend(quadro.to_le_bytes());
    b.extend(16u16.to_le_bytes());
    b.extend(b"data");
    b.extend(dados.to_le_bytes());
    b
}

fn onde(endereco: Option<u64>) -> Result<IMMDevice> {
    match endereco.and_then(saida::endpoint) {
        Some(d) => Ok(d),
        None => unsafe { aparelhos()?.GetDefaultAudioEndpoint(eRender, eConsole) },
    }
}

pub fn toca(t: &Trecho, endereco: Option<u64>, para: &AtomicBool) -> bool {
    passa(t, endereco, para).is_ok()
}

fn passa(t: &Trecho, endereco: Option<u64>, para: &AtomicBool) -> Result<()> {
    let quadro = t.canais * 2;
    let f = WAVEFORMATEX {
        wFormatTag: 1,
        nChannels: t.canais,
        nSamplesPerSec: t.taxa,
        nAvgBytesPerSec: t.taxa * u32::from(quadro),
        nBlockAlign: quadro,
        wBitsPerSample: 16,
        cbSize: 0,
    };
    unsafe {
        let c: IAudioClient = onde(endereco)?.Activate(CLSCTX_ALL, None)?;
        c.Initialize(AUDCLNT_SHAREMODE_SHARED, AUDCLNT_STREAMFLAGS_AUTOCONVERTPCM | AUDCLNT_STREAMFLAGS_SRC_DEFAULT_QUALITY, FOLGA, 0, &f, None)?;
        let (escreve, cabe): (IAudioRenderClient, u32) = (c.GetService()?, c.GetBufferSize()?);
        let mut resto = t.amostras.as_slice();
        let mut comecou = false;
        while !para.load(Relaxed) {
            let ocupado = c.GetCurrentPadding()?;
            let n = (cabe - ocupado).min((resto.len() / usize::from(t.canais)) as u32);
            if n > 0 {
                let (vai, fica) = resto.split_at(n as usize * usize::from(t.canais));
                let p = escreve.GetBuffer(n)?;
                std::ptr::copy_nonoverlapping(vai.as_ptr(), p.cast::<i16>(), vai.len());
                escreve.ReleaseBuffer(n, 0)?;
                resto = fica;
            } else if resto.is_empty() && ocupado == 0 {
                break;
            }
            if !std::mem::replace(&mut comecou, true) {
                c.Start()?;
            }
            std::thread::sleep(Duration::from_millis(20));
        }
        c.Stop()
    }
}

pub fn volume_do_fone(endereco: u64) -> Option<u8> {
    unsafe {
        let v: IAudioEndpointVolume = saida::endpoint(endereco)?.Activate(CLSCTX_ALL, None).ok()?;
        v.GetMasterVolumeLevelScalar().ok().map(|n| (n * 100.0).round() as u8)
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn wav_partido_nao_derruba() {
        let mut w = b"RIFF\0\0\0\0WAVEfmt \x10\0\0\0\x01\0\x01\0\x80\x3e\0\0\0\x7d\0\0\x02\0\x10\0data\x04\0\0\0\x01\0\x02\0".to_vec();
        let t = Trecho::do_wav(&w).unwrap();
        assert_eq!((t.taxa, t.canais, t.amostras.as_slice()), (16_000, 1, &[1, 2][..]));
        for n in 0..w.len() {
            let _ = Trecho::do_wav(&w[..n]);
        }
        w[0] = 0;
        assert!(Trecho::do_wav(&w).is_none());
    }

    #[test]
    fn toque_curto_e_baixo() {
        let t = Trecho::notas(&[(660.0, 90), (880.0, 110)]);
        assert_eq!(t.dura(), Duration::from_millis(200));
        assert!(t.amostras.iter().all(|a| a.abs() <= 7_000) && t.amostras.last().is_some_and(|a| a.abs() < 200));
    }
}
