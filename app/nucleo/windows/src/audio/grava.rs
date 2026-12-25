use super::escuta::Fim;
use super::toca::cabeca_wav;
use super::{aparelhos, conexao};
use serde::Serialize;
use std::collections::VecDeque;
use std::fs::File;
use std::io::{Seek, SeekFrom, Write};
use std::path::PathBuf;
use std::sync::atomic::{AtomicBool, AtomicU32, Ordering::Relaxed};
use std::sync::Arc;
use std::time::Duration;
use windows::core::{Error, HSTRING};
use windows::Win32::Devices::FunctionDiscovery::PKEY_Device_FriendlyName;
use windows::Win32::Foundation::E_ACCESSDENIED;
use windows::Win32::Media::Audio::*;
use windows::Win32::System::Com::{CLSCTX_ALL, STGM_READ};

pub const TAXA: u32 = 16_000;
const FOLGA: i64 = 500 * 10_000;
const ATRASO: usize = TAXA as usize / 2;
const MAXIMO: u64 = TAXA as u64 * 4 * 3600;

#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct Entrada {
    pub id: String,
    pub nome: String,
    pub do_fone: bool,
}

#[derive(Default)]
struct Sinais {
    para: AtomicBool,
    nivel: AtomicU32,
}

pub struct Gravador(Arc<Sinais>);

impl Drop for Gravador {
    fn drop(&mut self) {
        self.0.para.store(true, Relaxed);
    }
}

pub fn entradas(endereco: u64) -> Vec<Entrada> {
    let l = || unsafe {
        let l = aparelhos().ok()?.EnumAudioEndpoints(eCapture, DEVICE_STATE_ACTIVE).ok()?;
        Some((0..l.GetCount().ok()?).filter_map(|i| l.Item(i).ok()).filter_map(|d| entrada(&d, endereco)).collect())
    };
    l().unwrap_or_default()
}

fn entrada(d: &IMMDevice, endereco: u64) -> Option<Entrada> {
    unsafe {
        let nome = d.OpenPropertyStore(STGM_READ).ok()?.GetValue(&PKEY_Device_FriendlyName).ok()?.to_string();
        let do_fone = endereco != 0 && conexao::filtro(d).is_some_and(|f| conexao::e_do_fone(&f, endereco));
        Some(Entrada { id: d.GetId().ok()?.to_string().ok()?, nome, do_fone })
    }
}

fn abre(d: &IMMDevice, sinais: u32) -> Result<(IAudioClient, IAudioCaptureClient), Error> {
    let f = WAVEFORMATEX { wFormatTag: 1, nChannels: 1, nSamplesPerSec: TAXA, nAvgBytesPerSec: TAXA * 2, nBlockAlign: 2, wBitsPerSample: 16, cbSize: 0 };
    unsafe {
        let c: IAudioClient = d.Activate(CLSCTX_ALL, None)?;
        c.Initialize(AUDCLNT_SHAREMODE_SHARED, sinais | AUDCLNT_STREAMFLAGS_AUTOCONVERTPCM | AUDCLNT_STREAMFLAGS_SRC_DEFAULT_QUALITY, FOLGA, 0, &f, None)?;
        let le = c.GetService()?;
        c.Start()?;
        Ok((c, le))
    }
}

fn capta(le: &IAudioCaptureClient, mut poe: impl FnMut(i16)) -> Result<(), Error> {
    unsafe {
        while le.GetNextPacketSize()? > 0 {
            let (mut p, mut n, mut sinais) = (std::ptr::null_mut(), 0, 0);
            le.GetBuffer(&mut p, &mut n, &mut sinais, None, None)?;
            if sinais & AUDCLNT_BUFFERFLAGS_SILENT.0 as u32 != 0 || p.is_null() {
                (0..n).for_each(|_| poe(0));
            } else {
                std::slice::from_raw_parts(p.cast::<i16>(), n as usize).iter().for_each(|a| poe(*a));
            }
            le.ReleaseBuffer(n)?;
        }
    }
    Ok(())
}

fn motivo(e: Error) -> Fim {
    match e.code() {
        E_ACCESSDENIED => Fim::SemPermissao,
        AUDCLNT_E_DEVICE_INVALIDATED => Fim::SemMicrofone,
        c => Fim::Falhou(c.0),
    }
}

pub fn mistura(a: i16, b: i16) -> i16 {
    a.saturating_add(b)
}

impl Gravador {
    pub fn comeca(microfone: String, com_o_computador: bool, arquivo: PathBuf, fim: impl FnOnce(u64, Option<Fim>) + Send + 'static) -> Self {
        let s = Arc::new(Sinais::default());
        let dele = s.clone();
        std::thread::spawn(move || {
            crate::inicia_com();
            let mut n = 0;
            let r = roda(&microfone, com_o_computador, &arquivo, &dele, &mut n);
            fim(n, r.err());
        });
        Self(s)
    }

    pub fn nivel(&self) -> u32 {
        self.0.nivel.swap(0, Relaxed) * 100 / 32_768
    }
}

fn roda(microfone: &str, com_o_computador: bool, arquivo: &PathBuf, s: &Sinais, total: &mut u64) -> Result<(), Fim> {
    let a = aparelhos().map_err(motivo)?;
    let mic = unsafe {
        if microfone.is_empty() { a.GetDefaultAudioEndpoint(eCapture, eConsole) } else { a.GetDevice(&HSTRING::from(microfone)) }.map_err(|_| Fim::SemMicrofone)?
    };
    let (_c, le) = abre(&mic, 0).map_err(motivo)?;
    let computador = com_o_computador.then(|| unsafe { a.GetDefaultAudioEndpoint(eRender, eConsole) }.and_then(|d| abre(&d, AUDCLNT_STREAMFLAGS_LOOPBACK)).ok()).flatten();
    let falhou = |_| Fim::Falhou(0);
    let mut f = File::create(arquivo).map_err(falhou)?;
    f.write_all(&cabeca_wav(TAXA, 1, 2, 0)).map_err(falhou)?;
    let (mut fila, mut bloco) = (VecDeque::<i16>::new(), Vec::<u8>::new());
    while !s.para.load(Relaxed) && *total < MAXIMO {
        std::thread::sleep(Duration::from_millis(60));
        if let Some((_, l)) = &computador {
            let _ = capta(l, |x| fila.push_back(x));
            let sobra = fila.len().saturating_sub(ATRASO);
            fila.drain(..sobra);
        }
        let mut pico = 0;
        let r = capta(&le, |x| {
            let x = mistura(x, fila.pop_front().unwrap_or(0));
            pico = pico.max(u32::from(x.unsigned_abs()));
            bloco.extend(x.to_le_bytes());
        });
        s.nivel.fetch_max(pico, Relaxed);
        if !bloco.is_empty() {
            *total += bloco.len() as u64 / 2;
            let mut grava = || -> std::io::Result<()> {
                f.write_all(&bloco)?;
                f.seek(SeekFrom::Start(0))?;
                f.write_all(&cabeca_wav(TAXA, 1, 2, *total as u32 * 2))?;
                f.seek(SeekFrom::End(0)).map(drop)
            };
            grava().map_err(falhou)?;
            bloco.clear();
        }
        r.map_err(motivo)?;
    }
    Ok(())
}
