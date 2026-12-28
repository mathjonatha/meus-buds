use crate::andamento::Andamento;
use b4_windows::sistema::{pasta_do_app, rascunho_do_instalador, versao_do_programa};
use std::ffi::c_void;
use std::io::{Error, ErrorKind, Result};
use std::path::PathBuf;
use std::process::{Child, Command};
use std::ptr::null;
use std::time::Duration;
use std::{fs, thread};

const RECURSO: *const u16 = 77 as _;
const DADOS: *const u16 = 10 as _;
const PROGRAMA: &str = "instala.exe";
const PASSO: Duration = Duration::from_millis(60);

#[link(name = "kernel32")]
extern "system" {
    fn FindResourceW(modulo: *const c_void, nome: *const u16, tipo: *const u16) -> *const c_void;
    fn LoadResource(modulo: *const c_void, recurso: *const c_void) -> *const c_void;
    fn LockResource(dados: *const c_void) -> *const u8;
    fn SizeofResource(modulo: *const c_void, recurso: *const c_void) -> u32;
}

fn carga() -> Option<&'static [u8]> {
    unsafe {
        let r = FindResourceW(null(), RECURSO, DADOS);
        if r.is_null() {
            return None;
        }
        let (p, n) = (LockResource(LoadResource(null(), r)), SizeofResource(null(), r));
        (!p.is_null() && n > 0).then(|| std::slice::from_raw_parts(p, n as usize))
    }
}

fn tamanho() -> u64 {
    env!("TAMANHO").parse().unwrap_or(1)
}

fn prepara() -> Result<PathBuf> {
    #[cfg(debug_assertions)]
    if let Some(p) = std::env::var_os("CARGA_DE_TESTE") {
        return Ok(p.into());
    }
    let carga = carga().ok_or_else(|| Error::new(ErrorKind::NotFound, "sem carga"))?;
    let pasta = rascunho_do_instalador();
    fs::create_dir_all(&pasta)?;
    let p = pasta.join(PROGRAMA);
    fs::write(&p, carga)?;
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

fn a_minha() -> [u32; 3] {
    let mut partes = env!("CARGO_PKG_VERSION").split(['.', '-']).map(|n| n.parse().unwrap_or(0));
    [(); 3].map(|()| partes.next().unwrap_or(0))
}

fn confere() -> Result<()> {
    #[cfg(debug_assertions)]
    if std::env::var_os("CARGA_DE_TESTE").is_some() {
        return Ok(());
    }
    compara(pasta_do_app().join("meus-buds.exe").is_file(), versao_do_programa(&pasta_do_app().join("meus-buds.exe")))
}

fn compara(existe: bool, ficou: Option<[u32; 3]>) -> Result<()> {
    if !existe {
        return Err(Error::new(ErrorKind::NotFound, "sem programa"));
    }
    match ficou {
        Some(v) if v != a_minha() => Err(Error::new(ErrorKind::ResourceBusy, format!("ficou a versão {v:?}"))),
        _ => Ok(()),
    }
}

pub fn instala(atualiza: bool, mut avisa: impl FnMut(u8)) -> Result<()> {
    let p = prepara()?;
    let mut a = Andamento::novo(&pasta_do_app(), tamanho());
    let mut c = Command::new(p);
    c.arg("/S");
    if atualiza {
        c.arg("/UPDATE");
    }
    let r = resultado(c.spawn()?, || avisa(a.porcento())).and_then(|()| confere());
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

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn so_vale_se_a_versao_nova_ficou_no_lugar() {
        let [a, b, c] = a_minha();
        assert!(compara(true, Some([a, b, c])).is_ok());
        assert_eq!(compara(true, Some([a, b, c + 1])).unwrap_err().kind(), ErrorKind::ResourceBusy);
        assert_eq!(compara(false, None).unwrap_err().kind(), ErrorKind::NotFound);
        assert!(compara(true, None).is_ok(), "sem conseguir ler, não acusa falha");
    }
}
