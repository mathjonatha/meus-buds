pub type Quaternio = [f32; 4];
pub type Eixo = [f32; 3];

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum GestoCabeca {
    Sim,
    Nao,
}

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct Eixos {
    pub sim: Eixo,
    pub nao: Eixo,
}

impl Default for Eixos {
    fn default() -> Self {
        Self { sim: [-0.141, -0.382, 0.913], nao: [0.925, 0.201, 0.322] }
    }
}

fn vezes(a: Quaternio, b: Quaternio) -> Quaternio {
    [
        a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
        a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
        a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
        a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2],
    ]
}
fn conj(q: Quaternio) -> Quaternio {
    [-q[0], -q[1], -q[2], q[3]]
}
fn esc(a: Eixo, b: Eixo) -> f32 {
    a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
}
fn norma(a: Eixo) -> f32 {
    esc(a, a).sqrt()
}

fn giro(a: Quaternio, b: Quaternio) -> Eixo {
    let mut d = vezes(conj(a), b);
    if d[3] < 0.0 {
        d = d.map(|v| -v);
    }
    let v = [d[0], d[1], d[2]];
    let s = norma(v);
    let k = if s < 1e-6 { 0.0 } else { (2.0 * s.atan2(d[3])).to_degrees() / s };
    v.map(|c| c * k)
}

pub fn aprende_eixo(leituras: &[Quaternio]) -> Option<Eixo> {
    let g: Vec<Eixo> = leituras.windows(2).map(|p| giro(p[0], p[1])).filter(|g| norma(*g) < 45.0).collect();
    let total: f32 = g.iter().map(|v| norma(*v)).sum();
    if total < 90.0 {
        return None;
    }
    let mut e = g.iter().copied().max_by(|a, b| norma(*a).total_cmp(&norma(*b)))?;
    for _ in 0..30 {
        let mut n = [0.0; 3];
        for v in &g {
            let p = esc(*v, e);
            for i in 0..3 {
                n[i] += v[i] * p;
            }
        }
        let t = norma(n);
        if t < 1e-6 {
            return None;
        }
        e = n.map(|c| c / t);
    }
    let puro: f32 = g.iter().map(|v| esc(*v, e).abs()).sum();
    (puro / total > 0.8).then_some(e)
}

#[derive(Debug, Default, Clone)]
struct Oscila {
    angulo: f32,
    extremo: f32,
    sentido: i8,
    voltas: Vec<f64>,
}

const AMPLITUDE: f32 = 9.0;
const JANELA: f64 = 1.6;
const VOLTAS: usize = 3;
const DESCANSO: f64 = 1.5;
const LACUNA: f64 = 0.45;

impl Oscila {
    fn passo(&mut self, graus: f32, t: f64) -> bool {
        self.angulo += graus;
        let d = self.angulo - self.extremo;
        let s = if d > 0.0 { 1 } else { -1 };
        if s == self.sentido {
            self.extremo = self.angulo;
        } else if d.abs() >= AMPLITUDE {
            self.sentido = s;
            self.extremo = self.angulo;
            self.voltas.push(t);
        }
        self.voltas.retain(|v| t - v <= JANELA);
        self.voltas.len() >= VOLTAS
    }
}

#[derive(Debug, Default, Clone)]
pub struct DetectorCabeca {
    pub eixos: Eixos,
    antes: Option<(Quaternio, f64)>,
    sim: Oscila,
    nao: Oscila,
    forca_sim: f32,
    forca_nao: f32,
    forca: f32,
    livre_em: f64,
    neutro: Option<Quaternio>,
}

impl DetectorCabeca {
    pub fn novo(eixos: Eixos) -> Self {
        Self { eixos, ..Default::default() }
    }

    pub fn passo(&mut self, q: Quaternio, t: f64) -> Option<GestoCabeca> {
        self.neutro.get_or_insert(q);
        let (a, ta) = self.antes.replace((q, t))?;
        let dt = t - ta;
        if !(0.0..LACUNA).contains(&dt) {
            self.recomeca();
            return None;
        }
        let g = giro(a, q);
        let (gs, gn) = (esc(g, self.eixos.sim), esc(g, self.eixos.nao));
        let f = (-dt as f32 / 0.8).exp();
        self.forca_sim = self.forca_sim * f + gs.abs();
        self.forca_nao = self.forca_nao * f + gn.abs();
        self.forca = self.forca * f + norma(g);
        let (fez_sim, fez_nao) = (self.sim.passo(gs, t), self.nao.passo(gn, t));
        if t < self.livre_em {
            return None;
        }
        let domina = |eu: f32, outro: f32, total: f32| eu > outro * 1.7 && eu > total * 0.72;
        let gesto = if fez_sim && domina(self.forca_sim, self.forca_nao, self.forca) {
            GestoCabeca::Sim
        } else if fez_nao && domina(self.forca_nao, self.forca_sim, self.forca) {
            GestoCabeca::Nao
        } else {
            return None;
        };
        self.livre_em = t + DESCANSO;
        self.recomeca();
        Some(gesto)
    }

