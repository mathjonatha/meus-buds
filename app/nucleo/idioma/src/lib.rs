use std::collections::HashMap;
use std::fmt::Display;
use std::sync::atomic::{AtomicU8, Ordering};
use std::sync::LazyLock;

pub const IDIOMAS: [&str; 3] = ["pt", "en", "es"];
type Frases = HashMap<&'static str, &'static str>;

fn le(texto: &'static str) -> Frases {
    let m: HashMap<String, String> = serde_json::from_str(texto).unwrap_or_default();
    m.into_iter().map(|(k, v)| (&*k.leak(), &*v.leak())).collect()
}

static INGLES: LazyLock<Frases> = LazyLock::new(|| le(include_str!("../../../ui/idiomas/en.json")));
static ESPANHOL: LazyLock<Frases> = LazyLock::new(|| le(include_str!("../../../ui/idiomas/es.json")));
static ATUAL: AtomicU8 = AtomicU8::new(0);

pub fn define(id: &str) {
    let n = IDIOMAS.iter().position(|i| *i == id).unwrap_or(0);
    ATUAL.store(n as u8, Ordering::Relaxed);
}

pub fn atual() -> &'static str {
    IDIOMAS[usize::from(ATUAL.load(Ordering::Relaxed))]
}

pub const fn marca(frase: &'static str) -> &'static str {
    frase
}

pub fn tr(frase: &'static str) -> &'static str {
    match ATUAL.load(Ordering::Relaxed) {
        1 => INGLES.get(frase),
        2 => ESPANHOL.get(frase),
        _ => None,
    }
    .copied()
    .unwrap_or(frase)
}

pub fn com(frase: &str, partes: &[&dyn Display]) -> String {
    partes.iter().enumerate().fold(frase.into(), |s: String, (i, p)| s.replace(&format!("{{{i}}}"), &p.to_string()))
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn troca_de_idioma_e_volta() {
        define("en");
        assert_eq!(tr("Desligado"), "Off");
        define("es");
        assert_eq!(com(tr("{0} de {1}"), &[&2, &5]), "2 de 5");
        define("xx");
        assert_eq!(tr("Desligado"), "Desligado");
        assert_eq!(tr("frase que não existe"), "frase que não existe");
    }
}
