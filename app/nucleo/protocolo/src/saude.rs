use crate::Estado;
use serde::{Deserialize, Serialize};

const GUARDA: i32 = 24;
const ANTES: i32 = 6;
const SALTO: u8 = 5;
const PARADO: u64 = 60 * 60;
const GASTO_MINIMO: u64 = 30;
const TEMPO_MINIMO: u64 = 2 * 60 * 60;

#[derive(Debug, Clone, Copy, Default, PartialEq, Serialize, Deserialize)]
pub struct Soma {
    pub gasto: u64,
    pub segundos: u64,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Mes {
    pub mes: String,
    pub e: Soma,
    pub d: Soma,
}

#[derive(Debug, Clone, Copy, PartialEq, Serialize)]
pub struct Resultado {
    pub e: u64,
    pub d: u64,
    pub rapido: Option<&'static str>,
    pub antes: Option<Antes>,
}

#[derive(Debug, Clone, Copy, PartialEq, Serialize)]
pub struct Antes {
    pub meses: i32,
    pub e: u64,
    pub d: u64,
}

#[derive(Debug, Clone, Copy)]
struct Trecho {
    nivel: u8,
    desde: Option<u64>,
    visto: u64,
}

#[derive(Debug, Default)]
pub struct Medidor([Option<Trecho>; 2]);

impl Medidor {
    pub fn passo(&mut self, meses: &mut Vec<Mes>, e: &Estado, t: u64, mes: &str) -> bool {
        let lados = [(e.bateria_e, e.lugar_e, e.carregando_e), (e.bateria_d, e.lugar_d, e.carregando_d)];
        let mut somou = false;
        for (i, (bateria, lugar, carregando)) in lados.into_iter().enumerate() {
            let nivel = bateria.filter(|_| e.sincronizado && lugar.no_ouvido() && !carregando);
            let Some(s) = mede(&mut self.0[i], nivel, t) else { continue };
            guarda(meses, mes, i, s);
            somou = true;
        }
        somou
    }
}

fn mede(trecho: &mut Option<Trecho>, nivel: Option<u8>, t: u64) -> Option<Soma> {
    let Some(n) = nivel else {
        *trecho = None;
        return None;
    };
    let Some(a) = trecho.filter(|a| t >= a.visto && n <= a.nivel && a.nivel - n <= SALTO) else {
        *trecho = Some(Trecho { nivel: n, desde: None, visto: t });
        return None;
    };
    let desde = a.desde.filter(|d| t - d <= PARADO);
    if n == a.nivel {
        *trecho = Some(Trecho { desde, visto: t, ..a });
        return None;
    }
    *trecho = Some(Trecho { nivel: n, desde: Some(t), visto: t });
    desde.map(|d| Soma { gasto: u64::from(a.nivel - n), segundos: t - d })
}

fn guarda(meses: &mut Vec<Mes>, mes: &str, lado: usize, s: Soma) {
    let i = meses.iter().position(|m| m.mes == mes).unwrap_or_else(|| {
        meses.push(Mes { mes: mes.into(), e: Soma::default(), d: Soma::default() });
        meses.len() - 1
    });
    let m = &mut meses[i];
    let soma = if lado == 0 { &mut m.e } else { &mut m.d };
    soma.junta(s);
    meses.retain(|m| numero(mes) - numero(&m.mes) < GUARDA);
}

fn numero(mes: &str) -> i32 {
    mes.split_once('-').and_then(|(a, m)| Some(a.parse::<i32>().ok()? * 12 + m.parse::<i32>().ok()? - 1)).unwrap_or(0)
}

fn trio(meses: &[Mes], fim: i32) -> Option<[Soma; 2]> {
    let mut t = [Soma::default(); 2];
    for m in meses.iter().filter(|m| (0..3).contains(&(fim - numero(&m.mes)))) {
        t[0].junta(m.e);
        t[1].junta(m.d);
    }
    t.iter().all(|s| s.gasto >= GASTO_MINIMO && s.segundos >= TEMPO_MINIMO).then_some(t)
}

impl Soma {
    fn junta(&mut self, s: Soma) {
        self.gasto += s.gasto;
        self.segundos += s.segundos;
    }

    fn minutos(self) -> u64 {
        (100 * self.segundos + 300 * self.gasto) / (600 * self.gasto) * 10
    }
}

pub fn resultado(meses: &[Mes], mes: &str) -> Option<Resultado> {
    let atual = numero(mes);
    let [e, d] = trio(meses, atual)?;
    let (a, b) = (e.gasto * d.segundos, d.gasto * e.segundos);
    let rapido = (a.max(b) * 5 >= a.min(b) * 6).then_some(if a > b { "e" } else { "d" });
    let antes = meses.iter().map(|m| numero(&m.mes)).min().and_then(|primeiro| {
        (primeiro..=atual - ANTES).find_map(|fim| trio(meses, fim).map(|[e, d]| Antes { meses: atual - fim, e: e.minutos(), d: d.minutos() }))
    });
    Some(Resultado { e: e.minutos(), d: d.minutos(), rapido, antes })
}

#[cfg(test)]
mod testes {
    use super::*;
    use crate::Lugar::{self, Fora, NoEstojo, NoOuvido};

