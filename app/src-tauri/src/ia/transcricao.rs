use super::ligacao::escondido;
use crate::arquivos::pasta_local;
use b4_idioma::tr;
use b4_windows::audio::TAXA_DA_GRAVACAO as TAXA;
use serde_json::Value;
use sha2::{Digest, Sha256};
use std::fs::{self, File};
use std::io::{Read, Seek, SeekFrom};
use std::path::{Path, PathBuf};
use std::process::Stdio;
use std::sync::atomic::{AtomicBool, AtomicU32, Ordering::Relaxed};
use std::time::Duration;

struct Peca {
    nome: &'static str,
    endereco: &'static str,
    soma: &'static str,
    tamanho: u64,
}

const PROGRAMA: Peca = Peca {
    nome: "whisper-bin-x64.zip",
    endereco: "https://github.com/ggml-org/whisper.cpp/releases/download/b5907/whisper-bin-x64.zip",
    soma: "ecca07b277d943e9b9f4712856a144b857271a6b333104e511e1988e80db582b",
    tamanho: 9_168_428,
};
const MODELO: Peca = Peca {
    nome: "ggml-small-q5_1.bin",
    endereco: "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q5_1.bin",
    soma: "ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb",
    tamanho: 190_085_487,
};
static VEZ: AtomicU32 = AtomicU32::new(0);
const CABECA: u64 = 44;
const MUDO: f64 = 40.0;

pub fn pasta() -> PathBuf {
    #[cfg(debug_assertions)]
    if let Some(p) = std::env::var_os("MEUSBUDS_WHISPER") {
        return p.into();
    }
    pasta_local().join("transcricao")
}

fn programa() -> PathBuf {
    pasta().join("Release").join("whisper-cli.exe")
}

pub fn pronta() -> bool {
    programa().is_file() && pasta().join(MODELO.nome).is_file()
}

fn confere(p: &Path, soma: &str) -> bool {
    let Ok(mut f) = File::open(p) else { return false };
    let (mut h, mut b) = (Sha256::new(), vec![0; 1 << 20]);
    while let Ok(n) = f.read(&mut b) {
        if n == 0 {
            return h.finalize().iter().map(|b| format!("{b:02x}")).collect::<String>() == soma;
        }
        h.update(&b[..n]);
    }
    false
}

fn do_windows(nome: &str) -> PathBuf {
    std::env::var_os("SystemRoot").map_or_else(|| PathBuf::from("C:\\Windows"), PathBuf::from).join("System32").join(nome)
}

fn traz(p: &Peca, avisa: &dyn Fn(u64)) -> Result<PathBuf, &'static str> {
    let falhou = tr("Não consegui baixar. Confira a internet e tente de novo.");
    let (pronto, parte) = (pasta().join(p.nome), pasta().join(format!("{}.parte", p.nome)));
    let mut filho = escondido(&do_windows("curl.exe"))
        .args(["--location", "--fail", "--silent", "--proto", "=https", "--output"])
        .arg(&parte)
        .arg(p.endereco)
        .spawn()
        .map_err(|_| falhou)?;
    let fim = loop {
        if let Ok(Some(s)) = filho.try_wait() {
            break s;
        }
        avisa(fs::metadata(&parte).map_or(0, |m| m.len()));
        std::thread::sleep(Duration::from_millis(400));
    };
    if !fim.success() || !confere(&parte, p.soma) {
        let _ = fs::remove_file(&parte);
        return Err(falhou);
    }
    fs::rename(&parte, &pronto).map_err(|_| falhou)?;
    Ok(pronto)
}

pub fn baixa(avisa: impl Fn(u8)) -> Result<(), &'static str> {
    let falhou = tr("Não consegui instalar a transcrição. Confira o espaço em disco.");
    fs::create_dir_all(pasta()).map_err(|_| falhou)?;
    let total = PROGRAMA.tamanho + MODELO.tamanho;
    let parte = |antes: u64| move |n: u64| ((antes + n) * 100 / total).min(99) as u8;
    let zip = traz(&PROGRAMA, &|n| avisa(parte(0)(n)))?;
    let abriu = escondido(&do_windows("tar.exe")).arg("-xf").arg(&zip).arg("-C").arg(pasta()).status().is_ok_and(|s| s.success());
    let _ = fs::remove_file(&zip);
    if !abriu || !programa().is_file() {
        return Err(falhou);
    }
    traz(&MODELO, &|n| avisa(parte(PROGRAMA.tamanho)(n))).map(drop)
}

pub fn remove() {
    let _ = fs::remove_dir_all(pasta());
}

pub fn amostras(wav: &Path) -> u64 {
    fs::metadata(wav).map_or(0, |m| m.len().saturating_sub(CABECA) / 2)
}

