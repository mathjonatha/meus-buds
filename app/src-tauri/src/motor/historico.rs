use super::Motor;
use crate::arquivos;
use serde::{Deserialize, Serialize};
use std::time::{SystemTime, UNIX_EPOCH};

const ARQUIVO: &str = "bateria.json";
const DIAS: u64 = 7;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Amostra {
    pub t: u64,
    pub e: Option<u8>,
    pub d: Option<u8>,
    pub c: Option<u8>,
}

pub struct Historico {
    pub lista: Vec<Amostra>,
}

impl Historico {
    pub fn carrega() -> Self {
        Self { lista: arquivos::le(ARQUIVO).unwrap_or_default() }
    }
}

impl Motor {
    pub(super) fn tique_historico(&mut self) {
        let e = &self.estado;
        if !e.sincronizado || e.bateria_e.is_none() && e.bateria_d.is_none() {
            return;
        }
        let t = SystemTime::now().duration_since(UNIX_EPOCH).map_or(0, |d| d.as_secs());
        let a = Amostra { t, e: e.bateria_e, d: e.bateria_d, c: e.bateria_estojo };
        let l = &mut self.historico.lista;
        if l.last().is_some_and(|u| (u.e, u.d, u.c) == (a.e, a.d, a.c) && t - u.t.min(t) < 30 * 60) {
            return;
        }
        l.push(a);
        l.retain(|a| t.saturating_sub(a.t) < DIAS * 86_400);
        arquivos::grava(ARQUIVO, l);
        let v = serde_json::to_value(&*l).unwrap_or_default();
        self.saida.sinal("historico", v);
    }
}
