use std::fs::{File, OpenOptions};
use std::io::{BufRead, BufReader, Error, ErrorKind, Result, Write};
use std::os::windows::io::FromRawHandle;
use std::time::{Duration, Instant};
use windows::core::{w, HSTRING};
use windows::Win32::Foundation::{CloseHandle, GetLastError, LocalFree, ERROR_PIPE_CONNECTED, HANDLE, HLOCAL};
use windows::Win32::Security::Authorization::{ConvertStringSecurityDescriptorToSecurityDescriptorW, SDDL_REVISION_1};
use windows::Win32::Security::{PSECURITY_DESCRIPTOR, SECURITY_ATTRIBUTES};
use windows::Win32::Storage::FileSystem::{FILE_FLAGS_AND_ATTRIBUTES, FILE_FLAG_FIRST_PIPE_INSTANCE, PIPE_ACCESS_DUPLEX};
use windows::Win32::System::Pipes::{ConnectNamedPipe, CreateNamedPipeW, PIPE_READMODE_BYTE, PIPE_REJECT_REMOTE_CLIENTS, PIPE_TYPE_BYTE, PIPE_UNLIMITED_INSTANCES, PIPE_WAIT};

const OCUPADO: i32 = 231;
const FALTA: Duration = Duration::from_millis(150);
const LINHA_MAXIMA: usize = 1024 * 1024;

struct Dono(PSECURITY_DESCRIPTOR);

unsafe impl Send for Dono {}

impl Dono {
    fn novo() -> Option<Self> {
        let mut d = PSECURITY_DESCRIPTOR::default();
        unsafe { ConvertStringSecurityDescriptorToSecurityDescriptorW(w!("D:P(A;;GA;;;OW)(A;;GA;;;SY)"), SDDL_REVISION_1, &mut d, None).ok()? };
        Some(Self(d))
    }
}

impl Drop for Dono {
    fn drop(&mut self) {
        unsafe { LocalFree(Some(HLOCAL(self.0 .0))) };
    }
}

pub fn endereco(nome: &str) -> String {
    let usuario: String = std::env::var("USERNAME").unwrap_or_default().chars().filter(|c| c.is_alphanumeric()).collect();
    format!(r"\\.\pipe\{nome}-{usuario}")
}

fn cria(caminho: &str, primeiro: bool, dono: &Dono) -> Option<HANDLE> {
    let s = SECURITY_ATTRIBUTES { nLength: size_of::<SECURITY_ATTRIBUTES>() as u32, lpSecurityDescriptor: dono.0 .0, bInheritHandle: false.into() };
    let abre = PIPE_ACCESS_DUPLEX | if primeiro { FILE_FLAG_FIRST_PIPE_INSTANCE } else { FILE_FLAGS_AND_ATTRIBUTES(0) };
    let jeito = PIPE_TYPE_BYTE | PIPE_READMODE_BYTE | PIPE_WAIT | PIPE_REJECT_REMOTE_CLIENTS;
    let h = unsafe { CreateNamedPipeW(&HSTRING::from(caminho), abre, jeito, PIPE_UNLIMITED_INSTANCES, 65_536, 65_536, 0, Some(&s)) };
    (!h.is_invalid()).then_some(h)
}

pub fn atende(caminho: String, responde: impl Fn(&str) -> String + Send + Sync + Clone + 'static) -> bool {
    let Some(dono) = Dono::novo() else { return false };
    let Some(primeiro) = cria(&caminho, true, &dono) else { return false };
    let primeiro = primeiro.0 as usize;
    std::thread::spawn(move || {
        let mut h = HANDLE(primeiro as *mut _);
        loop {
            let entrou = unsafe { ConnectNamedPipe(h, None).is_ok() || GetLastError() == ERROR_PIPE_CONNECTED };
            if entrou {
                let (f, responde) = (unsafe { File::from_raw_handle(h.0) }, responde.clone());
                std::thread::spawn(move || conversa(f, responde));
            } else {
                let _ = unsafe { CloseHandle(h) };
            }
            h = loop {
                match cria(&caminho, false, &dono) {
                    Some(h) => break h,
                    None => std::thread::sleep(FALTA),
                }
            };
        }
    });
    true
}

fn conversa(f: File, responde: impl Fn(&str) -> String) {
    let Ok(mut escreve) = f.try_clone() else { return };
    let mut le = BufReader::new(f);
    let mut linha = String::new();
    while le.read_line(&mut linha).is_ok_and(|n| n > 0 && n <= LINHA_MAXIMA) {
        let r = responde(linha.trim());
        if escreve.write_all(r.as_bytes()).and_then(|()| escreve.write_all(b"\n")).is_err() {
            return;
        }
        linha.clear();
    }
}

pub struct Ponta {
    le: BufReader<File>,
    escreve: File,
}

impl Ponta {
    pub fn liga(caminho: &str, espera: Duration) -> Result<Self> {
        let ate = Instant::now() + espera;
        loop {
            match OpenOptions::new().read(true).write(true).open(caminho) {
                Ok(f) => return Ok(Self { escreve: f.try_clone()?, le: BufReader::new(f) }),
                Err(e) if Instant::now() >= ate => return Err(e),
                Err(e) if e.kind() == ErrorKind::NotFound || e.raw_os_error() == Some(OCUPADO) => std::thread::sleep(FALTA),
                Err(e) => return Err(e),
            }
        }
    }

    pub fn pede(&mut self, linha: &str) -> Result<String> {
        self.escreve.write_all(linha.as_bytes())?;
        self.escreve.write_all(b"\n")?;
        let mut r = String::new();
        match self.le.read_line(&mut r)? {
            0 => Err(Error::from(ErrorKind::UnexpectedEof)),
            _ => Ok(r.trim_end().into()),
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn varios_ao_mesmo_tempo_e_um_dono_so() {
        let c = endereco(&format!("MeusBudsTeste{}", std::process::id()));
        assert!(atende(c.clone(), |l| format!("eco {l}")));
        assert!(!atende(c.clone(), |_| String::new()), "outro programa não toma o lugar");
        let mut pontas: Vec<_> = (0..4).map(|_| Ponta::liga(&c, Duration::from_secs(3)).unwrap()).collect();
        for (i, p) in pontas.iter_mut().enumerate() {
            assert_eq!(p.pede(&format!("ação {i}")).unwrap(), format!("eco ação {i}"));
            assert_eq!(p.pede("de novo").unwrap(), "eco de novo");
        }
    }

    #[test]
    fn sem_ninguem_do_outro_lado_desiste() {
        assert!(Ponta::liga(&endereco("MeusBudsNinguem"), Duration::from_millis(200)).is_err());
    }
}
