mod fila;
mod fluxo;
mod microfones;

pub use microfones::{microfones, Microfone};

use std::sync::atomic::{AtomicBool, AtomicU32, Ordering::Relaxed};
use std::sync::Arc;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Fim {
    SemFone,
    SemMicrofone,
    SemPermissao,
    Falhou(i32),
}

#[derive(Default)]
struct Controle {
    para: AtomicBool,
    volume: AtomicU32,
}

pub struct Escuta(Arc<Controle>);

impl Escuta {
    pub fn comeca(microfone: String, endereco: u64, volume: u32, fim: impl FnOnce(Fim) + Send + 'static) -> Self {
        let c = Arc::new(Controle { para: AtomicBool::new(false), volume: AtomicU32::new(volume) });
        let dela = c.clone();
        std::thread::spawn(move || {
            crate::inicia_com();
            if let Err(motivo) = fluxo::roda(&microfone, endereco, &dela) {
                fim(motivo);
            }
        });
        Self(c)
    }

    pub fn volume(&self, porcento: u32) {
        self.0.volume.store(porcento, Relaxed);
    }
}

impl Drop for Escuta {
    fn drop(&mut self) {
        self.0.para.store(true, Relaxed);
    }
}
