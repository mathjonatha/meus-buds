use super::Motor;
use crate::arquivos;
use b4_protocolo::{Medidor, Mes, Resultado};
use b4_windows::sistema::mes_local;
use std::time::{SystemTime, UNIX_EPOCH};

const ARQUIVO: &str = "saude.json";

pub struct Saude {
    medidor: Medidor,
    meses: Vec<Mes>,
}

impl Saude {
    pub fn carrega() -> Self {
        Self { medidor: Medidor::default(), meses: arquivos::le(ARQUIVO).unwrap_or_default() }
    }
}

pub fn resultado() -> Option<Resultado> {
    b4_protocolo::resultado(&arquivos::le::<Vec<Mes>>(ARQUIVO)?, &mes_local())
}

impl Motor {
    pub(super) fn tique_saude(&mut self) {
        let t = SystemTime::now().duration_since(UNIX_EPOCH).map_or(0, |d| d.as_secs());
        let s = &mut self.saude;
        if s.medidor.passo(&mut s.meses, &self.estado, t, &mes_local()) {
            arquivos::grava(ARQUIVO, &s.meses);
        }
    }
}
