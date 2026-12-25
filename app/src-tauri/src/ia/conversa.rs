use super::cerebro::{Cerebro, Falha, Papel};
use super::CATALOGO;
use b4_idioma::tr;
use b4_windows::audio::{toca, Trecho};
use b4_windows::voz::{fala, ouve, Ouvido};
use serde::Serialize;
use std::sync::atomic::{AtomicBool, Ordering::Relaxed};
use std::sync::{Arc, LazyLock, Mutex};
use std::time::Duration;

const ESPERA: Duration = Duration::from_secs(8);
const ESPERA_TRADUZINDO: Duration = Duration::from_secs(20);
const SILENCIOS: u8 = 2;
const SILENCIOS_TRADUZINDO: u8 = 6;
static UMA_VOZ: LazyLock<Mutex<()>> = LazyLock::new(Mutex::default);

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize)]
#[serde(rename_all = "snake_case")]
pub enum Fase {
    Chamando,
    Ouvindo,
    Pensando,
    Falando,
}

#[derive(Debug, Clone, PartialEq)]
pub enum Passo {
    Fase(Fase),
    Disse { eu: bool, texto: String },
    Fim(Option<&'static str>),
}

#[derive(Debug, Clone)]
pub struct Pedido {
    pub cerebro: String,
    pub papel: Papel,
    pub ouve: String,
    pub fala: String,
    pub voz: String,
    pub endereco: Option<u64>,
}

#[derive(Default)]
struct Sinais {
    acaba: AtomicBool,
    cala: AtomicBool,
}

pub struct Ligacao(Arc<Sinais>);

impl Drop for Ligacao {
    fn drop(&mut self) {
        self.0.acaba.store(true, Relaxed);
        self.0.cala.store(true, Relaxed);
    }
}

impl Ligacao {
    pub fn comeca(p: Pedido, passo: impl Fn(Passo) + Send + 'static) -> Self {
        let s = Arc::new(Sinais::default());
        let dele = s.clone();
        std::thread::spawn(move || {
            b4_windows::inicia_com();
            let fim = roda(&p, &dele, &passo);
            toca(&Trecho::notas(&[(660.0, 110), (440.0, 160)]), p.endereco, &AtomicBool::new(false));
            passo(Passo::Fim(fim));
        });
        Self(s)
    }

    pub fn cala(&self) {
        self.0.cala.store(true, Relaxed);
    }
}

pub fn despedida(t: &str) -> bool {
    let limpo: String = t.to_lowercase().chars().filter(|c| c.is_alphanumeric() || *c == ' ').collect();
    let palavras: Vec<_> = limpo.split_whitespace().collect();
    let junto = palavras.join(" ");
    let mut fim = CATALOGO["despedidas"].as_array().into_iter().flatten().filter_map(|f| f.as_str());
    palavras.len() <= 4 && fim.any(|f| junto == f || junto.ends_with(&format!(" {f}")))
}

pub fn para_falar(t: &str) -> String {
    let sem_sinais: String = t.chars().filter(|c| !matches!(c, '*' | '_' | '#' | '`' | '~' | '>' | '|') && !('\u{1f000}'..='\u{1faff}').contains(c) && !('\u{2600}'..='\u{27bf}').contains(c)).collect();
    let palavras = sem_sinais.split_whitespace().filter(|p| !p.contains("://"));
    palavras.collect::<Vec<_>>().join(" ").chars().take(900).collect()
}

fn problema(o: &Ouvido) -> Option<&'static str> {
    Some(match o {
        Ouvido::SemConsentimento => tr("Falta ligar o reconhecimento de fala online do Windows."),
        Ouvido::SemMicrofone => tr("O Windows está bloqueando o microfone. Libere em Configurações, Privacidade, Microfone."),
        Ouvido::SemIdioma => tr("O Windows não tem o reconhecimento de fala deste idioma. Instale em Hora e idioma."),
        Ouvido::Falhou(_) => tr("O microfone não pôde ser aberto agora."),
        _ => return None,
    })
}

