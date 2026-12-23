use super::Motor;
use serde::Serialize;
use std::time::{Duration, Instant, SystemTime, UNIX_EPOCH};

const ATRASO: Duration = Duration::from_secs(60);

#[derive(Debug, Clone, Copy, Serialize)]
pub struct Marcada {
    pub minutos: u64,
    pub fim: u64,
    #[serde(skip)]
    ate: Instant,
}

#[derive(Debug, PartialEq)]
pub enum Fim {
    Pausar,
    Tarde,
}

#[derive(Default)]
pub struct Pausa {
    pub marcada: Option<Marcada>,
}

impl Pausa {
    pub fn escolhe(&mut self, minutos: &str, agora: Instant, relogio: SystemTime) -> bool {
        let minutos = match minutos {
            "0" => 0,
            "15" => 15,
            "30" => 30,
            "60" => 60,
            _ => return false,
        };
        let dura = Duration::from_secs(minutos * 60);
        let fim = (relogio + dura).duration_since(UNIX_EPOCH).map_or(0, |t| t.as_secs());
        self.marcada = (minutos > 0).then(|| Marcada { minutos, fim, ate: agora + dura });
        true
    }

    pub fn passo(&mut self, agora: Instant) -> Option<Fim> {
        let atraso = agora.checked_duration_since(self.marcada?.ate)?;
        self.marcada = None;
        Some(if atraso > ATRASO { Fim::Tarde } else { Fim::Pausar })
    }
}

impl Motor {
    pub(super) fn marca_pausa(&mut self, minutos: &str) {
        if self.pausa.escolhe(minutos, Instant::now(), SystemTime::now()) {
            self.mudou = true;
        }
    }

    pub(super) fn tique_pausa(&mut self, agora: Instant) {
        let Some(fim) = self.pausa.passo(agora) else { return };
        let feito = match fim {
            Fim::Pausar => format!("{} pausados", self.midia.as_ref().map_or(0, |m| m.pausa_tudo())),
            Fim::Tarde => "atrasou, cancelada".into(),
        };
        crate::diario::escreve(&format!("pausa por tempo: {feito}"));
        self.mudou = true;
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    fn pausa_de(minutos: &str) -> (Pausa, impl Fn(u64) -> Instant) {
        let t0 = Instant::now();
        let mut p = Pausa::default();
        assert!(p.escolhe(minutos, t0, UNIX_EPOCH));
        (p, move |n| t0 + Duration::from_secs(n))
    }

    #[test]
    fn pausa_uma_vez_na_hora() {
        let (mut p, s) = pausa_de("15");
        assert_eq!(p.passo(s(0)), None);
        assert_eq!(p.passo(s(899)), None, "ainda não");
        assert_eq!(p.passo(s(900)), Some(Fim::Pausar));
        assert!(p.marcada.is_none());
        assert_eq!(p.passo(s(901)), None, "só uma vez");
    }

    #[test]
    fn atraso_de_quem_dormiu_cancela_sem_pausar() {
        let (mut p, s) = pausa_de("15");
        assert_eq!(p.passo(s(960)), Some(Fim::Pausar), "60 s ainda vale");
        let (mut p, s) = pausa_de("15");
        assert_eq!(p.passo(s(961)), Some(Fim::Tarde));
        assert!(p.marcada.is_none());
        assert_eq!(p.passo(s(962)), None);
    }

    #[test]
    fn escolher_de_novo_recomeca() {
        let (mut p, s) = pausa_de("30");
        assert!(p.escolhe("15", s(1000), UNIX_EPOCH + Duration::from_secs(5000)));
        let m = p.marcada.unwrap();
        assert_eq!((m.minutos, m.fim), (15, 5900));
        assert_eq!(p.passo(s(1800)), None, "a de antes não vale mais");
        assert_eq!(p.passo(s(1900)), Some(Fim::Pausar));
    }

    #[test]
    fn desligar_cancela() {
        let (mut p, s) = pausa_de("60");
        assert!(p.escolhe("0", s(10), UNIX_EPOCH));
        assert!(p.marcada.is_none());
        assert_eq!(p.passo(s(3600)), None);
    }

    #[test]
    fn outro_valor_nao_muda_nada() {
        let (mut p, s) = pausa_de("30");
        for v in ["", "1", "45", "+15", "015", "-15", "abc"] {
            assert!(!p.escolhe(v, s(10), UNIX_EPOCH), "{v}");
        }
        assert_eq!(p.marcada.map(|m| m.minutos), Some(30));
        assert_eq!(p.passo(s(1800)), Some(Fim::Pausar));
    }
}
