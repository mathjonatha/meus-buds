use super::olhar::Achado;
use super::{Evento, Motor};
use crate::diario;
use b4_protocolo::{Canal, Comando, Leitor};
use b4_windows::bluetooth::{self as bt, Chegada, Ligacao, CANAL_OCUPADO};
use serde::Serialize;
use std::time::{Duration, Instant};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Default)]
#[serde(rename_all = "snake_case")]
pub enum Situacao {
    #[default]
    Procurando,
    SemBluetooth,
    NaoPareado,
    Desconectado,
    Conectando,
    Ocupado,
    Conectado,
}

struct Linha {
    canal: Canal,
    leitor: Leitor,
    ligacao: Option<Ligacao>,
    abrindo: bool,
    tentar_em: Option<Instant>,
    falhas: usize,
    ocupada: bool,
    geracao: u32,
}

impl Linha {
    fn nova(canal: Canal) -> Self {
        Self { canal, leitor: Leitor::novo(canal), ligacao: None, abrindo: false, tentar_em: None, falhas: 0, ocupada: false, geracao: 0 }
    }
    fn fecha(&mut self) {
        self.ligacao = None;
        self.abrindo = false;
        self.tentar_em = None;
        self.falhas = 0;
        self.ocupada = false;
        self.geracao += 1;
        self.leitor = Leitor::novo(self.canal);
    }
}

pub struct Conexao {
    pub situacao: Situacao,
    pub nome: String,
    pub endereco: Option<u64>,
    pub ligado: bool,
    pub ligado_desde: Option<Instant>,
    pub avisou: bool,
    ajustes: Linha,
    troca: Linha,
    marcado_em: Option<Instant>,
    procurar_em: Option<Instant>,
}

impl Default for Conexao {
    fn default() -> Self {
        Self {
            situacao: Situacao::default(),
            nome: "Buds4 Pro".into(),
            endereco: None,
            ligado: false,
            ligado_desde: None,
            avisou: false,
            ajustes: Linha::nova(Canal::Ajustes),
            troca: Linha::nova(Canal::Troca),
            marcado_em: None,
            procurar_em: None,
        }
    }
}

impl Conexao {
    fn linha(&mut self, c: Canal) -> &mut Linha {
        match c {
            Canal::Ajustes => &mut self.ajustes,
            Canal::Troca => &mut self.troca,
        }
    }
    pub fn aberta(&self, c: Canal) -> bool {
        match c {
            Canal::Ajustes => self.ajustes.ligacao.is_some(),
            Canal::Troca => self.troca.ligacao.is_some(),
        }
    }
    pub fn troca_ocupada(&self) -> bool {
        self.troca.ocupada
    }
    pub fn marcado_ha(&self, agora: Instant, tempo: Duration) -> bool {
        self.marcado_em.is_some_and(|t| agora - t >= tempo)
    }
    pub fn escreve(&self, c: Canal, b: &[u8]) -> bool {
        let l = match c {
            Canal::Ajustes => &self.ajustes,
            Canal::Troca => &self.troca,
        };
        l.ligacao.as_ref().is_some_and(|l| l.envia(b))
    }
}

const ESPERAS: [u64; 6] = [1, 2, 4, 8, 15, 30];

impl Motor {
    pub(super) fn tique_conexao(&mut self, agora: Instant) {
        let Some(end) = self.conexao.endereco.filter(|_| self.conexao.ligado) else { return };
        self.abre_canais(end, agora);
        if self.conexao.ligado_desde.is_some_and(|t| agora - t > Duration::from_secs(8)) {
            self.guarda_original();
        }
    }

    pub(super) fn hora_de_procurar(&mut self, agora: Instant) -> bool {
        let falta = self.conexao.endereco.is_none() || !self.conexao.ligado;
        if !falta || self.conexao.procurar_em.is_some_and(|t| agora < t) {
            return false;
        }
        self.conexao.procurar_em = Some(agora + Duration::from_secs(5));
        true
    }

    pub(super) fn viu_ligado(&mut self, end: u64, ligado: bool, agora: Instant) {
        if self.conexao.endereco != Some(end) || ligado == self.conexao.ligado {
            return;
        }
        self.conexao.ligado = ligado;
        if ligado {
            self.ligou(agora);
        } else {
            self.desligou();
        }
    }

    fn abre_canais(&mut self, end: u64, agora: Instant) {
        self.abre_se_preciso(Canal::Troca, end, agora);
        self.abre_se_preciso(Canal::Ajustes, end, agora);
    }

    pub(super) fn achou_fone(&mut self, a: Achado) {
        let nova = match a.fone {
            Some(f) => {
                self.conexao.nome = f.nome;
                if self.conexao.endereco != Some(f.endereco) {
                    self.conexao.endereco = Some(f.endereco);
                    self.config.endereco = Some(f.endereco);
                    self.config.salva();
                }
                if a.radio == Some(false) { Situacao::SemBluetooth } else { Situacao::Desconectado }
            }
            None if a.radio == Some(true) => Situacao::NaoPareado,
            None => Situacao::SemBluetooth,
        };
        if !self.conexao.ligado {
            self.situacao(nova);
        }
    }

    pub(super) fn situacao(&mut self, s: Situacao) {
        if self.conexao.situacao != s {
            diario::escreve(&format!("situação: {s:?}"));
            self.conexao.situacao = s;
            self.mudou = true;
        }
    }

