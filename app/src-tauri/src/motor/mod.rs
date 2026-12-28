mod acoes;
mod ambiente;
mod atualizacao;
mod cabeca;
mod carga;
mod cartoes;
mod conexao;
mod conteudo;
mod daqui;
mod economia;
mod envio;
mod escuta;
mod estojo;
mod fila;
mod historico;
mod ia;
mod letreiro;
mod memoria;
mod olhar;
mod original;
mod pausa;
mod perfis;
mod pilha;
mod proximidade;
mod recebimento;
mod regras;
mod saude;
mod sintonia;
mod som;
mod troca;
mod uso;
#[cfg(test)]
mod testes;
mod visao;

pub use ambiente::{conhecidos as sons_conhecidos, misturas_certas, misturas_prontas, valida as sons_validos, Mistura};
pub use atualizacao::Achado;
pub use cartoes::Cartao;
pub use economia::{itens_certos as economia_certa, itens_padrao as economia_padrao};
pub use historico::Amostra;
pub use saude::resultado as saude;
pub use uso::le as uso;
pub use visao::Visao;

use crate::config::{Config, Lido};
use crate::ia::{conteudo::Achado as Reconhecido, Ordem};
use b4_protocolo::{Ajustes, Canal, Estado};
use b4_windows::bluetooth::{Anuncio, Chegada, Ligacao};
use b4_windows::midia::Midia;
use serde_json::Value;
use std::cell::RefCell;
use std::sync::mpsc::{Receiver, RecvTimeoutError, Sender};
use std::time::{Duration, Instant};

const LENTO: Duration = Duration::from_millis(700);
const GRAVA_DEPOIS: Duration = Duration::from_secs(2);

type Tique = (&'static str, fn(&mut Motor, Instant));

const SEMPRE: [Tique; 4] = [
    ("envio", Motor::tique_envio),
    ("respostas", Motor::responde_esperas),
    ("troca", Motor::tique_troca),
    ("som do fone", Motor::tique_som_do_fone),
];

const POR_SEGUNDO: [Tique; 20] = [
    ("olhar", Motor::pede_olhar),
    ("conexão", Motor::tique_conexao),
    ("gravar", Motor::tique_gravar),
    ("proximidade", Motor::tique_proximidade),
    ("cabeça", Motor::tique_cabeca),
    ("chamado", Motor::tique_chamado),
    ("saúde", |m, _| m.tique_saude()),
    ("histórico", |m, _| m.tique_historico()),
    ("fila", Motor::tique_fila),
    ("daqui", Motor::tique_daqui),
    ("pausa", Motor::tique_pausa),
    ("atualização", Motor::tique_atualizacao),
    ("conteúdo", Motor::tique_conteudo),
    ("sintonia", Motor::tique_sintonia),
    ("ambiente", Motor::tique_ambiente),
    ("uso", |m, _| m.tique_uso()),
    ("IA", |m, _| m.tique_ia()),
    ("economia", Motor::tique_economia),
    ("pilha", |m, _| m.tique_pilha()),
    ("memória", |m, _| m.tique_memoria()),
];

#[derive(Debug)]
pub enum Pedido {
    Ajustar(String, Value),
    Agir(String),
    Configurar(Value),
    Passando(Value),
    Importar(Lido),
    DesfazerTudo,
    RestaurarFabrica(String),
    DaIa(Ordem, ia::Resposta),
}

pub enum Evento {
    Pedido(Pedido),
    Abriu(Canal, u32, Result<Ligacao, i32>),
    Chegou(Canal, u32, Chegada),
    Anuncio(Anuncio),
    AudioPedido(bool),
    PortaDaTroca(u32),
    EscutaAcabou(u32, b4_windows::audio::Fim),
    Atualizacao(Achado),
    Conteudo(String, Reconhecido),
    Ambiente(ambiente::Aviso),
    Viu(Box<olhar::Visto>),
}

impl Evento {
    fn nome(&self) -> &'static str {
        match self {
            Self::Pedido(Pedido::Ajustar(..)) => "ajustar",
            Self::Pedido(Pedido::Agir(_)) => "agir",
            Self::Pedido(Pedido::Configurar(_) | Pedido::Passando(_) | Pedido::Importar(_)) => "configurar",
            Self::Pedido(Pedido::DesfazerTudo | Pedido::RestaurarFabrica(_)) => "desfazer",
            Self::Pedido(Pedido::DaIa(..)) => "IA",
            Self::Abriu(..) => "canal",
            Self::Chegou(..) => "fone",
            Self::Anuncio(_) => "anúncio",
            Self::AudioPedido(_) => "áudio",
            Self::PortaDaTroca(_) => "porta",
            Self::EscutaAcabou(..) => "escuta",
            Self::Atualizacao(_) => "atualização",
            Self::Conteudo(..) => "conteúdo",
            Self::Ambiente(_) => "ambiente",
            Self::Viu(_) => "leitura",
        }
    }
}

