use super::ambiente::{CANAIS, EMENDA, TAXA};
use std::path::{Path, PathBuf};
use std::sync::mpsc::{sync_channel, Receiver, SyncSender};
use windows::core::{Result, HSTRING};
use windows::Win32::Media::MediaFoundation::*;

const FAIXA: u32 = MF_SOURCE_READER_FIRST_AUDIO_STREAM.0 as u32;
const JUNTA: usize = EMENDA * CANAIS;
const BLOCO: usize = TAXA / 2 * CANAIS;
const ADIANTADOS: usize = 3;

struct Leitor(IMFSourceReader);

impl Leitor {
    fn abre(arquivo: &Path) -> Result<Self> {
        unsafe {
            MFStartup(MF_VERSION, MFSTARTUP_LITE)?;
            let le = MFCreateSourceReaderFromURL(&HSTRING::from(arquivo), None)?;
            let t = MFCreateMediaType()?;
            t.SetGUID(&MF_MT_MAJOR_TYPE, &MFMediaType_Audio)?;
            t.SetGUID(&MF_MT_SUBTYPE, &MFAudioFormat_PCM)?;
            t.SetUINT32(&MF_MT_AUDIO_BITS_PER_SAMPLE, 16)?;
            t.SetUINT32(&MF_MT_AUDIO_SAMPLES_PER_SECOND, TAXA as u32)?;
            t.SetUINT32(&MF_MT_AUDIO_NUM_CHANNELS, CANAIS as u32)?;
            le.SetCurrentMediaType(FAIXA, None, &t)?;
            Ok(Self(le))
        }
    }

    fn le(&self, v: &mut Vec<i16>) -> Result<bool> {
        unsafe {
            let (mut sinais, mut amostra) = (0, None);
            self.0.ReadSample(FAIXA, 0, None, Some(&mut sinais), None, Some(&mut amostra))?;
            if let Some(a) = amostra {
                let b = a.ConvertToContiguousBuffer()?;
                let (mut p, mut n) = (std::ptr::null_mut(), 0);
                b.Lock(&mut p, None, Some(&mut n))?;
                v.extend(std::slice::from_raw_parts(p, n as usize).chunks_exact(2).map(|x| i16::from_le_bytes([x[0], x[1]])));
                b.Unlock()?;
            }
            Ok(sinais & MF_SOURCE_READERF_ENDOFSTREAM.0 as u32 == 0)
        }
    }
}

pub(super) enum Comeco {
    Inteiro(Vec<i16>),
    Longo(Vec<i16>),
}

pub(super) fn comeco(arquivo: &Path) -> Result<Comeco> {
    let (l, mut v) = (Leitor::abre(arquivo)?, Vec::new());
    while l.le(&mut v)? {
        if v.len() > JUNTA * 3 + BLOCO {
            v.truncate(JUNTA);
            v.shrink_to_fit();
            return Ok(Comeco::Longo(v));
        }
    }
    Ok(Comeco::Inteiro(v))
}

pub(super) fn junta(fim: &mut [i16], comeco: &[i16]) {
    let n = fim.len() / CANAIS;
    for (i, (f, c)) in fim.chunks_exact_mut(CANAIS).zip(comeco.chunks_exact(CANAIS)).enumerate() {
        let k = (i as f32 + 0.5) / n as f32 * std::f32::consts::FRAC_PI_2;
        for (f, c) in f.iter_mut().zip(c) {
            *f = (f32::from(*c) * k.sin() + f32::from(*f) * k.cos()).clamp(-32_767.0, 32_767.0) as i16;
        }
    }
}

fn corre(arquivo: &Path, cabeca: &[i16], tx: &SyncSender<Vec<i16>>) -> Option<()> {
    let (mut v, mut pula) = (Vec::new(), 0);
    loop {
        let l = Leitor::abre(arquivo).ok()?;
        let mut segue = true;
        while segue {
            segue = l.le(&mut v).ok()?;
            let sai = pula.min(v.len());
            v.drain(..sai);
            pula -= sai;
            while v.len() >= JUNTA + BLOCO {
                tx.send(v.drain(..BLOCO).collect()).ok()?;
            }
        }
        let fim = v.len().checked_sub(JUNTA)?;
        junta(&mut v[fim..], cabeca);
        tx.send(std::mem::take(&mut v)).ok()?;
        pula = JUNTA;
    }
}

pub(super) struct Corrente {
    rx: Receiver<Vec<i16>>,
    bloco: Vec<i16>,
    pos: usize,
}

impl Corrente {
    pub fn nova(arquivo: PathBuf, cabeca: Vec<i16>) -> Self {
        let (tx, rx) = sync_channel(ADIANTADOS);
        std::thread::spawn(move || {
            crate::inicia_com();
            corre(&arquivo, &cabeca, &tx)
        });
        Self { rx, bloco: Vec::new(), pos: 0 }
    }

    pub fn quadro(&mut self) -> Option<[i16; CANAIS]> {
        if self.pos >= self.bloco.len() {
            self.bloco = self.rx.try_recv().ok()?;
            self.pos = 0;
        }
        self.pos += CANAIS;
        Some([self.bloco[self.pos - 2], self.bloco[self.pos - 1]])
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn aos_poucos_sai_igual_ao_som_inteiro_e_repete_sem_estalo() {
        crate::inicia_com();
        let a = Path::new(env!("CARGO_MANIFEST_DIR")).join("../../../web/sons/lareira_chuva.m4a");
        let (l, mut tudo) = (Leitor::abre(&a).unwrap(), Vec::new());
        while l.le(&mut tudo).unwrap() {}
        let Comeco::Longo(cabeca) = comeco(&a).unwrap() else { panic!("era para ser longo") };
        assert_eq!(cabeca, tudo[..JUNTA]);
        let mut c = Corrente::nova(a, cabeca);
        let mut sai = Vec::new();
        while sai.len() < tudo.len() + TAXA * CANAIS {
            match c.quadro() {
                Some(q) => sai.extend(q),
                None => std::thread::sleep(std::time::Duration::from_millis(1)),
            }
        }
        let fim = tudo.len() - JUNTA;
        assert!(sai[..fim] == tudo[..fim], "o corpo é o mesmo");
        assert!(sai[tudo.len()..] == tudo[JUNTA..JUNTA + sai.len() - tudo.len()], "a volta continua de onde a emenda parou");
        let salto = |v: &[i16]| v.chunks_exact(2).zip(v.chunks_exact(2).skip(1)).map(|(a, b)| (i32::from(a[0]) - i32::from(b[0])).abs()).max().unwrap();
        assert!(salto(&sai[fim - 200..]) <= salto(&tudo) * 3 / 2, "sem estalo");
    }
}
