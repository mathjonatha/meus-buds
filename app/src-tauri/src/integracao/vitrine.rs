use crate::arquivos;
use crate::motor::Visao;
use serde::Serialize;
use std::sync::Mutex;

const ARQUIVO: &str = "estado.json";

#[derive(Debug, Clone, PartialEq, Serialize)]
struct Vitrine {
    programa: String,
    processo: u32,
    idioma: String,
    paleta: bool,
    widget: bool,
    conectado: bool,
    modo: u8,
    nivel: String,
    bateria_e: Option<u8>,
    bateria_d: Option<u8>,
    bateria_estojo: Option<u8>,
    aqui: bool,
    tocando: Option<String>,
    perfil: Option<String>,
    perfis: Vec<String>,
}

static ULTIMA: Mutex<Option<Vitrine>> = Mutex::new(None);

pub fn atualiza(v: &Visao) {
    let f = &v.fone;
    let nova = Vitrine {
        programa: std::env::current_exe().map(|p| p.display().to_string()).unwrap_or_default(),
        processo: std::process::id(),
        idioma: b4_idioma::atual().into(),
        paleta: v.config.paleta,
        widget: v.config.widget,
        conectado: f.sincronizado,
        modo: f.ajustes.modo,
        nivel: super::letreiro::textos(&f.ajustes).1,
        bateria_e: f.bateria_e,
        bateria_d: f.bateria_d,
        bateria_estojo: f.bateria_estojo,
        aqui: f.multiponto.is_none_or(|m| m.aqui),
        tocando: v.tocando.as_ref().filter(|t| t.tocando).map(|t| t.titulo.clone()),
        perfil: v.perfil.clone(),
        perfis: v.config.perfis.iter().map(|p| p.nome.clone()).collect(),
    };
    let Ok(mut g) = ULTIMA.lock() else { return };
    if g.as_ref() != Some(&nova) {
        arquivos::grava(ARQUIVO, &nova);
        *g = Some(nova);
    }
}
