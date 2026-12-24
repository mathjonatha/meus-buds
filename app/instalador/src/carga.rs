use crate::andamento::Andamento;
use b4_windows::sistema::{pasta_do_app, rascunho_do_instalador};
use std::io::{Error, ErrorKind, Result};
use std::path::PathBuf;
use std::process::{Child, Command};
use std::time::Duration;
use std::{fs, thread};

const CARGA: &[u8] = include_bytes!(concat!(env!("OUT_DIR"), "/carga.exe"));
const PROGRAMA: &str = "instala.exe";
const PASSO: Duration = Duration::from_millis(60);

fn tamanho() -> u64 {
    env!("TAMANHO").parse().unwrap_or(1)
}

fn prepara() -> Result<PathBuf> {
    #[cfg(debug_assertions)]
    if let Some(p) = std::env::var_os("CARGA_DE_TESTE") {
        return Ok(p.into());
    }
    if CARGA.is_empty() {
        return Err(Error::new(ErrorKind::NotFound, "sem carga"));
    }
    let pasta = rascunho_do_instalador();
    fs::create_dir_all(&pasta)?;
    let p = pasta.join(PROGRAMA);
    fs::write(&p, CARGA)?;
    Ok(p)
}

fn resultado(mut filho: Child, mut a_cada: impl FnMut()) -> Result<()> {
    let fim = loop {
        if let Some(s) = filho.try_wait()? {
            break s;
        }
        a_cada();
        thread::sleep(PASSO);
    };
    if fim.success() { Ok(()) } else { Err(Error::other(format!("terminou com {:?}", fim.code()))) }
}

pub fn instala(atualiza: bool, mut avisa: impl FnMut(u8)) -> Result<()> {
    let p = prepara()?;
    let mut a = Andamento::novo(&pasta_do_app(), tamanho());
    let mut c = Command::new(p);
    c.arg("/S");
    if atualiza {
        c.arg("/UPDATE");
    }
    let r = resultado(c.spawn()?, || avisa(a.porcento()));
    if r.is_ok() {
        avisa(100);
    }
    r
}

pub fn repassa(args: &[String]) -> i32 {
    let codigo = prepara().and_then(|p| Command::new(p).args(args).status()).ok().and_then(|s| s.code()).unwrap_or(1);
    limpa();
    codigo
}

pub fn abre_o_app(args: &[String]) -> bool {
    let exe = pasta_do_app().join("meus-buds.exe");
    exe.is_file() && Command::new(exe).args(args).spawn().is_ok()
}

pub fn limpa() {
    let _ = fs::remove_file(rascunho_do_instalador().join(PROGRAMA));
    let _ = fs::remove_dir_all(rascunho_do_instalador());
}
