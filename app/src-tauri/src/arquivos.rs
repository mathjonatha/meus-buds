use serde::{de::DeserializeOwned, Serialize};
use std::fs;
use std::path::PathBuf;

#[cfg(test)]
pub fn pasta() -> PathBuf {
    std::env::temp_dir().join(format!("meus-buds-testes-{}", std::process::id()))
}

#[cfg(not(test))]
pub fn pasta() -> PathBuf {
    let base = std::env::var_os("APPDATA").map_or_else(std::env::temp_dir, PathBuf::from);
    base.join("MeusBuds")
}

#[cfg(test)]
pub fn pasta_local() -> PathBuf {
    pasta().join("local")
}

#[cfg(not(test))]
pub fn pasta_local() -> PathBuf {
    std::env::var_os("LOCALAPPDATA").map_or_else(std::env::temp_dir, PathBuf::from).join("MeusBuds")
}

pub fn existe(nome: &str) -> bool {
    pasta().join(nome).is_file()
}

pub fn le<T: DeserializeOwned>(nome: &str) -> Option<T> {
    serde_json::from_slice(&fs::read(pasta().join(nome)).ok()?).ok()
}

pub fn apaga(nome: &str) {
    let _ = fs::remove_file(pasta().join(nome));
}

pub fn copia(de: &str, para: &str) {
    let _ = fs::copy(pasta().join(de), pasta().join(para));
}

pub fn grava<T: Serialize>(nome: &str, v: &T) {
    let p = pasta();
    let f = || -> std::io::Result<()> {
        fs::create_dir_all(&p)?;
        let t = p.join(format!("{nome}.novo"));
        fs::write(&t, serde_json::to_vec_pretty(v)?)?;
        fs::rename(t, p.join(nome))
    };
    if let Err(e) = f() {
        crate::diario::escreve(&format!("não gravou {nome}: {e}"));
    }
}
