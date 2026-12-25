use super::{Cartao, Motor};
use b4_idioma::{com, tr};
use serde::Serialize;
use std::time::{Duration, Instant, SystemTime, UNIX_EPOCH};

const MAXIMO: u64 = 180;

#[derive(Debug, Clone, Copy, Serialize)]
pub struct Marcado {
    pub minutos: u64,
    pub fim: u64,
    #[serde(skip)]
    ate: Instant,
}

#[derive(Default)]
pub struct Foco {
    pub marcado: Option<Marcado>,
}

impl Motor {
    pub(super) fn poe_foco(&mut self, minutos: &str) {
        if !self.config.ia_ativa {
            return self.erro("foco", tr("Ligue o modo com IA na aba Inteligência primeiro."));
        }
        let pedido = if minutos.is_empty() && self.foco.marcado.is_none() { u64::from(self.config.ia_foco_minutos) } else { minutos.parse().unwrap_or(0) };
        let n = pedido.min(MAXIMO);
        let dura = Duration::from_secs(n * 60);
        let fim = (SystemTime::now() + dura).duration_since(UNIX_EPOCH).map_or(0, |t| t.as_secs());
        self.foco.marcado = (n > 0).then(|| Marcado { minutos: n, fim, ate: Instant::now() + dura });
        if self.config.ia_foco_som {
            self.ambiente(if n > 0 { "sim" } else { "nao" });
        }
        self.mudou = true;
    }

    pub(super) fn tique_foco(&mut self, agora: Instant) {
        let Some(m) = self.foco.marcado.filter(|m| agora >= m.ate) else { return };
        self.foco.marcado = None;
        self.mudou = true;
        if self.config.ia_foco_som {
            self.ambiente("nao");
        }
        if self.config.ia_foco_pausa {
            let _ = self.midia.as_ref().map(|m| m.pausa_tudo());
        }
        let texto = com(tr("Foram {0} minutos de foco. Hora de uma pausa."), &[&m.minutos]);
        self.fila.poe(Cartao::Ia { titulo: tr("Foco terminado").into(), texto: texto.clone() });
        self.diz(texto);
    }
}