    fn recomeca(&mut self) {
        self.sim = Oscila::default();
        self.nao = Oscila::default();
        (self.forca_sim, self.forca_nao, self.forca) = (0.0, 0.0, 0.0);
    }

    pub fn inclinacao(&self) -> Option<f32> {
        let r = vezes(conj(self.neutro?), self.antes?.0);
        let a = (2.0 * esc([r[0], r[1], r[2]], self.eixos.sim).atan2(r[3])).to_degrees();
        Some(((a + 540.0) % 360.0 - 180.0).abs())
    }

    pub fn centraliza(&mut self) {
        self.neutro = self.antes.map(|a| a.0);
    }
}

#[cfg(test)]
mod testes {
    use super::*;
    use GestoCabeca::*;

    fn gravacao(s: &str) -> Vec<(f64, Quaternio)> {
        let v: Vec<[f64; 5]> = serde_json::from_str(s).unwrap();
        v.iter().map(|l| (l[0], [l[1] as f32, l[2] as f32, l[3] as f32, l[4] as f32])).collect()
    }
    fn gestos(l: &[(f64, Quaternio)]) -> Vec<(f64, GestoCabeca)> {
        let mut d = DetectorCabeca::default();
        l.iter().filter_map(|(t, q)| d.passo(*q, *t).map(|g| (*t, g))).collect()
    }

    #[test]
    fn gravacao_com_os_dois_gestos() {
        let g = gestos(&gravacao(include_str!("../dados/sim_nao_sim.json")));
        println!("{g:?}");
        assert!(g.iter().any(|(t, g)| *t < 2.4 && *g == Sim) || g.iter().any(|(t, g)| *t > 10.0 && *g == Sim));
        assert!(g.iter().any(|(t, g)| (2.5..7.5).contains(t) && *g == Nao));
        assert!(g.iter().all(|(t, g)| ((2.5..7.5).contains(t)) == (*g == Nao)), "trocou os gestos");
    }

    #[test]
    fn gravacao_so_com_nao() {
        let g = gestos(&gravacao(include_str!("../dados/nao.json")));
        println!("{g:?}");
        assert!(!g.is_empty() && g.iter().all(|(_, g)| *g == Nao));
    }

    #[test]
    fn aprende_os_eixos_das_gravacoes() {
        let p = Eixos::default();
        let l = gravacao(include_str!("../dados/sim_nao_sim.json"));
        let trecho = |a: f64, b: f64| l.iter().filter(|(t, _)| (a..b).contains(t)).map(|(_, q)| *q).collect::<Vec<_>>();
        assert!(esc(aprende_eixo(&trecho(10.8, 12.4)).unwrap(), p.sim).abs() > 0.97);
        assert!(esc(aprende_eixo(&trecho(2.6, 6.9)).unwrap(), p.nao).abs() > 0.95);
        assert!(aprende_eixo(&trecho(1.1, 2.5)).is_none(), "parado não ensina nada");
    }

    fn oscila(e: Eixo, graus: f32, ritmo: f32) -> Vec<(f64, Quaternio)> {
        let n = norma(e);
        (0..150)
            .map(|i| {
                let t = i as f32 / 40.0;
                let m = ((t * ritmo).sin() * graus).to_radians() / 2.0;
                (f64::from(t), [e[0] / n * m.sin(), e[1] / n * m.sin(), e[2] / n * m.sin(), m.cos()])
            })
            .collect()
    }

    #[test]
    fn ignora_o_que_nao_e_gesto() {
        let p = Eixos::default();
        assert_eq!(gestos(&oscila(p.sim, 14.0, 10.0))[0].1, Sim);
        assert_eq!(gestos(&oscila(p.nao, 20.0, 10.0))[0].1, Nao);
        assert!(gestos(&oscila(p.sim, 2.0, 11.0)).is_empty(), "tremor");
        assert!(gestos(&oscila(p.nao, 35.0, 1.2)).is_empty(), "olhar devagar para o lado");
        let meio = [p.sim[0] + p.nao[0], p.sim[1] + p.nao[1], p.sim[2] + p.nao[2]];
        assert!(gestos(&oscila(meio, 20.0, 10.0)).is_empty(), "diagonal é ambígua");
    }

    #[test]
    fn mede_a_cabeca_baixa() {
        let mut d = DetectorCabeca::default();
        for (t, q) in oscila(d.eixos.sim, 30.0, 0.8).into_iter().take(75) {
            d.passo(q, t);
        }
        assert!((25.0..35.0).contains(&d.inclinacao().unwrap()));
        d.centraliza();
        assert!(d.inclinacao().unwrap() < 1.0);
    }
}
