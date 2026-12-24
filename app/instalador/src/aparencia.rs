use serde_json::{json, Value};
use std::fs;
use std::path::PathBuf;

const TEMAS: [&str; 3] = ["dark", "light", ""];
const CORES: [&str; 5] = ["pessego", "gelo", "rosa", "aco", "windows"];
const FONES: [&str; 3] = ["Black", "White", "Apricot"];

pub struct Aparencia {
    pub idioma: &'static str,
    tema: &'static str,
    cor: &'static str,
    fone: &'static str,
}

fn arquivo() -> PathBuf {
    PathBuf::from(std::env::var_os("APPDATA").unwrap_or_default()).join("MeusBuds").join("config.json")
}

fn guardada() -> Option<Value> {
    serde_json::from_slice(&fs::read(arquivo()).ok()?).ok()
}

pub fn guarda_idioma(id: &str) -> std::io::Result<()> {
    let p = arquivo();
    let mut c = match guardada() {
        Some(Value::Object(c)) => c,
        _ if p.is_file() => return Ok(()),
        _ => Default::default(),
    };
    c.insert("idioma".into(), id.into());
    fs::create_dir_all(p.parent().unwrap_or(&p))?;
    let novo = p.with_extension("json.novo");
    fs::write(&novo, serde_json::to_vec_pretty(&c)?)?;
    fs::rename(novo, p)
}

fn escolhido(c: &Value, campo: &str, lista: &[&'static str]) -> Option<&'static str> {
    let v = c.get(campo)?.as_str()?;
    lista.iter().find(|x| **x == v).copied()
}

impl Aparencia {
    pub fn do_usuario() -> Self {
        Self::de(&guardada().unwrap_or_default())
    }

    fn de(c: &Value) -> Self {
        Self {
            idioma: escolhido(c, "idioma", &b4_idioma::IDIOMAS).unwrap_or_else(b4_windows::sistema::lingua_do_windows),
            tema: escolhido(c, "tema", &TEMAS).unwrap_or("dark"),
            cor: escolhido(c, "cor", &CORES).unwrap_or("pessego"),
            fone: escolhido(c, "cor_fone", &FONES).unwrap_or("Black"),
        }
    }

    pub fn visao(&self) -> Value {
        json!({
            "situacao": "conectado",
            "fone": { "sincronizado": true, "ajustes": { "modo": 1, "nivel_anc": 4, "volume_ambiente": 2, "nivel_adaptativo": 2 } },
            "config": { "tema": self.tema, "cor": self.cor, "cor_fone": self.fone },
        })
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn segue_as_escolhas_do_app_e_ignora_o_que_nao_conhece() {
        let a = Aparencia::de(&json!({ "idioma": "es", "tema": "light", "cor": "rosa", "cor_fone": "auto" }));
        assert_eq!((a.idioma, a.tema, a.cor, a.fone), ("es", "light", "rosa", "Black"));
        let b = Aparencia::de(&json!({ "tema": "<x>", "cor": 3 }));
        assert_eq!((b.tema, b.cor), ("dark", "pessego"));
        assert!(b4_idioma::IDIOMAS.contains(&b.idioma));
    }
}
