use b4_idioma::tr;
use super::Motor;
use b4_protocolo::Comando;
use b4_windows::{audio, midia::Tocando};
use std::time::Instant;

#[derive(Default)]
pub struct Som {
    pub tocando: Option<Tocando>,
    pub mudo: Option<bool>,
    pub buscando: bool,
    pub eq_reaplicado: Option<Instant>,
}

impl Motor {
    pub(super) fn tique_som(&mut self) {
        let t = self.midia.as_ref().and_then(|m| m.atual());
        let m = audio::microfone_mudo();
        if t != self.som.tocando || m != self.som.mudo {
            self.som.tocando = t;
            self.som.mudo = m;
            self.mudou = true;
        }
        if self.som.buscando && self.algum_no_ouvido() {
            self.para_busca();
            self.erro("busca", tr("Um fone voltou ao ouvido. O som foi interrompido."));
        }
    }

    fn algum_no_ouvido(&self) -> bool {
        self.estado.lugar_e.no_ouvido() || self.estado.lugar_d.no_ouvido()
    }

    pub(super) fn busca(&mut self, lado: &str) {
        if !self.estado.sincronizado {
            return self.erro("busca", tr("O fone não está conectado."));
        }
        if self.algum_no_ouvido() {
            return self.erro("busca", tr("Tire os fones do ouvido antes de tocar."));
        }
        self.envia(Comando::BuscaInicia);
        self.envia(Comando::Mudo(lado == "d", lado == "e"));
        self.som.buscando = true;
        self.mudou = true;
    }

    pub(super) fn para_busca(&mut self) {
        self.envia(Comando::BuscaPara);
        self.som.buscando = false;
        self.mudou = true;
    }
}
