use super::{Evento, Motor, LENTO};
use crate::config::Quando;
use b4_windows::audio::{self, EstadoDoMicrofone, SaidaDoFone};
use b4_windows::bluetooth::{self as bt, Fone};
use b4_windows::midia::{Midia, Tocando};
use b4_windows::sistema::{self, Frente};
use std::sync::mpsc::{channel, Receiver, Sender};
use std::time::{Duration, Instant};

const ABERTOS: Duration = Duration::from_secs(4);
const NO_MICROFONE: Duration = Duration::from_secs(2);
const SAIDA: Duration = Duration::from_secs(3);

#[derive(Default)]
pub struct Quer {
    endereco: Option<u64>,
    procura: bool,
    lembrado: Option<u64>,
    perfis: bool,
    abertos: bool,
    no_microfone: bool,
    janela: bool,
    saida: bool,
}

pub struct Achado {
    pub fone: Option<Fone>,
    pub radio: Option<bool>,
}

pub struct Visto {
    pub desde: Instant,
    pub achado: Option<Achado>,
    pub ligado: Option<(u64, bool)>,
    pub frente: Option<String>,
    pub abertos: Option<Vec<String>>,
    pub no_microfone: Option<Vec<String>>,
    pub tocando: Option<Tocando>,
    pub janela: Option<Frente>,
    pub jogo: bool,
    pub microfone: Option<EstadoDoMicrofone>,
    pub saida: Option<SaidaDoFone>,
}

#[derive(Default)]
pub struct Olhar {
    pede: Option<Sender<Quer>>,
    esperando: bool,
    abertos_em: Option<Instant>,
    no_microfone_em: Option<Instant>,
    saida_em: Option<Instant>,
}

fn mede<T>(nome: &str, f: impl FnOnce() -> T) -> T {
    let t = Instant::now();
    let r = f();
    if t.elapsed() >= LENTO {
        crate::diario::escreve(&format!("leitura lenta, {nome}: {} ms", t.elapsed().as_millis()));
    }
    r
}

fn olha(q: &Quer, midia: Option<&Midia>) -> Visto {
    let desde = Instant::now();
    let achado = q.procura.then(|| mede("fones pareados", || Achado { fone: bt::procura_fone(q.lembrado), radio: bt::bluetooth_ligado() }));
    let endereco = achado.as_ref().and_then(|a| a.fone.as_ref()).map(|f| f.endereco).or(q.endereco);
    let janela = q.janela.then(sistema::janela_da_frente).flatten();
    Visto {
        desde,
        ligado: endereco.map(|e| (e, mede("ligado", || bt::conectado(e)))),
        achado,
        frente: q.perfis.then(sistema::em_primeiro_plano).flatten(),
        abertos: q.abertos.then(|| mede("programas", || sistema::programas_abertos().into_iter().map(|p| p.exe).collect())),
        no_microfone: q.no_microfone.then(|| mede("uso do microfone", audio::usando_o_microfone)),
        tocando: midia.and_then(|m| mede("midia", || m.atual())),
        jogo: janela.is_some() && sistema::jogo_em_tela_cheia(),
        janela,
        microfone: mede("microfone", audio::microfone),
        saida: endereco.filter(|_| q.saida).and_then(|e| mede("saida", || SaidaDoFone::acha(e))),
    }
}

fn trabalha(rx: &Receiver<Quer>, tx: &Sender<Evento>) {
    b4_windows::inicia_com();
    let midia = Midia::abre();
    while let Ok(q) = rx.recv() {
        if tx.send(Evento::Viu(Box::new(olha(&q, midia.as_ref())))).is_err() {
            return;
        }
    }
}

impl Olhar {
    pub fn comeca(&mut self, tx: Sender<Evento>) {
        let (pede, rx) = channel();
        self.pede = std::thread::Builder::new().name("olhar".into()).spawn(move || trabalha(&rx, &tx)).ok().map(|_| pede);
    }
}

fn venceu(em: &mut Option<Instant>, agora: Instant, cada: Duration) -> bool {
    let sim = em.is_none_or(|t| agora - t >= cada);
    if sim {
        *em = Some(agora);
    }
    sim
}

impl Motor {
    pub(super) fn pede_olhar(&mut self, agora: Instant) {
        if self.olhar.esperando || self.olhar.pede.is_none() {
            return;
        }
        let perfis = self.perfis_valem();
        let quando = |q: Quando| perfis && self.config.perfis.iter().any(|p| p.ativo && p.quando == q);
        let (ve_abertos, ve_microfone) = (quando(Quando::Aberto), quando(Quando::Microfone));
        let (procura, falta_saida) = (self.hora_de_procurar(agora), self.falta_a_saida());
        let o = &mut self.olhar;
        let q = Quer {
            endereco: self.conexao.endereco,
            procura,
            lembrado: self.config.endereco,
            perfis,
            abertos: ve_abertos && venceu(&mut o.abertos_em, agora, ABERTOS),
            no_microfone: ve_microfone && venceu(&mut o.no_microfone_em, agora, NO_MICROFONE),
            janela: self.config.auto_conteudo && self.config.auto_janela,
            saida: falta_saida && venceu(&mut o.saida_em, agora, SAIDA),
        };
        o.esperando = o.pede.as_ref().is_some_and(|p| p.send(q).is_ok());
    }

    pub(super) fn viu(&mut self, v: Visto) {
        let agora = Instant::now();
        self.olhar.esperando = false;
        if let Some(a) = v.achado {
            self.achou_fone(a);
        }
        if let Some((endereco, ligado)) = v.ligado {
            self.viu_ligado(endereco, ligado, agora);
            self.chegou_saida(endereco, v.saida);
        }
        self.confere_perfis(v.frente.as_deref(), v.abertos, v.no_microfone, agora);
        self.viu_som(v.tocando, v.janela.as_ref(), v.jogo);
        self.viu_microfone(v.microfone, v.desde);
    }
}
