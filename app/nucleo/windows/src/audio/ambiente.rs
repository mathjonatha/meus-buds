use super::fonte::{self, Comeco, Corrente};
use super::{aparelhos, saida};
use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicBool, AtomicU32, Ordering::Relaxed};
use std::sync::{Arc, Mutex};
use std::time::Duration;
use windows::core::Result;
use windows::Win32::Media::Audio::*;
use windows::Win32::System::Com::CLSCTX_ALL;

pub(super) const TAXA: usize = 48_000;
pub(super) const CANAIS: usize = 2;
pub(super) const EMENDA: usize = TAXA * 5 / 2;
const ENTRADA: f32 = 1.0 / (TAXA as f32 * 2.0);
const FOLGA: i64 = 400 * 10_000;

pub struct Som {
    pub id: String,
    corpo: Corpo,
}

enum Corpo {
    Laco(Vec<i16>),
    Arquivo(PathBuf, Vec<i16>),
}

fn emenda(mut v: Vec<i16>) -> Vec<i16> {
    let quadros = v.len() / CANAIS;
    let n = EMENDA.min(quadros / 3) * CANAIS;
    let corte = quadros * CANAIS - n;
    let mut volta = v.split_off(corte);
    fonte::junta(&mut volta, &v[..n]);
    v[..n].copy_from_slice(&volta[..n]);
    v
}

struct Acaso(u32);

impl Acaso {
    fn passo(&mut self) -> f32 {
        self.0 ^= self.0 << 13;
        self.0 ^= self.0 >> 17;
        self.0 ^= self.0 << 5;
        self.0 as f32 / u32::MAX as f32 * 2.0 - 1.0
    }
}

fn ruido(id: &str, semente: u32) -> Option<Vec<f32>> {
    let mut r = Acaso(semente);
    let n = TAXA * 45 + EMENDA;
    let mut b = [0f32; 6];
    let (mut m, mut grave) = (0f32, 0f32);
    let v: Vec<f32> = match id {
        "branco" => (0..n).map(|_| r.passo()).collect(),
        "rosa" => (0..n)
            .map(|_| {
                let x = r.passo();
                b[0] = 0.99886 * b[0] + x * 0.0555179;
                b[1] = 0.99332 * b[1] + x * 0.0750759;
                b[2] = 0.96900 * b[2] + x * 0.1538520;
                b[3] = 0.86650 * b[3] + x * 0.3104856;
                b[4] = 0.55000 * b[4] + x * 0.5329522;
                b[5] = -0.7616 * b[5] - x * 0.0168980;
                b.iter().sum::<f32>() + x * 0.5362
            })
            .collect(),
        "marrom" => (0..n)
            .map(|_| {
                m = 0.998 * m + 0.02 * r.passo();
                m
            })
            .collect(),
        "cabine" => (0..n)
            .map(|_| {
                let x = r.passo();
                m = 0.985 * m + 0.02 * x;
                grave = 0.9985 * grave + 0.004 * x;
                m + grave * 2.0 + x * 0.012
            })
            .collect(),
        _ => return None,
    };
    let forca = (v.iter().map(|x| x * x).sum::<f32>() / n as f32).sqrt();
    let quer = match id {
        "branco" => 0.035,
        "rosa" => 0.055,
        _ => 0.08,
    };
    Some(v.into_iter().map(|x| x * quer / forca).collect())
}

impl Som {
    pub fn gerado(id: &str) -> Option<Self> {
        let (e, d) = (ruido(id, 0x9E37_79B9)?, ruido(id, 0x7F4A_7C15)?);
        let v = e.iter().zip(&d).flat_map(|(a, b)| [*a, a * 0.35 + b * 0.94]).map(|x| (x * 32_767.0).clamp(-32_767.0, 32_767.0) as i16).collect();
        Some(Self { id: id.into(), corpo: Corpo::Laco(emenda(v)) })
    }

