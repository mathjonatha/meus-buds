use super::pilha::Camada;
use super::Motor;
use b4_protocolo::Lugar;
use std::time::{Duration, Instant};

const DEPOIS_DE_MEXER: Duration = Duration::from_secs(3);

#[derive(Default)]
pub struct Letreiro {
    modo: Option<u8>,
    lugares: Option<[Lugar; 2]>,
    mexeu: Option<Instant>,
}

impl Letreiro {
    pub fn passo(&mut self, modo: Option<u8>, lugares: [Lugar; 2], agora: Instant) -> Option<u8> {
        if self.lugares.replace(lugares) != Some(lugares) {
            self.mexeu = Some(agora);
        }
        let antes = std::mem::replace(&mut self.modo, modo)?;
        let quieto = self.mexeu.is_none_or(|t| agora - t >= DEPOIS_DE_MEXER);
        (quieto && modo.is_some_and(|m| m != antes)).then_some(antes)
    }
}

impl Motor {
    pub(super) fn confere_modo(&mut self, agora: Instant) {
        let e = &self.estado;
        let modo = e.sincronizado.then_some(e.ajustes.modo);
        if let Some(antes) = self.letreiro.passo(modo, [e.lugar_e, e.lugar_d], agora) {
            let economia = modo == Some(0) && self.memoria.pilha.dona("modo") == Some(Camada::Economia);
            if self.config.aviso_de_modo && !economia {
                self.saida.modo_mudou(antes, &self.estado.ajustes, &self.config);
            }
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    const NO_OUVIDO: [Lugar; 2] = [Lugar::NoOuvido; 2];

    #[test]
    fn so_avisa_quando_alguem_troca() {
        let t0 = Instant::now();
        let s = |n| t0 + Duration::from_secs(n);
        let mut l = Letreiro::default();
        assert_eq!(l.passo(Some(3), NO_OUVIDO, s(0)), None, "acabou de conectar");
        assert_eq!(l.passo(Some(1), NO_OUVIDO, s(5)), Some(3));
        assert_eq!(l.passo(Some(1), NO_OUVIDO, s(6)), None, "nada mudou");
        assert_eq!(l.passo(Some(0), [Lugar::Fora, Lugar::NoOuvido], s(7)), None, "tirou do ouvido");
        assert_eq!(l.passo(Some(1), NO_OUVIDO, s(9)), None, "colocou de volta");
        assert_eq!(l.passo(None, NO_OUVIDO, s(20)), None, "desconectou");
        assert_eq!(l.passo(Some(2), NO_OUVIDO, s(30)), None, "conectou de novo");
        assert_eq!(l.passo(Some(3), NO_OUVIDO, s(40)), Some(2));
    }
}
