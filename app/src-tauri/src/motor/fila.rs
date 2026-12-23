use super::{Cartao, Motor};
use std::time::{Duration, Instant};

#[derive(Default)]
pub struct Fila {
    cartoes: Vec<Cartao>,
    livre_em: Option<Instant>,
}

fn dura(c: &Cartao) -> Duration {
    Duration::from_secs(match c {
        Cartao::Bateria { .. } | Cartao::Estojo { .. } => 10,
        _ => 8,
    })
}

impl Fila {
    pub fn ocupa(&mut self, c: &Cartao, agora: Instant) {
        self.livre_em = self.livre_em.max(Some(agora + dura(c)));
    }

    pub fn poe(&mut self, c: Cartao) {
        self.cartoes.push(c);
    }

    pub fn tira(&mut self, sai: impl Fn(&Cartao) -> bool) {
        self.cartoes.retain(|c| !sai(c));
    }

    pub fn solta(&mut self, agora: Instant) -> Option<Cartao> {
        if self.cartoes.is_empty() || self.livre_em.is_some_and(|t| agora < t) {
            return None;
        }
        let c = self.cartoes.remove(0);
        self.ocupa(&c, agora);
        Some(c)
    }
}

impl Motor {
    pub(super) fn tique_fila(&mut self, agora: Instant) {
        if let Some(c) = self.fila.solta(agora) {
            self.saida.cartao(&c, &self.config);
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn um_espera_o_outro_acabar() {
        let (mut f, t) = (Fila::default(), Instant::now());
        let s = |n| t + Duration::from_secs(n);
        let estojo = |f: &mut Fila, n| matches!(f.solta(s(n)), Some(Cartao::Estojo { .. }));
        let carga = |f: &mut Fila, n| matches!(f.solta(s(n)), Some(Cartao::Carregado { .. }));
        f.ocupa(&Cartao::Conectado { e: None, d: None, estojo: None }, t);
        f.poe(Cartao::Estojo { estojo: 9 });
        f.poe(Cartao::Carregado { e: Some(100), d: None });
        assert!(f.solta(s(7)).is_none(), "o de conexão ainda está na tela");
        assert!(estojo(&mut f, 8));
        assert!(f.solta(s(17)).is_none(), "o do estojo ainda está na tela");
        assert!(carga(&mut f, 18));
        assert!(f.solta(s(30)).is_none());
    }

    #[test]
    fn o_que_perdeu_o_sentido_sai_da_espera() {
        let (mut f, t) = (Fila::default(), Instant::now());
        f.poe(Cartao::Estojo { estojo: 9 });
        f.poe(Cartao::Carregado { e: None, d: Some(100) });
        f.tira(|c| matches!(c, Cartao::Estojo { .. }));
        assert!(matches!(f.solta(t), Some(Cartao::Carregado { .. })));
    }
}
