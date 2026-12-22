use super::Motor;
use crate::config::Quando;
use b4_windows::sistema;
use serde_json::Value;
use std::time::{Duration, Instant};

const FIRMEZA: Duration = Duration::from_secs(2);

struct Mudanca {
    chave: String,
    antes: Value,
    posto: Value,
}

#[derive(Default)]
pub struct Perfis {
    pub ativo: Option<String>,
    pub fixo: bool,
    candidato: Option<(Option<String>, Instant)>,
    mudancas: Vec<Mudanca>,
    abertos: Vec<String>,
    abertos_em: Option<Instant>,
}

impl Perfis {
    pub fn desligou(&mut self) {
        *self = Self::default();
    }
    pub fn usuario_mudou(&mut self, chave: &str) {
        self.mudancas.retain(|m| m.chave != chave);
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
        let frente = sistema::em_primeiro_plano();
        if frente.as_deref() == Some("meus-buds.exe") {
            return;
        }
        let alvo = self
            .config
            .perfis
            .iter()
            .find(|p| p.vale_para(frente.as_deref(), &self.perfis.abertos))
            .map(|p| p.nome.clone());
        if alvo == self.perfis.ativo {
            self.perfis.candidato = None;
            return;
        }
        match &self.perfis.candidato {
            Some((c, t)) if *c == alvo => {
                if agora - *t >= FIRMEZA {
                    self.troca_perfil(alvo);
                }
            }
            _ => self.perfis.candidato = Some((alvo, agora)),
        }
    }

    pub(super) fn troca_perfil(&mut self, novo: Option<String>) {
        self.perfis.candidato = None;
        for m in std::mem::take(&mut self.perfis.mudancas) {
            if self.config.perfis_voltam && self.valor(&m.chave) == m.posto {
                self.ajusta(&m.chave, &m.antes);
            }
        }
        let ajustes = self.config.perfis.iter().find(|p| Some(&p.nome) == novo.as_ref()).map(|p| p.ajustes.clone());
        for (chave, posto) in ajustes.unwrap_or_default() {
            let antes = self.valor(&chave);
            if antes != posto {
                self.ajusta(&chave, &posto);
                self.perfis.mudancas.push(Mudanca { chave, antes, posto });
            }
        }
        crate::diario::escreve(&format!("perfil: {}", novo.as_deref().unwrap_or("nenhum")));
        self.perfis.ativo = novo;
        self.mudou = true;
    }
}
