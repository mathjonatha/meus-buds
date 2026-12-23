use super::{Cartao, Motor};
use b4_protocolo::Estado;
use b4_windows::{midia::Tecla, sistema};
use std::time::Instant;

#[derive(Default)]
pub struct Regras {
    avisou_bateria: bool,
    pausou: bool,
}

impl Regras {
    pub fn desligou(&mut self) {
        *self = Self::default();
    }
}

fn no_ouvido(e: &Estado) -> usize {
    usize::from(e.lugar_e.no_ouvido()) + usize::from(e.lugar_d.no_ouvido())
}

impl Motor {
    pub(super) fn lugar_mudou(&mut self, antes: &Estado) {
        let (a, d) = (no_ouvido(antes), no_ouvido(&self.estado));
        if a > 0 && d == 0 {
            if self.config.tirar_pausa {
                self.regras.pausou = self.midia.as_ref().is_some_and(|m| m.pausa_tudo() > 0);
            }
            if self.config.tirar_bloqueia && a == 2 {
                sistema::bloqueia_tela();
            }
        }
        if d > a && std::mem::take(&mut self.regras.pausou) && self.config.colocar_retoma {
            if let Some(m) = &self.midia {
                m.tecla(Tecla::Tocar);
            }
        }
    }

    pub(super) fn confere_bateria(&mut self) {
        let e = &self.estado;
        let lados = [(e.bateria_e, e.carregando_e, e.lugar_e), (e.bateria_d, e.carregando_d, e.lugar_d)];
        let menor = lados.iter().filter(|(_, c, l)| !c && !l.no_estojo()).filter_map(|(b, _, _)| *b).min();
        let baixa = menor.is_some_and(|b| b <= self.config.alerta_bateria);
        if baixa && !self.regras.avisou_bateria {
            self.regras.avisou_bateria = true;
            let c = Cartao::Bateria { e: e.bateria_e, d: e.bateria_d, estojo: e.bateria_estojo };
            self.saida.cartao(&c, &self.config);
            self.fila.ocupa(&c, Instant::now());
        } else if menor.is_some_and(|b| b > self.config.alerta_bateria.saturating_add(5)) {
            self.regras.avisou_bateria = false;
        }
    }
}