pub fn le(wav: &Path, de: u64, quantas: usize) -> Vec<i16> {
    let f = || -> std::io::Result<Vec<u8>> {
        let mut f = File::open(wav)?;
        f.seek(SeekFrom::Start(CABECA + de * 2))?;
        let mut b = Vec::new();
        f.take(quantas as u64 * 2).read_to_end(&mut b)?;
        Ok(b)
    };
    f().unwrap_or_default().chunks_exact(2).map(|p| i16::from_le_bytes([p[0], p[1]])).collect()
}

fn forca(l: &[i16]) -> f64 {
    (l.iter().map(|a| f64::from(*a).powi(2)).sum::<f64>() / l.len().max(1) as f64).sqrt()
}

pub fn corte(l: &[i16]) -> usize {
    let bloco = TAXA as usize / 5;
    let comeco = l.len() * 2 / 3;
    let quieto = (comeco..l.len().saturating_sub(bloco)).step_by(bloco / 2).min_by(|a, b| forca(&l[*a..a + bloco]).total_cmp(&forca(&l[*b..b + bloco])));
    quieto.map_or(l.len(), |i| i + bloco / 2)
}

pub fn muda(l: &[i16]) -> bool {
    l.chunks(TAXA as usize / 2).all(|c| forca(c) < MUDO)
}

pub fn da_saida(v: &Value) -> Vec<(u64, String)> {
    let l = v["transcription"].as_array().into_iter().flatten();
    let texto = |s: &Value| s["text"].as_str().unwrap_or_default().trim().to_string();
    let ruido = |t: &str| t.is_empty() || (t.starts_with(['[', '(', '*']) && t.ends_with([']', ')', '*']));
    l.map(|s| (s["offsets"]["from"].as_u64().unwrap_or(0), texto(s))).filter(|(_, t)| !ruido(t)).collect()
}

pub fn transcreve(l: &[i16], lingua: &str, para: &AtomicBool) -> Option<Vec<(u64, String)>> {
    let base = std::env::temp_dir().join(format!("meus-buds-trecho-{}-{}", std::process::id(), VEZ.fetch_add(1, Relaxed)));
    let (wav, json) = (base.with_extension("wav"), base.with_extension("json"));
    let trecho = b4_windows::audio::Trecho::de_amostras(TAXA, l.to_vec());
    fs::write(&wav, trecho.wav()).ok()?;
    let nucleos = std::thread::available_parallelism().map_or(4, |n| (n.get() / 2).clamp(2, 6));
    let mut filho = escondido(&programa())
        .arg("-m").arg(pasta().join(MODELO.nome))
        .args(["-l", lingua, "-bs", "1", "-t", &nucleos.to_string(), "-np", "-oj", "-of"])
        .arg(&base)
        .arg("-f").arg(&wav)
        .stdout(Stdio::null())
        .stderr(Stdio::null())
        .spawn()
        .ok()?;
    let certo = loop {
        if let Ok(Some(s)) = filho.try_wait() {
            break s.success();
        }
        if para.load(Relaxed) {
            let _ = filho.kill();
            let _ = filho.wait();
            break false;
        }
        std::thread::sleep(Duration::from_millis(100));
    };
    let r = certo.then(|| fs::read(&json).ok()).flatten().and_then(|b| serde_json::from_str(&String::from_utf8_lossy(&b)).ok());
    let _ = (fs::remove_file(&wav), fs::remove_file(&json));
    r.map(|v| da_saida(&v))
}

#[cfg(test)]
mod testes {
    use super::*;
    use serde_json::json;

    #[test]
    fn corta_no_silencio_e_nao_no_meio_da_palavra() {
        let s = TAXA as usize;
        let mut l = vec![5000i16; s * 40];
        l[s * 33..s * 34].fill(0);
        let c = corte(&l);
        assert!((s * 33..=s * 34).contains(&c), "{}", c / s);
        assert!(corte(&[]) == 0 && corte(&[1; 100]) == 100);
        assert!(muda(&vec![10; s * 3]) && !muda(&l));
    }

    #[test]
    fn barulho_nao_vira_fala() {
        let v = json!({"transcription": [{"offsets": {"from": 0}, "text": " [Música]"}, {"offsets": {"from": 900}, "text": " Bom dia."}, {"offsets": {"from": 1}, "text": " "}]});
        assert_eq!(da_saida(&v), [(900, "Bom dia.".to_string())]);
        assert!(da_saida(&json!({})).is_empty());
    }

    #[test]
    #[ignore = "precisa de MEUSBUDS_WHISPER com o programa e o modelo"]
    fn portugues_de_verdade() {
        let wav = pasta().join("reuniao.wav");
        let l = le(&wav, 0, usize::MAX / 4);
        let i = std::time::Instant::now();
        let r = transcreve(&l[..l.len().min(TAXA as usize * 20)], "pt", &AtomicBool::new(false)).unwrap();
        println!("{:?}: {r:?}", i.elapsed());
        assert!(r.iter().any(|(_, t)| t.contains("reunião")));
    }
}
