use super::{area, Cor, Folha};

pub type Alturas = [f32; 5];

pub fn alturas(modo: u8) -> Alturas {
    match modo {
        1 => [0.95, 0.5, 0.18, 0.5, 0.95],
        2 => [0.34, 0.68, 1.0, 0.68, 0.34],
        3 => [0.42, 0.9, 0.55, 1.0, 0.36],
        _ => [0.18; 5],
    }
}

pub fn mistura(a: Alturas, b: Alturas, k: f32) -> Alturas {
    std::array::from_fn(|i| a[i] + (b[i] - a[i]) * k)
}

pub fn barras(f: &Folha, x: f32, y: f32, lado: f32, h: Alturas, cor: Cor) {
    let grossura = lado * 0.115;
    let passo = (lado - grossura) / 4.0;
    for (i, k) in h.into_iter().enumerate() {
        let alto = (lado * k).max(grossura);
        f.cheia(area(x + passo * i as f32, y + (lado - alto) / 2.0, grossura, alto), grossura / 2.0, cor);
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn cada_modo_tem_um_desenho() {
        for a in 0..4 {
            for b in 0..a {
                assert_ne!(alturas(a), alturas(b));
            }
        }
        let chegou = mistura(alturas(1), alturas(2), 1.0);
        assert!(chegou.iter().zip(alturas(2)).all(|(a, b)| (a - b).abs() < 1e-4));
    }
}
