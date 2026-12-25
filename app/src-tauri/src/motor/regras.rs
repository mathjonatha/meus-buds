use super::Motor;
use b4_protocolo::Estado;
use b4_windows::{midia::Tecla, sistema};

#[derive(Default)]
pub struct Regras {
    pub avisou_bateria: bool,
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
        let menor = self.estado.menor_carga();
        let baixa = menor.is_some_and(|b| b <= self.config.alerta_bateria);
        if baixa && !self.regras.avisou_bateria {
            if !self.economia_vai_entrar() {
                self.avisa_bateria();
            }
        } else if menor.is_some_and(|b| b > self.config.alerta_bateria.saturating_add(5)) {
            self.regras.avisou_bateria = false;
        }
    }
}