    pub fn do_arquivo(id: &str, arquivo: &Path) -> Option<Self> {
        let corpo = match fonte::comeco(arquivo).ok()? {
            Comeco::Longo(cabeca) => Corpo::Arquivo(arquivo.into(), cabeca),
            Comeco::Inteiro(v) if v.len() > TAXA * CANAIS => Corpo::Laco(emenda(v)),
            Comeco::Inteiro(_) => return None,
        };
        Some(Self { id: id.into(), corpo })
    }
}

struct Camada {
    som: Arc<Som>,
    corrente: Option<Corrente>,
    pos: usize,
    ganho: f32,
}

impl Camada {
    fn nova(som: Arc<Som>) -> Self {
        let corrente = match &som.corpo {
            Corpo::Arquivo(a, cabeca) => Some(Corrente::nova(a.clone(), cabeca.clone())),
            Corpo::Laco(_) => None,
        };
        Self { som, corrente, pos: 0, ganho: 0.0 }
    }

    fn quadro(&mut self) -> Option<[i16; CANAIS]> {
        if let Some(c) = &mut self.corrente {
            return c.quadro();
        }
        let Corpo::Laco(l) = &self.som.corpo else { return None };
        let q = [l[self.pos], l[self.pos + 1]];
        self.pos = (self.pos + CANAIS) % l.len();
        Some(q)
    }
}

#[derive(Default)]
struct Mesa {
    camadas: Vec<Camada>,
    volume: f32,
    geral: f32,
}

impl Mesa {
    fn mistura(&mut self, destino: &mut [f32], sons: &[Arc<Som>], volume: f32, desce: Option<f32>) -> bool {
        for s in sons {
            if !self.camadas.iter().any(|c| Arc::ptr_eq(&c.som, s)) {
                self.camadas.push(Camada::nova(s.clone()));
            }
        }
        destino.fill(0.0);
        let parte = 1.0 / (sons.len().max(1) as f32).sqrt();
        for c in &mut self.camadas {
            let alvo = if sons.iter().any(|s| Arc::ptr_eq(s, &c.som)) { parte } else { 0.0 };
            for q in destino.chunks_exact_mut(CANAIS) {
                let veio = c.quadro();
                if veio.is_some() || alvo < c.ganho {
                    c.ganho += (alvo - c.ganho).clamp(-ENTRADA, ENTRADA);
                }
                if let Some([e, d]) = veio {
                    q[0] += f32::from(e) / 32_768.0 * c.ganho;
                    q[1] += f32::from(d) / 32_768.0 * c.ganho;
                }
            }
        }
        self.camadas.retain(|c| c.ganho > 0.0 || sons.iter().any(|s| Arc::ptr_eq(s, &c.som)));
        for q in destino.chunks_exact_mut(CANAIS) {
            self.volume += (volume - self.volume).clamp(-ENTRADA * 4.0, ENTRADA * 4.0);
            self.geral = desce.map_or(1.0, |d| (self.geral - d).max(0.0));
            q.iter_mut().for_each(|x| *x = (*x * self.volume * self.geral).clamp(-0.98, 0.98));
        }
        desce.is_some() && self.geral <= 0.0
    }
}

#[derive(Default)]
struct Sinais {
    sons: Mutex<Vec<Arc<Som>>>,
    volume: AtomicU32,
    desce_ms: AtomicU32,
    ja: AtomicBool,
}

pub struct Ambiente(Arc<Sinais>);

impl Drop for Ambiente {
    fn drop(&mut self) {
        self.0.ja.store(true, Relaxed);
    }
}

fn ganho(volume: u8) -> f32 {
    (f32::from(volume.min(100)) / 100.0).powi(2) * 4.0
}

impl Ambiente {
    pub fn comeca(sons: Vec<Arc<Som>>, volume: u8, endereco: Option<u64>, fim: impl FnOnce(bool) + Send + 'static) -> Self {
        let s = Arc::new(Sinais::default());
        *s.sons.lock().unwrap_or_else(|e| e.into_inner()) = sons;
        s.volume.store(ganho(volume).to_bits(), Relaxed);
        let dele = s.clone();
        std::thread::spawn(move || {
            crate::inicia_com();
            let caiu = roda(&dele, endereco).is_err();
            fim(caiu);
        });
        Self(s)
    }

