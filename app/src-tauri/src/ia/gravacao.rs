use super::cerebro::{Cerebro, Falha, Papel};
use super::transcricao::{amostras, corte, le, muda, pronta, transcreve};
use crate::arquivos::{self, pasta};
use b4_windows::audio::TAXA_DA_GRAVACAO as TAXA;
use serde::{Deserialize, Serialize};
use std::path::PathBuf;
use std::sync::atomic::{AtomicBool, Ordering::Relaxed};
use std::sync::Mutex;
use std::time::Duration;

const PASTA: &str = "gravacoes";
const TRECHO: usize = TAXA as usize * 45;
const POUCO: usize = TAXA as usize / 2;
static FICHA: Mutex<()> = Mutex::new(());
static UMA_POR_VEZ: Mutex<()> = Mutex::new(());

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Fala {
    pub ms: u64,
    pub texto: String,
}

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Troca {
    pub pergunta: String,
    pub resposta: String,
}

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Gravacao {
    pub id: String,
    pub nome: String,
    pub quando: u64,
    pub segundos: u64,
    pub microfone: String,
    pub lingua: String,
    pub falas: Vec<Fala>,
    pub lido: u64,
    pub transcrita: bool,
    pub resumo: String,
    pub trocas: Vec<Troca>,
}

pub fn id_certo(id: &str) -> bool {
    (8..=20).contains(&id.len()) && id.chars().all(|c| c.is_ascii_digit() || c == '-')
}

pub fn wav(id: &str) -> PathBuf {
    pasta().join(PASTA).join(format!("{id}.wav"))
}

fn ficha(id: &str) -> String {
    format!("{PASTA}/{id}.json")
}

pub fn abre(id: &str) -> Option<Gravacao> {
    id_certo(id).then(|| arquivos::le(&ficha(id))).flatten()
}

pub fn guarda(g: &Gravacao) {
    let _ = std::fs::create_dir_all(pasta().join(PASTA));
    arquivos::grava(&ficha(&g.id), g);
}

pub fn muda_a(id: &str, f: impl FnOnce(&mut Gravacao)) {
    let _uma = FICHA.lock();
    if let Some(mut g) = abre(id) {
        f(&mut g);
        guarda(&g);
    }
}

pub fn apaga(id: &str) {
    let _uma = FICHA.lock();
    if id_certo(id) {
        let _ = std::fs::remove_file(wav(id));
        arquivos::apaga(&ficha(id));
    }
}

pub fn todas() -> Vec<Gravacao> {
    let Ok(l) = std::fs::read_dir(pasta().join(PASTA)) else { return Vec::new() };
    let ids = l.filter_map(|a| a.ok()?.file_name().to_str()?.strip_suffix(".json").map(String::from));
    let com_duracao = |mut g: Gravacao| {
        if g.segundos == 0 {
            g.segundos = amostras(&wav(&g.id)) / u64::from(TAXA);
        }
        g
    };
    let mut l: Vec<_> = ids.filter_map(|id| abre(&id)).map(com_duracao).collect();
    l.sort_by(|a, b| b.id.cmp(&a.id));
    l
}

fn relogio(ms: u64) -> String {
    let s = ms / 1000;
    format!("{:02}:{:02}:{:02}", s / 3600, s / 60 % 60, s % 60)
}

pub fn texto(g: &Gravacao) -> String {
    g.falas.iter().map(|f| format!("[{}] {}\n", relogio(f.ms), f.texto)).collect()
}

