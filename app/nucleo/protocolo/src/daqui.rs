use crate::Estado;

const FIRMEZA: f64 = 1.5;

#[derive(Debug, Default)]
pub struct Daqui {
    desde: Option<f64>,
    aplicado: bool,
    falta_um: bool,
}

impl Estado {
    pub fn no_ouvido(&self) -> usize {
        usize::from(self.lugar_e.no_ouvido()) + usize::from(self.lugar_d.no_ouvido())
    }

    pub fn aceita_modo(&self, modo: u8) -> bool {
        match self.no_ouvido() {
            0 => false,
            1 => self.ajustes.um_fone || matches!(modo, 0 | 2),
            _ => true,
        }
    }
}

impl Daqui {
    pub fn desligou(&mut self) {
        *self = Self::default();
    }

    pub fn passo(&mut self, e: &Estado, t: f64) -> bool {
        let Some(m) = e.multiponto.filter(|_| e.sincronizado) else { return false };
        let ativo = m.tocando || m.em_chamada;
        if !m.aqui && ativo {
            self.aplicado = false;
        }
        let fones = e.no_ouvido();
        if !m.aqui || fones == 0 || !(ativo || !m.dois_aparelhos) {
            self.desde = None;
            return false;
        }
        if self.aplicado && self.falta_um && fones == 2 {
            self.falta_um = false;
            return true;
        }
        if self.aplicado || t - *self.desde.get_or_insert(t) < FIRMEZA {
            return false;
        }
        self.aplicado = true;
        self.falta_um = fones == 1 && !e.ajustes.um_fone;
        true
    }
}
