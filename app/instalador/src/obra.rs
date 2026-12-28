use crate::{aparencia, carga, registro};
use std::io::ErrorKind;
use std::sync::atomic::{AtomicU8, Ordering::SeqCst};
use std::sync::{Condvar, Mutex};

#[derive(Clone, Copy, Debug, Default, PartialEq)]
pub enum Fase {
    #[default]
    Parada,
    Andando,
    Pronta,
    Falhou,
    Presa,
}

#[derive(Default)]
pub struct Obra {
    fase: Mutex<Fase>,
    mudou: Condvar,
    porcento: AtomicU8,
}

impl Obra {
    pub fn fase(&self) -> Fase {
        *self.fase.lock().unwrap_or_else(|e| e.into_inner())
    }

    pub fn porcento(&self) -> u8 {
        self.porcento.load(SeqCst)
    }

    fn comeca(&self) -> bool {
        let mut f = self.fase.lock().unwrap_or_else(|e| e.into_inner());
        let livre = matches!(*f, Fase::Parada | Fase::Falhou | Fase::Presa);
        if livre {
            *f = Fase::Andando;
            self.porcento.store(0, SeqCst);
        }
        livre
    }

    fn termina(&self, como: Fase) {
        *self.fase.lock().unwrap_or_else(|e| e.into_inner()) = como;
        self.mudou.notify_all();
    }

    pub fn espera(&self) -> Fase {
        let f = self.fase.lock().unwrap_or_else(|e| e.into_inner());
        let f = self.mudou.wait_while(f, |f| *f == Fase::Andando).unwrap_or_else(|e| e.into_inner());
        *f
    }

    pub fn faz(&self, atualiza: bool, volta: &[String], idioma: impl Fn() -> Option<&'static str>, avisa: impl Fn(u8)) {
        if !self.comeca() {
            return;
        }
        registro::anota("começou a instalar");
        let r = carga::instala(atualiza, |n| {
            if self.porcento.swap(n, SeqCst) != n {
                avisa(n);
            }
        });
        registro::anota(&format!("terminou: {r:?}"));
        if r.is_ok() {
            if let Some(id) = idioma() {
                let _ = aparencia::guarda_idioma(id);
            }
            if atualiza {
                registro::anota(if carga::abre_o_app(volta) { "abriu o app" } else { "não achou o app" });
            }
        }
        self.termina(match r {
            Ok(()) => Fase::Pronta,
            Err(e) if e.kind() == ErrorKind::ResourceBusy => Fase::Presa,
            Err(_) => Fase::Falhou,
        });
    }
}

#[cfg(test)]
mod testes {
    use super::*;
    use std::sync::Arc;
    use std::time::Duration;

    #[test]
    fn quem_chega_depois_espera_o_mesmo_resultado_e_a_falha_deixa_repetir() {
        let o = Arc::new(Obra::default());
        assert!(o.comeca());
        assert!(!o.comeca(), "uma de cada vez");
        let outra = o.clone();
        let t = std::thread::spawn(move || outra.espera());
        std::thread::sleep(Duration::from_millis(40));
        o.termina(Fase::Presa);
        assert_eq!(t.join().unwrap(), Fase::Presa);
        assert!(o.comeca(), "depois da falha pode repetir");
        o.termina(Fase::Pronta);
        assert_eq!(o.espera(), Fase::Pronta);
        assert!(!o.comeca(), "pronta não repete");
    }
}