    const MES: &str = "2026-12";
    const NADA: Soma = Soma { gasto: 0, segundos: 0 };

    fn lado(nivel: u8) -> (Option<u8>, Lugar, bool) {
        (Some(nivel), NoOuvido, false)
    }

    fn fone(e: (Option<u8>, Lugar, bool), d: (Option<u8>, Lugar, bool)) -> Estado {
        Estado { sincronizado: true, bateria_e: e.0, lugar_e: e.1, carregando_e: e.2, bateria_d: d.0, lugar_d: d.1, carregando_d: d.2, ..Default::default() }
    }

    fn esquerdo(nivel: u8) -> Estado {
        fone(lado(nivel), (None, Fora, false))
    }

    #[derive(Default)]
    struct Uso {
        medidor: Medidor,
        meses: Vec<Mes>,
    }

    impl Uso {
        fn passo(&mut self, e: &Estado, t: u64) -> bool {
            self.medidor.passo(&mut self.meses, e, t, MES)
        }

        fn esquerdo(&mut self, leituras: &[(u8, u64)]) -> Soma {
            for &(nivel, t) in leituras {
                self.passo(&esquerdo(nivel), t);
            }
            self.meses.first().map_or(NADA, |m| m.e)
        }
    }

    fn soma(gasto: u64, segundos: u64) -> Soma {
        Soma { gasto, segundos }
    }

    #[test]
    fn a_primeira_queda_so_marca_o_comeco() {
        let mut u = Uso::default();
        assert_eq!(u.esquerdo(&[(90, 0), (89, 500)]), NADA);
        assert_eq!(u.esquerdo(&[(88, 800)]), soma(1, 300));
    }

    #[test]
    fn soma_de_queda_a_queda_e_so_avisa_quando_soma() {
        let mut u = Uso::default();
        assert_eq!(u.esquerdo(&[(90, 0), (89, 100), (89, 300), (87, 700), (86, 1000), (81, 2000)]), soma(8, 1900));
        assert!(!u.passo(&esquerdo(81), 2001));
        assert!(u.passo(&esquerdo(80), 2400));
    }

    #[test]
    fn cada_motivo_descarta_o_trecho_em_aberto() {
        let fora = [
            fone((Some(89), Fora, false), lado(50)),
            fone((Some(89), NoEstojo, false), lado(50)),
            fone((Some(89), NoOuvido, true), lado(50)),
            fone((None, NoOuvido, false), lado(50)),
            Estado { sincronizado: false, ..esquerdo(89) },
        ];
        for motivo in fora {
            let mut u = Uso::default();
            u.esquerdo(&[(90, 0), (89, 100)]);
            u.passo(&motivo, 200);
            assert_eq!(u.esquerdo(&[(89, 300), (88, 400)]), NADA, "{motivo:?}");
            assert_eq!(u.esquerdo(&[(87, 500)]), soma(1, 100), "{motivo:?}");
        }
    }

    #[test]
    fn subir_descarta() {
        let mut u = Uso::default();
        assert_eq!(u.esquerdo(&[(90, 0), (89, 100), (95, 200), (94, 300)]), NADA);
        assert_eq!(u.esquerdo(&[(93, 400)]), soma(1, 100));
    }

    #[test]
    fn cair_mais_de_cinco_de_uma_vez_descarta() {
        let mut u = Uso::default();
        assert_eq!(u.esquerdo(&[(90, 0), (89, 100), (83, 200), (82, 300)]), NADA);
        assert_eq!(u.esquerdo(&[(77, 400)]), soma(5, 100));
    }

    #[test]
    fn mais_de_uma_hora_sem_queda_descarta() {
        let mut u = Uso::default();
        assert_eq!(u.esquerdo(&[(90, 0), (89, 100), (89, 3701), (88, 3800)]), NADA);
        assert_eq!(u.esquerdo(&[(87, 7401)]), NADA);
        assert_eq!(u.esquerdo(&[(86, 11001)]), soma(1, 3600));
    }

    #[test]
    fn relogio_para_tras_descarta() {
        let mut u = Uso::default();
        assert_eq!(u.esquerdo(&[(90, 0), (89, 1000), (89, 5000), (89, 4000), (88, 4100)]), NADA);
        assert_eq!(u.esquerdo(&[(87, 4200)]), soma(1, 100));
    }