pub trait Saida: Send {
    fn visao(&self, v: &Visao);
    fn sinal(&self, nome: &str, dado: Value);
    fn cartao(&self, c: &Cartao, config: &Config);
    fn janela(&self, qual: &str);
    fn modo_mudou(&self, antes: u8, agora: &Ajustes, config: &Config);
    fn microfone_mudou(&self, mudo: bool, config: &Config);
    fn procura_atualizacao(&self);
    fn instala_atualizacao(&self);
    fn janela_aberta(&self) -> bool;
    fn configurou(&self, antes: &Config, agora: &Config);
}

pub struct Motor {
    saida: Box<dyn Saida>,
    tx: Sender<Evento>,
    config: Config,
    estado: Estado,
    original: Option<Ajustes>,
    midia: Option<Midia>,
    olhar: olhar::Olhar,
    por_gravar: Option<Instant>,
    conexao: conexao::Conexao,
    envio: envio::Envio,
    proximidade: proximidade::Proximidade,
    troca: troca::Troca,
    perfis: perfis::Perfis,
    regras: regras::Regras,
    estojo: estojo::Estojo,
    carga: carga::Carga,
    fila: fila::Fila,
    cabeca: cabeca::Cabeca,
    som: som::Som,
    ouvir: escuta::Ouvir,
    historico: historico::Historico,
    saude: saude::Saude,
    letreiro: letreiro::Letreiro,
    pausa: pausa::Pausa,
    daqui: b4_protocolo::Daqui,
    atualizacao: atualizacao::Controle,
    ia: ia::Ia,
    memoria: memoria::Memoria,
    vigia: economia::Vigia,
    sintonia: sintonia::Sintonia,
    conteudo: conteudo::Conteudo,
    ambiente: ambiente::Estado,
    uso: uso::Uso,
    ultimo_erro: RefCell<Option<String>>,
    inicio: Instant,
    mudou: bool,
}

impl Motor {
    pub fn novo(saida: Box<dyn Saida>, tx: Sender<Evento>, mut config: Config) -> Self {
        let haste = std::mem::take(&mut config.ia_haste);
        Self {
            saida,
            tx,
            config,
            estado: Estado::default(),
            original: original::carrega(),
            midia: None,
            olhar: Default::default(),
            por_gravar: None,
            conexao: Default::default(),
            envio: Default::default(),
            proximidade: Default::default(),
            troca: Default::default(),
            perfis: Default::default(),
            regras: Default::default(),
            estojo: Default::default(),
            carga: Default::default(),
            fila: Default::default(),
            cabeca: Default::default(),
            som: Default::default(),
            ouvir: Default::default(),
            historico: historico::Historico::carrega(),
            saude: saude::Saude::carrega(),
            letreiro: Default::default(),
            pausa: Default::default(),
            daqui: Default::default(),
            atualizacao: atualizacao::Controle::novo(),
            ia: ia::Ia::nova(&haste),
            memoria: memoria::Memoria::carrega(),
            vigia: Default::default(),
            sintonia: Default::default(),
            conteudo: Default::default(),
            ambiente: Default::default(),
            uso: Default::default(),
            ultimo_erro: Default::default(),
            inicio: Instant::now(),
            mudou: true,
        }
    }

    pub fn roda(mut self, rx: Receiver<Evento>) {
        b4_windows::inicia_com();
        self.midia = Midia::abre();
        self.olhar.comeca(self.tx.clone());
        let mut segundo = Instant::now() - Duration::from_secs(1);
        loop {
            let espera = if self.envio.tem_fila() { 40 } else { 200 };
            let chegou = rx.recv_timeout(Duration::from_millis(espera));
            let agora = Instant::now();
            let mut evento = "nada";
            match chegou {
                Ok(e) => {
                    evento = e.nome();
                    self.trata(e);
                }
                Err(RecvTimeoutError::Timeout) => {}
                Err(RecvTimeoutError::Disconnected) => return,
            }
            let pedido = agora.elapsed();
            let agora = Instant::now();
            let mut pior = ("", Duration::ZERO);
            self.passa_por(&SEMPRE, agora, &mut pior);
            if agora - segundo >= Duration::from_secs(1) {
                segundo = agora;
                self.passa_por(&POR_SEGUNDO, agora, &mut pior);
            }
            let tiques = agora.elapsed();
            let mut letreiro = Duration::ZERO;
            if std::mem::take(&mut self.mudou) {
                self.confere_modo(agora);
                letreiro = agora.elapsed() - tiques;
                let v = self.visao();
                self.saida.visao(&v);
            }
            let tudo = pedido + agora.elapsed();
            if tudo >= LENTO {
                let ms = |d: Duration| d.as_millis();
                crate::diario::escreve(&format!(
                    "motor lento: {} ms (pedido {} de {evento}, tiques {} e o pior {} {}, letreiro {}, tela {})",
                    ms(tudo),
                    ms(pedido),
                    ms(tiques),
                    pior.0,
                    ms(pior.1),
                    ms(letreiro),
                    ms(tudo - pedido - tiques - letreiro)
                ));
            }
        }
    }