pub fn acompanha(id: &str, gravando: &AtomicBool, para: &AtomicBool, mudou: &dyn Fn()) -> bool {
    let _uma = UMA_POR_VEZ.lock();
    loop {
        let Some(g) = abre(id).filter(|_| pronta() && !para.load(Relaxed)) else { return false };
        let ainda = gravando.load(Relaxed);
        let falta = amostras(&wav(id)).saturating_sub(g.lido) as usize;
        if ainda && falta < TRECHO {
            std::thread::sleep(Duration::from_millis(700));
            continue;
        }
        if falta < POUCO {
            muda_a(id, |g| g.transcrita = true);
            mudou();
            return true;
        }
        let l = le(&wav(id), g.lido, TRECHO);
        let n = if falta > TRECHO || ainda { corte(&l) } else { l.len() };
        let comeco = g.lido * 1000 / u64::from(TAXA);
        let Some(falas) = (if muda(&l[..n]) { Some(Vec::new()) } else { transcreve(&l[..n], &g.lingua, para) }) else { return false };
        muda_a(id, |g| {
            g.falas.extend(falas.into_iter().map(|(ms, texto)| Fala { ms: comeco + ms, texto }));
            g.lido += n as u64;
        });
        mudou();
    }
}

fn pergunta(g: &Gravacao, tipo: &str, fala: &str, idioma: &'static str) -> Result<String, Falha> {
    let antes: String = g.trocas.iter().rev().take(4).rev().map(|t| format!("Pergunta: {}\nResposta: {}\n", t.pergunta, t.resposta)).collect();
    let tudo = format!("<transcricao>\n{}</transcricao>\n{antes}\n{fala}", texto(g));
    Cerebro::novo(tipo, Papel::Gravacao { idioma })?.pergunta(&tudo, &AtomicBool::new(false))
}

pub fn resume(id: &str, tipo: &str, idioma: &'static str) -> Result<String, Falha> {
    let g = abre(id).ok_or(Falha::Recusou)?;
    let r = pergunta(&g, tipo, super::texto("pede_resumo"), idioma)?;
    muda_a(id, |g| g.resumo = r.clone());
    Ok(r)
}

pub fn responde(id: &str, tipo: &str, fala: &str, idioma: &'static str) -> Result<String, Falha> {
    let g = abre(id).ok_or(Falha::Recusou)?;
    let r = pergunta(&g, tipo, fala, idioma)?;
    muda_a(id, |g| g.trocas.push(Troca { pergunta: fala.into(), resposta: r.clone() }));
    Ok(r)
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn id_estranho_nao_alcanca_outro_arquivo() {
        for id in ["../config", "..\\..\\x", "", "20261225-1030/../x", "a20261225"] {
            assert!(!id_certo(id) && abre(id).is_none(), "{id}");
        }
        let g = Gravacao { id: "20990101-000000".into(), falas: vec![Fala { ms: 3_725_000, texto: "Oi".into() }], ..Default::default() };
        guarda(&g);
        assert_eq!(abre(&g.id), Some(g.clone()));
        assert_eq!(texto(&g), "[01:02:05] Oi\n");
        assert!(todas().contains(&g));
        apaga(&g.id);
        assert!(abre(&g.id).is_none());
    }

    #[test]
    fn duas_partes_escrevendo_juntas_nao_perdem_nada() {
        let id = "20990103-000000";
        guarda(&Gravacao { id: id.into(), ..Default::default() });
        std::thread::scope(|s| {
            for _ in 0..4 {
                s.spawn(|| (0..15).for_each(|_| muda_a(id, |g| g.falas.push(Fala::default()))));
            }
        });
        assert_eq!(abre(id).unwrap().falas.len(), 60);
        apaga(id);
    }

    #[test]
    #[ignore = "precisa de MEUSBUDS_WHISPER e da conta do Claude Code"]
    fn grava_transcreve_e_pergunta_de_verdade() {
        let id = "20990102-000000";
        guarda(&Gravacao { id: id.into(), lingua: "pt".into(), ..Default::default() });
        std::fs::copy(super::super::transcricao::pasta().join("reuniao.wav"), wav(id)).unwrap();
        assert!(acompanha(id, &AtomicBool::new(false), &AtomicBool::new(false), &|| ()));
        println!("{}", texto(&abre(id).unwrap()));
        println!("resumo: {}", resume(id, "claude_code", "português do Brasil").unwrap());
        let r = responde(id, "claude_code", "Quem cuida do orçamento e até quando?", "português do Brasil").unwrap();
        println!("resposta: {r}");
        assert!(r.contains("Ana") || r.contains("ANA"));
        apaga(id);
    }
}
