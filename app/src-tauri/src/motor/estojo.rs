use super::{Cartao, Motor};
use b4_protocolo::Estado;

#[derive(Default)]
pub struct Estojo {
    avisou: bool,
}

impl Estojo {
    pub fn confere(&mut self, e: &Estado, limite: u8) -> Option<u8> {
        let nivel = e.bateria_estojo.filter(|&n| n > 0);
        if e.carregando_estojo || nivel.is_some_and(|n| n > limite.saturating_add(5)) {
            self.avisou = false;
            return None;
        }
        let dentro = e.lugar_e.no_estojo() || e.lugar_d.no_estojo();
        let n = nivel.filter(|&n| n <= limite && e.sincronizado && dentro && !self.avisou)?;
        self.avisou = true;
        Some(n)
    }
}

impl Motor {
    pub(super) fn confere_estojo(&mut self) {
        if let Some(estojo) = self.estojo.confere(&self.estado, self.config.alerta_bateria) {
            self.fila.poe(Cartao::Estojo { estojo });
        } else if !self.estojo.avisou {
            self.fila.tira(|c| matches!(c, Cartao::Estojo { .. }));
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;
    use b4_protocolo::Lugar;

    fn fone(nivel: u8, lugar_d: Lugar) -> Estado {
        Estado { sincronizado: true, lugar_e: Lugar::NoOuvido, lugar_d, bateria_estojo: Some(nivel), ..Default::default() }
    }

    #[test]
    fn avisa_uma_vez_e_so_rearma_quando_carrega() {
        let mut a = Estojo::default();
        let mut passo = |e: &Estado| a.confere(e, 15);
        let baixo = fone(12, Lugar::NoEstojo);
        assert_eq!(passo(&fone(12, Lugar::Fora)), None, "os dois fora");
        assert_eq!(passo(&Estado { carregando_estojo: true, ..baixo.clone() }), None, "carregando");
        assert_eq!(passo(&fone(0, Lugar::NoEstojo)), None, "sem leitura");
        assert_eq!(passo(&fone(16, Lugar::NoEstojo)), None, "acima do limite");
        assert_eq!(passo(&baixo), Some(12));
        assert_eq!(passo(&baixo), None, "já avisou");
        let mut fora = baixo.clone();
        fora.desconecta();
        assert_eq!(passo(&fora), None);
        assert_eq!(passo(&baixo), None, "conectou de novo");
        assert_eq!(passo(&fone(20, Lugar::NoEstojo)), None, "ainda na folga");
        assert_eq!(passo(&baixo), None);
        assert_eq!(passo(&Estado { carregando_estojo: true, ..baixo.clone() }), None);
        assert_eq!(passo(&fone(15, Lugar::EstojoFechado)), Some(15), "carregou e acabou de novo");
        assert_eq!(passo(&fone(21, Lugar::NoEstojo)), None);
        assert_eq!(passo(&baixo), Some(12), "passou da folga");
    }
}
