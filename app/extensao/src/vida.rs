use std::sync::atomic::{AtomicUsize, Ordering::SeqCst};
use std::time::{Duration, Instant};

static EM_USO: AtomicUsize = AtomicUsize::new(0);
const SEM_NINGUEM: Duration = Duration::from_secs(20);
const PASSO: Duration = Duration::from_millis(700);

pub struct Uso;

impl Uso {
    pub fn novo() -> Self {
        EM_USO.fetch_add(1, SeqCst);
        Self
    }
}

impl Drop for Uso {
    fn drop(&mut self) {
        EM_USO.fetch_sub(1, SeqCst);
    }
}

pub fn enquanto_houver_uso(mut passo: impl FnMut()) {
    let mut ultimo = Instant::now();
    while ultimo.elapsed() < SEM_NINGUEM {
        std::thread::sleep(PASSO);
        if EM_USO.load(SeqCst) > 0 {
            ultimo = Instant::now();
        }
        passo();
    }
}