fn motivo(f: Falha) -> Option<&'static str> {
    Some(match f {
        Falha::SemPrograma => tr("Não encontrei a IA escolhida. Confira se ela está aberta e conectada."),
        Falha::Demorou => tr("A IA demorou demais para responder."),
        Falha::Recusou => tr("A IA não respondeu. Confira se você está na sua conta e se ainda há limite de uso."),
        Falha::Parou => return None,
    })
}

fn roda(p: &Pedido, s: &Sinais, passo: &dyn Fn(Passo)) -> Option<&'static str> {
    let traduz = matches!(p.papel, Papel::Traduz { .. });
    let (espera, limite) = if traduz { (ESPERA_TRADUZINDO, SILENCIOS_TRADUZINDO) } else { (ESPERA, SILENCIOS) };
    let toque = |l: &[(f32, u32)]| toca(&Trecho::notas(l), p.endereco, &s.acaba);
    passo(Passo::Fase(Fase::Chamando));
    toque(&[(440.0, 120), (660.0, 160)]);
    let mut cerebro = match Cerebro::novo(&p.cerebro, p.papel.clone()) {
        Ok(c) => c,
        Err(f) => return motivo(f),
    };
    let mut quietos = 0;
    while !s.acaba.load(Relaxed) {
        s.cala.store(false, Relaxed);
        passo(Passo::Fase(Fase::Ouvindo));
        if !traduz {
            toque(&[(880.0, 80)]);
        }
        let texto = match ouve(&p.ouve, espera, &s.acaba) {
            Ouvido::Frase(t) => t,
            Ouvido::Parado => return None,
            Ouvido::Silencio => {
                quietos += 1;
                if quietos >= limite {
                    return None;
                }
                continue;
            }
            o => return problema(&o),
        };
        quietos = 0;
        passo(Passo::Disse { eu: true, texto: texto.clone() });
        if !traduz && despedida(&texto) {
            return None;
        }
        passo(Passo::Fase(Fase::Pensando));
        let r = match cerebro.pergunta(&texto, &s.acaba) {
            Ok(r) => r,
            Err(f) => return motivo(f),
        };
        passo(Passo::Disse { eu: false, texto: r.clone() });
        passo(Passo::Fase(Fase::Falando));
        diz(&r, &p.fala, &p.voz, p.endereco, &s.cala);
    }
    None
}

fn diz(texto: &str, lingua: &str, voz: &str, endereco: Option<u64>, para: &AtomicBool) -> bool {
    let _uma = UMA_VOZ.lock();
    fala(&para_falar(texto), lingua, voz).is_some_and(|t| toca(&t, endereco, para))
}

#[cfg_attr(test, allow(dead_code))]
pub fn avisa(texto: String, falado: bool, lingua: &'static str, voz: String, endereco: Option<u64>) {
    std::thread::spawn(move || {
        b4_windows::inicia_com();
        let livre = AtomicBool::new(false);
        toca(&Trecho::notas(&[(660.0, 100), (880.0, 150)]), endereco, &livre);
        if falado {
            diz(&texto, lingua, &voz, endereco, &livre);
        }
    });
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn encerra_so_com_despedida_curta() {
        for t in ["Tchau!", "pode encerrar", "ok, tchau", "Bye.", "adiós"] {
            assert!(despedida(t), "{t}");
        }
        for t in ["como digo tchau em japonês hoje", "encerrar o modo foco às dez", "oi", ""] {
            assert!(!despedida(t), "{t}");
        }
    }

    #[test]
    fn a_fala_sai_sem_formatacao() {
        assert_eq!(para_falar("**Pronto!** Veja https://a.b/c\n- `ANC` ligado 🎧"), "Pronto! Veja - ANC ligado");
        assert!(para_falar(&"a ".repeat(2000)).len() <= 900);
    }

    #[test]
    fn sem_o_programa_a_ligacao_explica_e_acaba() {
        let p = Pedido { cerebro: "nenhum".into(), papel: Papel::Conversa, ouve: "pt".into(), fala: "pt".into(), voz: String::new(), endereco: None };
        let s = Sinais::default();
        s.acaba.store(true, Relaxed);
        assert!(roda(&p, &s, &|_| ()).is_some());
    }
}
