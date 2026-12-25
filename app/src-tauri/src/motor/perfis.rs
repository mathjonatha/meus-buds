use super::pilha::{Camada, Mudanca};
use super::Motor;
use crate::config::Quando;
use std::time::{Duration, Instant};

const FIRMEZA: Duration = Duration::from_secs(2);
const SOLTOU_O_MICROFONE: Duration = Duration::from_secs(12);

#[derive(Default)]
pub struct Perfis {
    pub ativo: Option<String>,
    pub fixo: bool,
    candidato: Option<(Option<String>, Instant)>,
    abertos: Vec<String>,
    no_microfone: Vec<String>,
}

impl Perfis {
    pub fn desligou(&mut self) {
        *self = Self::default();
    }
}

impl Motor {
    pub(super) fn perfis_valem(&self) -> bool {
        !self.perfis.fixo && self.estado.sincronizado && (self.perfis.ativo.is_some() || self.config.perfis.iter().any(|p| p.ativo))
    }

    pub(super) fn confere_perfis(&mut self, frente: Option<&str>, abertos: Option<Vec<String>>, no_microfone: Option<Vec<String>>, agora: Instant) {
        if let Some(l) = abertos {
            self.perfis.abertos = l;
        }
        if let Some(l) = no_microfone {
            self.perfis.no_microfone = l;
        }
        if !self.perfis_valem() {
            return;
        }
        let pelo_microfone = |nome: Option<&String>| self.config.perfis.iter().any(|p| Some(&p.nome) == nome && p.quando == Quando::Microfone);
        let saindo_do_microfone = pelo_microfone(self.perfis.ativo.as_ref());
        let vale = |so_microfone: bool| {
            let mut l = self.config.perfis.iter().filter(|p| (p.quando == Quando::Microfone) == so_microfone);
            l.find(|p| p.vale_para(frente, &self.perfis.abertos, &self.perfis.no_microfone)).map(|p| p.nome.clone())
        };
        let chamada = vale(true);
        if chamada.is_none() && !saindo_do_microfone && frente == Some("meus-buds.exe") {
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
