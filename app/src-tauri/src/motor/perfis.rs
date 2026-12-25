use super::pilha::{Camada, Mudanca};
use super::Motor;
use crate::config::Quando;
use b4_windows::{audio, sistema};
use std::time::{Duration, Instant};

const FIRMEZA: Duration = Duration::from_secs(2);
const SOLTOU_O_MICROFONE: Duration = Duration::from_secs(12);

#[derive(Default)]
pub struct Perfis {
    pub ativo: Option<String>,
    pub fixo: bool,
    candidato: Option<(Option<String>, Instant)>,
    abertos: Vec<String>,
    abertos_em: Option<Instant>,
    no_microfone: Vec<String>,
    microfone_em: Option<Instant>,
}

impl Perfis {
    pub fn desligou(&mut self) {
        *self = Self::default();
    }
}

impl Motor {
    pub(super) fn tique_perfis(&mut self, agora: Instant) {
        if self.perfis.fixo || !self.estado.sincronizado || self.config.perfis.iter().all(|p| !p.ativo) && self.perfis.ativo.is_none() {
            return;
        }
        let ve_abertos = self.config.perfis.iter().any(|p| p.ativo && p.quando == Quando::Aberto);
        if ve_abertos && self.perfis.abertos_em.is_none_or(|t| agora - t > Duration::from_secs(4)) {
            self.perfis.abertos_em = Some(agora);
            self.perfis.abertos = sistema::programas_abertos().into_iter().map(|p| p.exe).collect();
        }
        let ve_microfone = self.config.perfis.iter().any(|p| p.ativo && p.quando == Quando::Microfone);
        if ve_microfone && self.perfis.microfone_em.is_none_or(|t| agora - t >= Duration::from_secs(2)) {
            self.perfis.microfone_em = Some(agora);
            self.perfis.no_microfone = audio::usando_o_microfone();
        }
        let frente = sistema::em_primeiro_plano();
        let pelo_microfone = |nome: Option<&String>| self.config.perfis.iter().any(|p| Some(&p.nome) == nome && p.quando == Quando::Microfone);
        let saindo_do_microfone = pelo_microfone(self.perfis.ativo.as_ref());
        let vale = |so_microfone: bool| {
            let mut l = self.config.perfis.iter().filter(|p| (p.quando == Quando::Microfone) == so_microfone);
            l.find(|p| p.vale_para(frente.as_deref(), &self.perfis.abertos, &self.perfis.no_microfone)).map(|p| p.nome.clone())
        };
        let chamada = vale(true);
        if chamada.is_none() && !saindo_do_microfone && frente.as_deref() == Some("meus-buds.exe") {
            return;
        }
        let alvo = chamada.or_else(|| vale(false));
        let firmeza = if saindo_do_microfone { SOLTOU_O_MICROFONE } else { FIRMEZA };
        if alvo == self.perfis.ativo {
            self.perfis.candidato = None;
            return;
        }
        match &self.perfis.candidato {
            Some((c, t)) if *c == alvo => {
                if agora - *t >= firmeza {
                    self.troca_perfil(alvo);
                }
            }
            _ => self.perfis.candidato = Some((alvo, agora)),
        }
    }

    pub(super) fn troca_perfil(&mut self, novo: Option<String>) {
        self.perfis.candidato = None;
        if !self.config.perfis_voltam {
            self.memoria.pilha.adota(Camada::Perfil);
        }
        let ajustes = self.config.perfis.iter().find(|p| Some(&p.nome) == novo.as_ref()).map(|p| p.ajustes.clone());
        let mut mudancas = vec![Mudanca::nova(Camada::Perfil, ajustes.unwrap_or_default(), None)];
        if novo.is_some() {
            self.sintonia.saiu();
            mudancas.push(Mudanca::sai(Camada::Automatico));
        }
        self.empilha(mudancas);
        crate::diario::escreve(&format!("perfil: {}", novo.as_deref().unwrap_or("nenhum")));
        self.perfis.ativo = novo;
        self.mudou = true;
    }
}
