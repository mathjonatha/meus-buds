use std::collections::VecDeque;

pub const TAXA: usize = 48_000;
pub const CANAIS: usize = 2;
const POR_MS: usize = TAXA / 1000 * CANAIS;

const MAXIMO: usize = 80 * POR_MS;
const SOBRA: usize = 25 * POR_MS;
const ENTRADA: f32 = (400 * POR_MS) as f32;

#[derive(Default)]
pub struct Fila {
    amostras: VecDeque<f32>,
    passaram: usize,
}

fn protege(x: f32) -> f32 {
    const JOELHO: f32 = 0.7;
    let a = x.abs();
    if a <= JOELHO {
        return x;
    }
    let sobra = 1.0 - JOELHO;
    x.signum() * (JOELHO + sobra * (1.0 - (-(a - JOELHO) / sobra).exp())).min(0.99)
}

impl Fila {
    pub fn poe(&mut self, som: impl Iterator<Item = f32>, volume: f32) {
        for x in som {
            let entrada = (self.passaram as f32 / ENTRADA).min(1.0);
            self.passaram = self.passaram.saturating_add(1);
            self.amostras.push_back(protege(x * volume * entrada));
        }
        if self.amostras.len() > MAXIMO {
            let fora = (self.amostras.len() - SOBRA) / CANAIS * CANAIS;
            self.amostras.drain(..fora);
        }
    }

    pub fn tira(&mut self, destino: &mut [f32]) {
        for d in destino {
            *d = self.amostras.pop_front().unwrap_or(0.0);
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn nunca_estoura_nem_inverte() {
        for i in 0..=400 {
            let x = i as f32 / 20.0;
            assert!(protege(x) < 1.0 && protege(-x) == -protege(x));
        }
        assert_eq!(protege(0.5), 0.5);
        assert!(protege(0.9) > protege(0.8));
    }

    #[test]
    fn o_atraso_nao_cresce() {
        let mut f = Fila::default();
        for _ in 0..1000 {
            f.poe(std::iter::repeat_n(0.1, 10 * POR_MS), 1.0);
            f.tira(&mut vec![0.0; 9 * POR_MS]);
            assert!(f.amostras.len() <= MAXIMO && f.amostras.len() % CANAIS == 0);
        }
    }

    #[test]
    fn comeca_baixo_e_completa_com_silencio() {
        let mut f = Fila::default();
        f.poe([0.5; 4].into_iter(), 1.0);
        let mut d = [9.0; 6];
        f.tira(&mut d);
        assert!(d[..4].iter().all(|x| *x < 0.01) && d[4..] == [0.0, 0.0]);
    }
}
