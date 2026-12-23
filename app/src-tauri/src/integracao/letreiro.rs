use b4_idioma::{com, tr};
use crate::config::Config;
use b4_protocolo::Ajustes;
use b4_windows::letreiro::{self, Cores, Desenho, Letreiro};
use b4_windows::sistema::{cor_do_windows, em_primeiro_plano, nao_incomodar, windows_claro};

fn destaque(cor: &str, claro: bool) -> String {
    let (c, e) = match cor {
        "gelo" => ("#1f6f8b", "#a5dbee"),
        "rosa" => ("#ab3a62", "#f7a8c2"),
        "aco" => ("#2b3032", "#e4e8e9"),
        "windows" => return cor_do_windows(!claro).unwrap_or_else(|| "#888888".into()),
        _ => ("#b4552a", "#f4ad88"),
    };
    if claro { c } else { e }.into()
}

pub fn cores(c: &Config) -> Cores {
    let claro = match c.tema.as_str() {
        "light" => true,
        "dark" => false,
        _ => windows_claro(),
    };
    let [fundo, fio, tinta, apagado, alerta] =
        if claro { ["#ffffff", "#d3d8d9", "#16191a", "#596063", "#b3261e"] } else { ["#1f2224", "#2c3032", "#f1f3f3", "#9ba3a6", "#ff8a75"] }.map(String::from);
    Cores { fundo, fio, tinta, apagado, destaque: destaque(&c.cor, claro), alerta }
}

pub fn textos(a: &Ajustes) -> (&'static str, String) {
    let de_cinco = |nome: &str, n: u8| com(nome, &[&(n + 1)]);
    match a.modo {
        1 => ("ANC", de_cinco(tr("Intensidade {0} de 5"), a.nivel_anc)),
        2 => (tr("Som ambiente"), de_cinco(tr("Volume {0} de 5"), a.volume_ambiente)),
        3 => (tr("Adaptativo"), a.nivel_adaptativo.map_or(String::new(), |n| de_cinco(tr("Resposta {0} de 5"), n))),
        _ => (tr("Desligado"), tr("Sem controle de ruído").into()),
    }
}

pub fn mostra(antes: u8, a: &Ajustes, c: &Config) {
    if nao_incomodar() || em_primeiro_plano().as_deref() == Some("meus-buds.exe") {
        return;
    }
    let (titulo, detalhe) = textos(a);
    letreiro::mostra(Letreiro { titulo: titulo.into(), detalhe, desenho: Desenho::Modo { antes, modo: a.modo }, cores: cores(c) });
}

pub fn mostra_microfone(mudo: bool, c: &Config) {
    if em_primeiro_plano().as_deref() == Some("meus-buds.exe") {
        return;
    }
    let (titulo, detalhe) = if mudo { (tr("Microfone silenciado"), tr("Ninguém ouve você")) } else { (tr("Microfone ligado"), tr("Já podem ouvir você")) };
    letreiro::mostra(Letreiro { titulo: titulo.into(), detalhe: detalhe.into(), desenho: Desenho::Microfone { mudo }, cores: cores(c) });
}
