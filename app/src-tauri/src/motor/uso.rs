use super::Motor;
use crate::arquivos;
use b4_windows::sistema::dia_local;
use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;

const ARQUIVO: &str = "uso.json";
const DIAS: usize = 60;
const GRAVA_A_CADA: u32 = 60;

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Dia {
    pub no_ouvido: u32,
    pub ouvindo: u32,
    pub volume_alto: u32,
    pub por_conteudo: BTreeMap<String, u32>,
    pub por_modo: BTreeMap<String, u32>,
}

pub type Dias = BTreeMap<String, Dia>;

#[derive(Default)]
pub struct Uso {
    dias: Option<Dias>,
    segundos: u32,
}

pub fn le() -> Dias {
    arquivos::le(ARQUIVO).unwrap_or_default()
}

impl Motor {
    pub(super) fn tique_uso(&mut self) {
        if !self.config.ia_ativa || !self.estado.sincronizado || self.estado.no_ouvido() == 0 {
            return;
        }
        let toca = self.som.tocando.as_ref().is_some_and(|t| t.tocando) && self.estado.multiponto.is_none_or(|m| m.aqui);
        let conteudo = self.conteudo.achado.as_ref().map_or("outro", |a| &a.categoria).to_string();
        let modo = ["desligado", "anc", "ambiente", "adaptativo"].get(usize::from(self.estado.ajustes.modo)).copied().unwrap_or("desligado");
        let u = &mut self.uso;
        let dias = u.dias.get_or_insert_with(le);
        let d = dias.entry(dia_local()).or_default();
        d.no_ouvido += 1;
        *d.por_modo.entry(modo.into()).or_default() += 1;
        if toca {
            d.ouvindo += 1;
            *d.por_conteudo.entry(conteudo).or_default() += 1;
        }
        u.segundos += 1;
        if u.segundos % GRAVA_A_CADA == 0 {
            if toca && self.conexao.endereco.and_then(b4_windows::audio::volume_do_fone).is_some_and(|v| v >= 80) {
                if let Some(d) = dias.get_mut(&dia_local()) {
                    d.volume_alto += GRAVA_A_CADA;
                }
            }
            while dias.len() > DIAS {
                dias.pop_first();
            }
            arquivos::grava(ARQUIVO, dias);
        }
    }
}