    pub fn troca(&self, sons: Vec<Arc<Som>>) {
        *self.0.sons.lock().unwrap_or_else(|e| e.into_inner()) = sons;
    }

    pub fn volume(&self, volume: u8) {
        self.0.volume.store(ganho(volume).to_bits(), Relaxed);
    }

    pub fn acaba_em(&self, tempo: Duration) {
        self.0.desce_ms.store(tempo.as_millis().max(1) as u32, Relaxed);
    }

    pub fn continua(&self) {
        self.0.desce_ms.store(0, Relaxed);
    }
}

fn roda(s: &Sinais, endereco: Option<u64>) -> Result<()> {
    let quadro = (CANAIS * size_of::<f32>()) as u16;
    let f = WAVEFORMATEX {
        wFormatTag: 3,
        nChannels: CANAIS as u16,
        nSamplesPerSec: TAXA as u32,
        nAvgBytesPerSec: TAXA as u32 * u32::from(quadro),
        nBlockAlign: quadro,
        wBitsPerSample: 32,
        cbSize: 0,
    };
    unsafe {
        let d = match endereco {
            Some(e) => saida::endpoint(e).ok_or_else(|| windows::core::Error::from(AUDCLNT_E_DEVICE_INVALIDATED))?,
            None => aparelhos()?.GetDefaultAudioEndpoint(eRender, eConsole)?,
        };
        let c: IAudioClient = d.Activate(CLSCTX_ALL, None)?;
        c.Initialize(AUDCLNT_SHAREMODE_SHARED, AUDCLNT_STREAMFLAGS_AUTOCONVERTPCM | AUDCLNT_STREAMFLAGS_SRC_DEFAULT_QUALITY, FOLGA, 0, &f, None)?;
        let (escreve, cabe): (IAudioRenderClient, u32) = (c.GetService()?, c.GetBufferSize()?);
        let (mut mesa, mut comecou, mut acabou) = (Mesa { geral: 1.0, ..Default::default() }, false, false);
        while !s.ja.load(Relaxed) && !acabou {
            let livre = cabe - c.GetCurrentPadding()?;
            if livre > 0 {
                let sons = s.sons.lock().unwrap_or_else(|e| e.into_inner()).clone();
                let ms = s.desce_ms.load(Relaxed);
                let desce = (ms > 0).then(|| 1000.0 / (ms as f32 * TAXA as f32));
                let p = escreve.GetBuffer(livre)?;
                let destino = std::slice::from_raw_parts_mut(p.cast::<f32>(), livre as usize * CANAIS);
                acabou = mesa.mistura(destino, &sons, f32::from_bits(s.volume.load(Relaxed)), desce);
                escreve.ReleaseBuffer(livre, 0)?;
            }
            if !std::mem::replace(&mut comecou, true) {
                c.Start()?;
            }
            std::thread::sleep(Duration::from_millis(100));
        }
        if acabou {
            std::thread::sleep(Duration::from_millis(400));
        }
        c.Stop()
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    fn salto(v: &[i16]) -> i32 {
        v.chunks_exact(2).zip(v.chunks_exact(2).skip(1)).map(|(a, b)| (i32::from(a[0]) - i32::from(b[0])).abs()).max().unwrap_or(0)
    }

    #[test]
    fn a_volta_nao_estala_nem_perde_forca() {
        let onda: Vec<i16> = (0..TAXA * 10).flat_map(|i| [((i as f32 * 0.0371).sin() * 9000.0) as i16; 2]).collect();
        let antes = salto(&onda);
        let l = emenda(onda);
        assert_eq!(l.len() / CANAIS, TAXA * 10 - EMENDA);
        let volta = (i32::from(l[0]) - i32::from(l[l.len() - 2])).abs();
        assert!(volta <= antes + 40, "{volta} contra {antes}");
        let Corpo::Laco(r) = Som::gerado("branco").unwrap().corpo else { panic!() };
        let forca = |p: &[i16]| (p.iter().map(|x| f64::from(*x).powi(2)).sum::<f64>() / p.len() as f64).sqrt();
        let (meio, comeco) = (forca(&r[r.len() / 2..r.len() / 2 + TAXA]), forca(&r[TAXA..TAXA * 2]));
        assert!((meio / comeco - 1.0).abs() < 0.08, "{meio} {comeco}");
    }

    #[test]
    fn entra_e_sai_aos_poucos_e_troca_sem_buraco() {
        let (a, b) = (Arc::new(Som { id: "a".into(), corpo: Corpo::Laco(vec![16_000; TAXA]) }), Arc::new(Som { id: "b".into(), corpo: Corpo::Laco(vec![16_000; TAXA]) }));
        let mut m = Mesa { geral: 1.0, ..Default::default() };
        let mut d = vec![0f32; TAXA * CANAIS];
        m.mistura(&mut d, &[a.clone()], 1.0, None);
        assert!(d[0].abs() < 0.001 && d[d.len() - 1] > 0.1);
        (0..3).for_each(|_| assert!(!m.mistura(&mut d, &[a.clone()], 1.0, None)));
        m.mistura(&mut d, &[b.clone()], 1.0, None);
        assert!(d.iter().all(|x| *x > 0.3), "um sobe enquanto o outro desce");
        (0..3).for_each(|_| assert!(!m.mistura(&mut d, &[b.clone()], 1.0, None)));
        assert_eq!(m.camadas.len(), 1);
        let passo = 1.0 / (2.0 * TAXA as f32);
        assert!(!m.mistura(&mut d, &[b.clone()], 1.0, Some(passo)));
        assert!(m.mistura(&mut d, &[b.clone()], 1.0, Some(passo * 1.01)) && d[d.len() - 1] == 0.0);
    }

    #[test]
    fn volume_no_meio_e_o_original() {
        assert_eq!((ganho(50), ganho(0), ganho(255)), (1.0, 0.0, 4.0));
    }

    #[test]
    fn todos_os_sons_da_pasta_abrem() {
        crate::inicia_com();
        let pasta = Path::new(env!("CARGO_MANIFEST_DIR")).join("../../../web/sons");
        let l: Vec<_> = std::fs::read_dir(pasta).into_iter().flatten().flatten().map(|a| a.path()).filter(|a| a.extension().is_some_and(|e| e == "m4a")).collect();
        std::thread::scope(|t| {
            for parte in l.chunks(l.len().div_ceil(6).max(1)) {
                t.spawn(move || {
                    crate::inicia_com();
                    for a in parte {
                        let s = Som::do_arquivo("x", a).unwrap_or_else(|| panic!("{}", a.display()));
                        let (Corpo::Laco(v) | Corpo::Arquivo(_, v)) = &s.corpo;
                        assert!(v.len() >= EMENDA * CANAIS && v.iter().any(|x| x.abs() > 100), "{}", a.display());
                    }
                });
            }
        });
        let n = l.len();
        println!("{n} sons");
    }

    #[test]
    #[ignore = "abre a saída de som do computador, com volume zero"]
    fn abre_a_saida_troca_e_acaba() {
        crate::inicia_com();
        let (tx, rx) = std::sync::mpsc::channel();
        let som = |id| Arc::new(Som::gerado(id).unwrap());
        let a = Ambiente::comeca(vec![som("rosa")], 0, None, move |caiu| {
            let _ = tx.send(caiu);
        });
        std::thread::sleep(Duration::from_secs(2));
        a.troca(vec![som("marrom")]);
        std::thread::sleep(Duration::from_secs(1));
        assert!(rx.try_recv().is_err(), "continua tocando");
        a.acaba_em(Duration::from_secs(1));
        assert_eq!(rx.recv_timeout(Duration::from_secs(4)), Ok(false));
    }
}
