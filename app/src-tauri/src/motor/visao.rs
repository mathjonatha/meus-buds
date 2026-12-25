use super::{atualizacao::Atualizacao, conexao::Situacao, pausa::Marcada, proximidade::Perto, Motor};
use crate::config::Config;
use b4_protocolo::Estado;
use b4_windows::midia::Tocando;
use serde::Serialize;

#[derive(Debug, Clone, Serialize)]
pub struct Visao {
    pub situacao: Situacao,
    pub nome: String,
    pub fone: Estado,
    pub perto: Option<Perto>,
    pub chamando: bool,
    pub perfil: Option<String>,
    pub perfil_fixo: bool,
    pub tocando: Option<Tocando>,
    pub microfone_mudo: Option<bool>,
    pub buscando: bool,
    pub ouvindo: bool,
    pub pausa: Option<Marcada>,
    pub troca_ocupada: bool,
    pub tem_original: bool,
    pub versao: &'static str,
    pub atualizacao: Atualizacao,
    pub config: Config,
    pub ia: super::ia::Situacao,
    pub ambiente: super::ambiente::Situacao,
    pub economia: super::economia::Situacao,
}

impl Motor {
    pub(super) fn visao(&self) -> Visao {
        Visao {
            situacao: self.conexao.situacao,
            nome: self.conexao.nome.clone(),
            fone: self.estado.clone(),
            perto: self.proximidade.perto.clone(),
            chamando: self.proximidade.conectando_ate.is_some(),
            perfil: self.perfis.ativo.clone(),
            perfil_fixo: self.perfis.fixo,
            tocando: self.som.tocando.clone(),
            microfone_mudo: self.som.microfone.as_ref().map(|m| m.mudo),
            buscando: self.som.buscando,
            ouvindo: self.ouvir.ativa(),
            pausa: self.pausa.marcada,
            troca_ocupada: self.conexao.troca_ocupada(),
            tem_original: self.original.is_some(),
            versao: crate::VERSAO,
            atualizacao: self.atualizacao.situacao.clone(),
            config: self.config.clone(),
            ia: self.situacao_da_ia(),
            ambiente: self.situacao_do_ambiente(),
            economia: self.situacao_da_economia(),
        }
    }
}

#[cfg(test)]
impl Visao {
    pub fn de_teste() -> Self {
        super::testes::motor(Config::default()).visao()
    }
}
