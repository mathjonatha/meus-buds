pub mod cerebro;
pub mod conteudo;
pub mod conversa;
mod ferramentas;
pub mod gravacao;
pub mod janela;
pub mod gancho;
pub mod ligacao;
pub mod ponte;
mod protocolo;
pub mod transcricao;

pub use ferramentas::{para_sugerir, sugestao};

use b4_idioma::marca;
use serde::{Deserialize, Serialize};
use serde_json::{Map, Value};
use std::sync::LazyLock;

pub const PRONTOS: [[i8; 9]; 6] = [
    [0; 9],
    [7, 6, 4, 2, 0, 0, 0, 0, 0],
    [1, 1, 0, -1, -2, -2, -3, -3, -3],
    [5, 3, 0, -2, -1, 1, 3, 5, 4],
    [-2, -2, -1, 1, 3, 5, 5, 3, 2],
    [-1, -1, 0, 0, 1, 3, 5, 7, 7],
];

#[derive(Debug, Clone, Copy, Serialize)]
pub struct Categoria {
    pub id: &'static str,
    pub nome: &'static str,
    pub curva: [i8; 9],
}

const fn c(id: &'static str, nome: &'static str, curva: [i8; 9]) -> Categoria {
    Categoria { id, nome, curva }
}

pub const CATEGORIAS: [Categoria; 10] = [
    c("rock", marca("Rock e metal"), [3, 4, 2, 0, -1, 1, 3, 4, 3]),
    c("eletronica", marca("Eletrônica"), [5, 4, 1, 0, -1, 0, 2, 3, 3]),
    c("urbana", marca("Funk, rap e hip hop"), [5, 5, 2, 0, -1, 1, 1, 2, 2]),
    c("pop", marca("Pop"), [2, 2, 0, 0, 1, 2, 2, 2, 2]),
    c("brasileira", marca("Sertanejo, samba e MPB"), [1, 2, 1, 0, 1, 2, 2, 1, 1]),
    c("classica", marca("Clássica"), [0, 0, 0, 0, 0, 0, 1, 1, 1]),
    c("jazz", marca("Jazz e blues"), [1, 1, 1, 0, 0, 1, 1, 1, 1]),
    c("filme", marca("Filme e série"), [3, 2, 0, 0, 2, 3, 2, 1, 0]),
    c("voz", marca("Podcast e aula"), [-3, -2, 0, 2, 3, 3, 2, 0, -1]),
    c("jogo", marca("Jogo"), [2, 1, 0, 0, 1, 3, 4, 2, 1]),
];

pub fn categoria(id: &str) -> Option<&'static Categoria> {
    CATEGORIAS.iter().find(|c| c.id == id)
}

#[derive(Debug, Clone, Copy, Serialize)]
pub struct Estilo {
    pub id: &'static str,
    pub nome: &'static str,
    pub curva: [i8; 9],
}

const fn e(id: &'static str, nome: &'static str, curva: [i8; 9]) -> Estilo {
    Estilo { id, nome, curva }
}

pub const ESTILOS: [Estilo; 18] = [
    e("buds3-pro", "Galaxy Buds3 Pro", [-1, -1, -1, -1, -1, 3, -1, -1, 0]),
    e("buds-fe", "Galaxy Buds FE", [-1, -1, 1, 1, -2, 1, -2, -2, 0]),
    e("sony-xm5", "Sony WF-1000XM5", [-3, 0, 1, 1, -2, 1, -1, -2, -1]),
    e("sony-xm6", "Sony WF-1000XM6", [-4, -1, 0, 2, -2, 1, 0, -2, 0]),
    e("sony-linkbuds-s", "Sony LinkBuds S", [-3, 0, 1, 1, -1, 0, -2, -4, -1]),
    e("bose-ultra-2", "Bose QuietComfort Ultra 2", [2, -1, -3, -1, -2, 4, 0, 1, 0]),
    e("bose-ultra", "Bose QuietComfort Ultra", [0, -2, -2, -1, -4, 6, 0, 1, -1]),
    e("beats-pro-2", "Powerbeats Pro 2", [-3, -3, -2, -1, -1, 3, 0, -4, -2]),
    e("bw-pi8", "Bowers & Wilkins Pi8", [-2, 2, 4, 2, -3, 1, -1, -1, 2]),
    e("pixel-pro-2", "Pixel Buds Pro 2", [-5, -3, -1, -1, -1, 2, -1, -1, -1]),
    e("nothing-ear", "Nothing Ear", [-4, -3, 0, 1, -2, 1, 0, -3, 0]),
    e("nothing-ear-3", "Nothing Ear (3)", [1, 0, -2, 0, -3, 3, 0, -4, 1]),
    e("oneplus-4", "OnePlus Buds 4", [3, 1, 2, 1, -2, 0, 0, -2, 1]),
    e("momentum-4", "Sennheiser Momentum 4", [-3, -1, 1, 1, -1, 1, -6, -3, 1]),
    e("momentum-5", "Sennheiser Momentum 5", [-4, -1, 0, 2, -1, -1, -5, -2, 2]),
    e("ie-200", "Sennheiser IE 200", [-4, -2, 0, 0, -1, 1, -3, -1, 2]),
    e("dusk", "Moondrop x Crinacle Dusk", [-4, -2, 0, 0, -1, 1, 0, -2, 2]),
    e("zero-red", "Truthear Zero: Red", [-3, -2, 0, 0, -2, 1, 1, -2, 0]),
];

pub static CATALOGO: LazyLock<Value> = LazyLock::new(|| serde_json::from_str(include_str!("catalogo.json")).expect("catalogo.json"));