    fn passa_por(&mut self, tiques: &[Tique], agora: Instant, pior: &mut (&'static str, Duration)) {
        for (nome, faz) in tiques {
            let t = Instant::now();
            faz(self, agora);
            let levou = t.elapsed();
            if levou > pior.1 {
                *pior = (nome, levou);
            }
        }
    }

    fn trata(&mut self, e: Evento) {
        match e {
            Evento::Pedido(p) => self.atende(p),
            Evento::Abriu(c, g, r) => self.abriu(c, g, r),
            Evento::Chegou(c, g, d) => self.chegou(c, g, d),
            Evento::Anuncio(a) => self.ouviu(a),
            Evento::AudioPedido(ok) => self.audio_respondeu(ok),
            Evento::PortaDaTroca(p) => self.aprendeu_porta(p),
            Evento::EscutaAcabou(v, f) => self.escuta_acabou(v, f),
            Evento::Atualizacao(a) => self.achou_atualizacao(a),
            Evento::Conteudo(k, a) => self.reconheceu(k, a),
            Evento::Ambiente(a) => self.do_ambiente(a),
            Evento::Viu(v) => self.viu(*v),
        }
    }

    fn atende(&mut self, p: Pedido) {
        match p {
            Pedido::Ajustar(k, v) => {
                self.usuario_mudou(&k, &v);
                self.ajusta(&k, &v);
            }
            Pedido::Agir(a) => self.age(&a),
            Pedido::Configurar(v) => {
                let falta = self.por_gravar.take().map(|_| self.config.clone());
                self.configura(v);
                if falta.as_ref() == Some(&self.config) {
                    self.config.salva();
                }
            }
            Pedido::Passando(v) => {
                self.por_gravar.get_or_insert_with(Instant::now);
                self.configura(v);
            }
            Pedido::Importar(l) => drop(self.adota(l.aplica(&self.config))),
            Pedido::DesfazerTudo => self.desfaz_tudo(),
            Pedido::RestaurarFabrica(t) => self.restaura_fabrica(&t),
            Pedido::DaIa(o, tx) => self.atende_ia(o, tx),
        }
    }

    fn configura(&mut self, v: Value) {
        match self.config.junta(v) {
            Ok(nova) => {
                let antes = self.adota(nova);
                self.daqui_configurou(&antes);
                self.ia_configurou(&antes);
            }
            Err(e) => self.erro("config", &e),
        }
    }

    fn grava_agora(&mut self) {
        if self.por_gravar.take().is_some() {
            self.config.salva();
        }
    }

    fn tique_gravar(&mut self, agora: Instant) {
        if self.por_gravar.is_some_and(|t| agora - t >= GRAVA_DEPOIS) {
            self.grava_agora();
        }
    }

    fn adota(&mut self, nova: Config) -> Config {
        let antes = std::mem::replace(&mut self.config, nova);
        if antes.proximidade && !self.config.proximidade {
            self.config.dono = None;
        }
        if antes != self.config {
            if self.por_gravar.is_none() {
                self.config.salva();
            }
            self.saida.configurou(&antes, &self.config);
            self.ambiente_configurou(&antes);
            self.sintonia_configurou(&antes);
            self.economia_configurou(&antes);
            self.escuta_configurou(antes.escuta_microfone != self.config.escuta_microfone);
        }
        self.mudou = true;
        antes
    }

    fn erro(&self, chave: &str, texto: &str) {
        crate::diario::escreve(&format!("erro em {chave}: {texto}"));
        self.ultimo_erro.replace(Some(texto.into()));
        self.saida.sinal("falhou", serde_json::json!({ "chave": chave, "texto": texto }));
    }
}
