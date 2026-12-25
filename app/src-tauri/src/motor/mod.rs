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
mod foco;
mod gravador;
mod historico;
mod ia;
mod letreiro;
mod memoria;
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
pub use ia::AvisoDeFora;
pub use saude::resultado as saude;
pub use uso::le as uso;
pub use visao::Visao;

use crate::config::{Config, Lido};
use crate::ia::{conteudo::Achado as Reconhecido, conversa::Passo, Ordem, Sugestao};
use b4_protocolo::{Ajustes, Canal, Estado};
use b4_windows::bluetooth::{Anuncio, Chegada, Ligacao};
use b4_windows::midia::Midia;
use serde_json::Value;
use std::cell::RefCell;
use std::sync::mpsc::{Receiver, RecvTimeoutError, Sender};
use std::time::{Duration, Instant};

const LENTO: Duration = Duration::from_millis(700);

#[derive(Debug)]
pub enum Pedido {
    Ajustar(String, Value),
    Agir(String),
    Configurar(Value),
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
    Conversa(u32, Passo),
    DeFora(AvisoDeFora),
    Sugestoes(Option<Vec<Sugestao>>),
    Gravador(gravador::Aviso),
    Ambiente(ambiente::Aviso),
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
    foco: foco::Foco,
    ambiente: ambiente::Estado,
    gravador: gravador::Estado,
    uso: uso::Uso,
    ultimo_erro: RefCell<Option<String>>,
    inicio: Instant,
    mudou: bool,
}

impl Motor {
    pub fn novo(saida: Box<dyn Saida>, tx: Sender<Evento>, config: Config) -> Self {
        Self {
            saida,
            tx,
            config,
            estado: Estado::default(),
            original: original::carrega(),
            midia: None,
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
            ia: Default::default(),
            memoria: memoria::Memoria::carrega(),
            vigia: Default::default(),
            sintonia: Default::default(),
            conteudo: Default::default(),
            foco: Default::default(),
            ambiente: Default::default(),
            gravador: Default::default(),
            uso: Default::default(),
            ultimo_erro: Default::default(),
            inicio: Instant::now(),
            mudou: true,
        }
    }

    pub fn roda(mut self, rx: Receiver<Evento>) {
        b4_windows::inicia_com();
        self.midia = Midia::abre();
        let mut segundo = Instant::now() - Duration::from_secs(1);
        loop {
            let espera = if self.envio.tem_fila() { 40 } else { 200 };
            match rx.recv_timeout(Duration::from_millis(espera)) {
                Ok(e) => self.trata(e),
                Err(RecvTimeoutError::Timeout) => {}
                Err(RecvTimeoutError::Disconnected) => return,
            }
            let agora = Instant::now();
            self.tique_envio(agora);
            self.responde_esperas(agora);
            self.tique_troca(agora);
            self.tique_som_do_fone(agora);
            if agora - segundo >= Duration::from_secs(1) {
                segundo = agora;
                self.tique_conexao(agora);
                self.tique_proximidade(agora);
                self.tique_perfis(agora);
                self.tique_cabeca(agora);
                self.tique_som();
                self.tique_chamado(agora);
                self.tique_saude();
                self.tique_historico();
                self.tique_fila(agora);
                self.tique_daqui(agora);
                self.tique_pausa(agora);
                self.tique_atualizacao(agora);
                self.tique_conteudo(agora);
                self.tique_sintonia(agora);
                self.tique_foco(agora);
                self.tique_ambiente(agora);
                self.tique_uso();
                self.tique_ia();
                self.tique_gravador();
                self.tique_economia(agora);
                self.tique_pilha();
                self.tique_memoria();
            }
            let demora = agora.elapsed();
            if demora >= LENTO {
                crate::diario::escreve(&format!("motor lento: {} ms", demora.as_millis()));
            }
            if std::mem::take(&mut self.mudou) {
                self.confere_modo(agora);
                let v = self.visao();
                self.saida.visao(&v);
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
            Evento::Conversa(v, p) => self.conversa_andou(v, p),
            Evento::DeFora(a) => self.de_fora(a),
            Evento::Ambiente(a) => self.do_ambiente(a),
            Evento::Gravador(a) => self.do_gravador(a),
            Evento::Sugestoes(l) => self.chegaram_sugestoes(l),
        }
    }

    fn atende(&mut self, p: Pedido) {
        match p {
            Pedido::Ajustar(k, v) => {
                self.usuario_mudou(&k, &v);
                self.ajusta(&k, &v);
            }
            Pedido::Agir(a) => self.age(&a),
            Pedido::Configurar(v) => self.configura(v),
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

    fn adota(&mut self, nova: Config) -> Config {
        let antes = std::mem::replace(&mut self.config, nova);
        if antes.proximidade && !self.config.proximidade {
            self.config.dono = None;
        }
        if antes != self.config {
            self.config.salva();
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