pub fn texto(nome: &str) -> &'static str {
    CATALOGO["textos"][nome].as_str().unwrap_or_default()
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Sugestao {
    pub texto: String,
    #[serde(default)]
    pub ajustes: Map<String, Value>,
    #[serde(default)]
    pub preferencias: Map<String, Value>,
}

#[derive(Debug, Clone)]
pub enum Ordem {
    Ajustar(Map<String, Value>),
    Configurar(Map<String, Value>),
    Agir(String),
    Classificar { categoria: String, genero: String },
    Falar(String),
    Sugerir(Sugestao),
    Desfazer,
}

pub fn acao_livre(a: &str) -> bool {
    let nome = a.split(':').next().unwrap_or("");
    CATALOGO["acoes"].get(nome).is_some()
}

pub fn preferencia_livre(chave: &str, v: &Value) -> Result<(), String> {
    if CATALOGO["preferencias"].get(chave).is_none() {
        let motivo = CATALOGO["fora"][chave].as_str().unwrap_or(texto("chave_desconhecida"));
        return Err(format!("{chave}: {motivo}"));
    }
    if chave == "ambiente_sons" && !crate::motor::sons_validos(v) {
        return Err(format!("{chave}: {}", CATALOGO["preferencias"][chave].as_str().unwrap_or_default()));
    }
    let acoes: Vec<&str> = match chave {
        "segurar_e" | "segurar_d" | "gesto_sim" | "gesto_nao" | "bixby_acao" => v.as_str().into_iter().collect(),
        "atalhos" => v.as_object().map(|o| o.keys().map(String::as_str).collect()).unwrap_or_default(),
        _ => Vec::new(),
    };
    let da_pessoa = |a: &str| CATALOGO["com_microfone"].as_array().is_some_and(|l| l.iter().any(|x| x == a));
    match acoes.iter().find(|a| !acao_livre(a) && !da_pessoa(a)) {
        Some(a) => Err(format!("{a}: {}", texto("acao_proibida"))),
        None => Ok(()),
    }
}

#[cfg(test)]
mod testes {
    use super::*;
    use crate::config::Config;
    use b4_protocolo::Ajustes;
    use serde_json::json;

    fn faltam(todos: Vec<String>, grupos: &[&str]) -> Vec<String> {
        todos.into_iter().filter(|k| grupos.iter().all(|g| CATALOGO[*g].get(k).is_none())).collect()
    }

    fn chaves(v: Value) -> Vec<String> {
        v.as_object().unwrap().keys().cloned().collect()
    }

    #[test]
    fn todo_ajuste_do_fone_esta_no_mcp() {
        assert_eq!(faltam(chaves(json!(Ajustes::default())), &["ajustes", "fora"]), [""; 0], "inclua em ia/catalogo.json");
    }

    #[test]
    fn toda_preferencia_esta_no_mcp() {
        assert_eq!(faltam(chaves(json!(Config::default())), &["preferencias", "fora"]), [""; 0], "inclua em ia/catalogo.json");
    }

    #[test]
    fn toda_acao_esta_no_mcp() {
        let fonte = include_str!("../motor/acoes.rs");
        let casos = fonte.lines().filter(|l| l.starts_with("            \"") && l.contains("=>"));
        let nomes = casos.flat_map(|l| l.split("=>").next().unwrap_or("").split('"').skip(1).step_by(2).map(String::from).collect::<Vec<_>>());
        let nomes: Vec<_> = nomes.filter(|n| !n.is_empty()).collect();
        assert!(nomes.len() > 25);
        assert_eq!(faltam(nomes, &["acoes", "fora"]), [""; 0], "inclua em ia/catalogo.json");
    }

    #[test]
    fn o_catalogo_nao_promete_o_que_nao_existe() {
        let (a, c) = (json!(Ajustes::default()), json!(Config::default()));
        for k in chaves(CATALOGO["ajustes"].clone()) {
            assert!(a.get(&k).is_some(), "{k}");
        }
        for k in chaves(CATALOGO["preferencias"].clone()) {
            assert!(c.get(&k).is_some(), "{k}");
        }
    }

    #[test]
    fn a_ia_nao_abre_programas_nem_se_liga_sozinha() {
        for a in ["abrir:calc.exe", "teclas:Win+R", "pareamento", "sair", "atualizar", "esquecer_movimentos", ""] {
            assert!(!acao_livre(a), "{a}");
            assert!(preferencia_livre("segurar_e", &json!(a)).is_err(), "{a}");
        }
        assert!(acao_livre("modo:1") && preferencia_livre("segurar_e", &json!("modo:1")).is_ok());
        assert!(!acao_livre("microfone") && !acao_livre("conversar") && preferencia_livre("segurar_e", &json!("microfone")).is_ok());
        assert!(preferencia_livre("atalhos", &json!({"abrir:C:\\a.exe": "Ctrl+Alt+A"})).is_err());
        for k in ["ia_ativa", "ia_cerebro", "atualizar_sozinho", "dono", "inventada"] {
            assert!(preferencia_livre(k, &json!(true)).is_err(), "{k}");
        }
    }

    #[test]
    fn curvas_cabem_no_fone_e_nao_se_repetem() {
        let todas = CATEGORIAS.iter().map(|c| (c.id, c.curva)).chain(ESTILOS.iter().map(|e| (e.id, e.curva)));
        let mut ids = std::collections::BTreeSet::new();
        for (id, curva) in todas {
            assert!(ids.insert(id) && curva.iter().all(|b| (-6..=6).contains(b)), "{id}");
        }
    }
}