    fn ligou(&mut self, agora: Instant) {
        self.conexao.ligado_desde = Some(agora);
        self.conexao.ajustes.tentar_em = Some(agora + Duration::from_millis(800));
        self.situacao(Situacao::Conectando);
        self.proximidade_ligou(agora);
        if let Some(end) = self.conexao.endereco {
            self.abre_se_preciso(Canal::Troca, end, agora);
        }
    }

    fn desligou(&mut self) {
        self.perdeu_o_fone();
        self.ouve_microfone(false);
        self.conexao.ajustes.fecha();
        self.conexao.troca.fecha();
        self.conexao.marcado_em = None;
        self.conexao.ligado_desde = None;
        self.conexao.avisou = false;
        self.conexao.procurar_em = None;
        self.estado.desconecta();
        self.envio.limpa();
        self.troca.desligou();
        self.cabeca.desligou();
        self.perfis.desligou();
        self.pilha_sem_fone();
        self.daqui.desligou();
        self.regras.desligou();
        self.carga = Default::default();
        self.situacao(Situacao::Desconectado);
        self.mudou = true;
    }

    fn pergunta_porta(&mut self) {
        let (Some(end), None) = (self.conexao.endereco, self.config.porta_troca) else { return };
        let tx = self.tx.clone();
        std::thread::spawn(move || {
            if let Some(p) = bt::porta(end, Canal::Troca) {
                let _ = tx.send(Evento::PortaDaTroca(p));
            }
        });
    }

    pub(super) fn aprendeu_porta(&mut self, p: u32) {
        diario::escreve(&format!("o canal de troca está na porta {p}"));
        self.config.porta_troca = Some(p);
        self.config.salva();
    }

    pub(super) fn marca_antes(&mut self, end: u64, agora: Instant) {
        self.conexao.linha(Canal::Troca).tentar_em = None;
        self.abre_se_preciso(Canal::Troca, end, agora);
    }

    fn abre_se_preciso(&mut self, canal: Canal, end: u64, agora: Instant) {
        let l = self.conexao.linha(canal);
        if l.ligacao.is_some() || l.abrindo || l.tentar_em.is_some_and(|t| agora < t) {
            return;
        }
        l.abrindo = true;
        l.geracao += 1;
        let (g, tx) = (l.geracao, self.tx.clone());
        let porta = self.config.porta_troca.filter(|_| canal == Canal::Troca);
        std::thread::spawn(move || {
            let tx2 = tx.clone();
            let r = Ligacao::abre(end, canal, porta, move |c| drop(tx2.send(Evento::Chegou(canal, g, c))));
            let _ = tx.send(Evento::Abriu(canal, g, r));
        });
    }

    pub(super) fn abriu(&mut self, canal: Canal, g: u32, r: Result<Ligacao, i32>) {
        let l = self.conexao.linha(canal);
        if g != l.geracao {
            return;
        }
        l.abrindo = false;
        match r {
            Ok(x) => {
                l.ligacao = Some(x);
                l.falhas = 0;
                l.ocupada = false;
                diario::escreve(&format!("canal {canal:?} aberto"));
                match canal {
                    Canal::Ajustes => {
                        self.situacao(Situacao::Conectado);
                        self.pergunta_porta();
                    }
                    Canal::Troca => {
                        self.conexao.marcado_em = Some(Instant::now());
                        self.envia(Comando::TrocaAutomatica);
                    }
                }
            }
            Err(e) => {
                let espera = if canal == Canal::Troca && e == CANAL_OCUPADO { 3 } else { ESPERAS[l.falhas.min(ESPERAS.len() - 1)] };
                l.tentar_em = Some(Instant::now() + Duration::from_secs(espera));
                l.falhas += 1;
                if canal == Canal::Troca && e != CANAL_OCUPADO {
                    self.config.porta_troca = None;
                }
                l.ocupada = e == CANAL_OCUPADO;
                self.mudou = true;
                if l.falhas == 1 || e != CANAL_OCUPADO {
                    diario::escreve(&format!("canal {canal:?} não abriu: {e}"));
                }
                if canal == Canal::Ajustes {
                    self.situacao(if e == CANAL_OCUPADO { Situacao::Ocupado } else { Situacao::Conectando });
                }
            }
        }
    }

    pub(super) fn chegou(&mut self, canal: Canal, g: u32, c: Chegada) {
        let l = self.conexao.linha(canal);
        if g != l.geracao {
            return;
        }
        match c {
            Chegada::Dados(d) => {
                let quadros = l.leitor.alimenta(&d);
                if canal == Canal::Ajustes {
                    for q in quadros {
                        self.recebe(&q);
                    }
                }
            }
            Chegada::Caiu => {
                diario::escreve(&format!("canal {canal:?} caiu"));
                if canal == Canal::Troca {
                    self.conexao.marcado_em = None;
                }
                let l = self.conexao.linha(canal);
                l.fecha();
                l.tentar_em = Some(Instant::now() + Duration::from_secs(1));
                if canal == Canal::Ajustes {
                    self.estado.sincronizado = false;
                    self.envio.limpa();
                    self.canal_caiu();
                    self.situacao(Situacao::Conectando);
                }
            }
        }
    }

    pub(super) fn tenta_agora(&mut self) {
        for c in [Canal::Ajustes, Canal::Troca] {
            self.conexao.linha(c).tentar_em = None;
        }
        self.conexao.procurar_em = None;
    }
}
