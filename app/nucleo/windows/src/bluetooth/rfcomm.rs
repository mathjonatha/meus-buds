use b4_protocolo::Canal;
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::{Arc, Once};
use windows::core::GUID;
use windows::Win32::Devices::Bluetooth::{AF_BTH, BTHPROTO_RFCOMM, SOCKADDR_BTH};
use windows::Win32::Networking::WinSock::*;

pub const CANAL_OCUPADO: i32 = 10048;

pub enum Chegada {
    Dados(Vec<u8>),
    Caiu,
}

pub(super) fn prepara() {
    static INICIO: Once = Once::new();
    INICIO.call_once(|| unsafe {
        let mut d = WSADATA::default();
        WSAStartup(0x0202, &mut d);
    });
}

struct Soquete(SOCKET);

impl Drop for Soquete {
    fn drop(&mut self) {
        unsafe {
            closesocket(self.0);
        }
    }
}

pub struct Ligacao {
    soquete: Arc<Soquete>,
    encerra: Arc<AtomicBool>,
}

impl Ligacao {
    pub fn abre(endereco: u64, canal: Canal, porta: Option<u32>, chegada: impl Fn(Chegada) + Send + 'static) -> Result<Self, i32> {
        prepara();
        unsafe {
            let s = socket(i32::from(AF_BTH), SOCK_STREAM, BTHPROTO_RFCOMM as i32).map_err(|_| WSAGetLastError().0)?;
            let s = Soquete(s);
            let ms = 1500u32.to_ne_bytes();
            setsockopt(s.0, SOL_SOCKET, SO_RCVTIMEO, Some(&ms));
            setsockopt(s.0, SOL_SOCKET, SO_SNDTIMEO, Some(&ms));
            let servico = if porta.is_some() { GUID::zeroed() } else { GUID::from_u128(canal.uuid()) };
            let a = SOCKADDR_BTH { addressFamily: AF_BTH, btAddr: endereco, serviceClassId: servico, port: porta.unwrap_or(0) };
            if connect(s.0, (&raw const a).cast(), size_of::<SOCKADDR_BTH>() as i32) != 0 {
                return Err(WSAGetLastError().0);
            }
            let soquete = Arc::new(s);
            let encerra = Arc::new(AtomicBool::new(false));
            let (s2, e2) = (soquete.clone(), encerra.clone());
            std::thread::spawn(move || le(&s2, &e2, chegada));
            Ok(Self { soquete, encerra })
        }
    }

    pub fn envia(&self, mut b: &[u8]) -> bool {
        while !b.is_empty() {
            let n = unsafe { send(self.soquete.0, b, SEND_RECV_FLAGS(0)) };
            if n <= 0 {
                return false;
            }
            b = &b[n as usize..];
        }
        true
    }
}

impl Drop for Ligacao {
    fn drop(&mut self) {
        self.encerra.store(true, Ordering::SeqCst);
        unsafe {
            shutdown(self.soquete.0, SD_BOTH);
        }
    }
}

fn le(s: &Soquete, encerra: &AtomicBool, chegada: impl Fn(Chegada)) {
    let mut b = [0u8; 2048];
    while !encerra.load(Ordering::SeqCst) {
        let n = unsafe { recv(s.0, &mut b, SEND_RECV_FLAGS(0)) };
        if n > 0 {
            chegada(Chegada::Dados(b[..n as usize].to_vec()));
        } else if n == 0 || unsafe { WSAGetLastError() } != WSAETIMEDOUT {
            break;
        }
    }
    if !encerra.load(Ordering::SeqCst) {
        chegada(Chegada::Caiu);
    }
}
