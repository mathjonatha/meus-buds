use super::Motor;
use crate::config::Config;
use serde_json::json;
use std::time::Instant;

impl Motor {
    pub(super) fn tique_daqui(&mut self, agora: Instant) {
        let t = agora.duration_since(self.inicio).as_secs_f64();
        if self.daqui.passo(&self.estado, t) && self.config.daqui_ligado {
            crate::diario::escreve("o som chegou: usando os ajustes deste computador");
            self.aplica_daqui();
        }
    }

    pub(super) fn daqui_configurou(&mut self, antes: &Config) {
        let c = &self.config;
        let igual = (antes.daqui_ligado, antes.daqui_modo, antes.daqui_eq) == (c.daqui_ligado, c.daqui_modo, c.daqui_eq);
        let aqui = self.estado.sincronizado && self.estado.multiponto.is_none_or(|m| m.aqui);
        if !igual && c.daqui_ligado && aqui {
            self.aplica_daqui();
        }
    }

    fn aplica_daqui(&mut self) {
        let c = &self.config;
        let quer = [("modo", c.daqui_modo.map(|n| json!(n))), ("eq", c.daqui_eq.map(|n| json!(n)))];
        for (chave, v) in quer {
            let Some(v) = v else { continue };
            let cabe = chave != "modo" || v.as_u64().is_some_and(|m| self.estado.aceita_modo(m as u8));
            if !self.perfis.segura(chave, &v) && cabe && self.valor(chave) != v {
                self.ajusta(chave, &v);
            }
        }
    }
}