    #[test]
    fn um_lado_nao_afeta_o_outro() {
        let mut u = Uso::default();
        u.passo(&fone(lado(90), lado(80)), 0);
        u.passo(&fone(lado(89), lado(79)), 100);
        u.passo(&fone((Some(89), Fora, false), lado(78)), 200);
        u.passo(&fone(lado(89), lado(77)), 400);
        u.passo(&fone(lado(88), lado(77)), 500);
        u.passo(&fone(lado(87), lado(76)), 700);
        assert_eq!((u.meses[0].e, u.meses[0].d), (soma(1, 200), soma(3, 600)));
    }

    #[test]
    fn cada_mes_tem_a_sua_soma() {
        let mut u = Uso::default();
        u.medidor.passo(&mut u.meses, &esquerdo(90), 0, "2026-11");
        u.medidor.passo(&mut u.meses, &esquerdo(89), 100, "2026-11");
        u.medidor.passo(&mut u.meses, &esquerdo(88), 200, "2026-11");
        u.medidor.passo(&mut u.meses, &esquerdo(86), 500, "2026-12");
        let l: Vec<_> = u.meses.iter().map(|m| (m.mes.as_str(), m.e)).collect();
        assert_eq!(l, [("2026-11", soma(1, 100)), ("2026-12", soma(2, 300))]);
    }

    fn mes(mes: &str, e: (u64, u64), d: (u64, u64)) -> Mes {
        Mes { mes: mes.into(), e: soma(e.0, e.1), d: soma(d.0, d.1) }
    }

    #[test]
    fn guarda_os_ultimos_24_meses() {
        let mut u = Uso { meses: ["2024-12", "2025-01", "2025-02"].map(|m| mes(m, (1, 1), (1, 1))).to_vec(), ..Default::default() };
        u.esquerdo(&[(90, 0), (89, 100), (88, 200)]);
        assert_eq!(u.meses.iter().map(|m| m.mes.as_str()).collect::<Vec<_>>(), ["2025-01", "2025-02", MES]);
    }

    const BOM: (u64, u64) = (50, 9000);

    #[test]
    fn pouco_dado_nao_mostra() {
        assert_eq!(resultado(&[], MES), None);
        for pouco in [(29, 9000), (50, 7199)] {
            assert_eq!(resultado(&[mes(MES, pouco, BOM)], MES), None);
            assert_eq!(resultado(&[mes(MES, BOM, pouco)], MES), None);
        }
        assert!(resultado(&[mes(MES, (30, 7200), (30, 7200))], MES).is_some());
    }

    #[test]
    fn agora_soma_tres_meses_e_arredonda_para_dez_minutos() {
        let meses = [mes("2026-09", (90, 900), (90, 900)), mes("2026-10", (10, 2400), (10, 2400)), mes("2026-11", (10, 2400), (10, 2520)), mes(MES, (10, 2400), (10, 2520))];
        let r = resultado(&meses, MES).unwrap();
        assert_eq!((r.e, r.d), (400, 410));
        assert_eq!(resultado(&meses, "2027-02"), None);
    }

    #[test]
    fn ritmo_so_e_diferente_a_partir_de_vinte_por_cento() {
        let ritmo = |e, d| resultado(&[mes(MES, (e, 36_000), (d, 36_000))], MES).unwrap().rapido;
        assert_eq!(ritmo(100, 100), None);
        assert_eq!(ritmo(119, 100), None);
        assert_eq!(ritmo(100, 119), None);
        assert_eq!(ritmo(120, 100), Some("e"));
        assert_eq!(ritmo(121, 100), Some("e"));
        assert_eq!(ritmo(100, 121), Some("d"));
    }

    #[test]
    fn compara_com_o_trio_mais_antigo_de_seis_meses_ou_mais() {
        let antigo = |meses: &[Mes]| resultado(meses, MES).unwrap().antes;
        let agora = mes(MES, BOM, BOM);
        assert_eq!(antigo(std::slice::from_ref(&agora)), None);
        assert_eq!(antigo(&[mes("2026-07", BOM, BOM), agora.clone()]), None, "só cinco meses");
        assert_eq!(antigo(&[mes("2026-06", BOM, BOM), agora.clone()]), Some(Antes { meses: 6, e: 300, d: 300 }));
        assert_eq!(antigo(&[mes("2026-01", (20, 3600), (20, 3600)), mes("2026-02", (20, 4200), (20, 4200)), mes("2026-05", (50, 12_000), (50, 12_000)), agora.clone()]), Some(Antes { meses: 10, e: 330, d: 330 }));
        assert_eq!(antigo(&[mes("2025-12", (20, 3600), BOM), agora]), None);
    }
}
