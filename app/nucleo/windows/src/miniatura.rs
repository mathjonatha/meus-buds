use b4_idioma::tr;
use crate::desenho::{alturas, barras, medida, Cor, Folha, SIMBOLOS};
use crate::sistema::windows_claro;
use std::sync::Mutex;
use windows::core::{w, Result};
use windows::Win32::Foundation::{HWND, LPARAM, LRESULT, WPARAM};
use windows::Win32::Graphics::Gdi::{CreateBitmap, DeleteObject};
use windows::Win32::System::Com::{CoCreateInstance, CLSCTX_INPROC_SERVER};
use windows::Win32::UI::HiDpi::{GetDpiForWindow, GetSystemMetricsForDpi};
use windows::Win32::UI::Shell::*;
use windows::Win32::UI::WindowsAndMessaging::*;

const PRIMEIRO: u32 = 0x4200;
const ATUALIZA: u32 = WM_APP + 0x42;
const CLICOU: usize = 0x1800;
const APELIDO: usize = 0x4d42;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Botao {
    Anterior,
    Tocar,
    Proxima,
    Modo,
}

const BOTOES: [Botao; 4] = [Botao::Anterior, Botao::Tocar, Botao::Proxima, Botao::Modo];

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default)]
pub struct Estado {
    pub ligada: bool,
    pub musica: bool,
    pub tocando: bool,
    pub modo: Option<u8>,
}

struct Barra {
    hwnd: isize,
    criada: bool,
    mostrado: Option<Estado>,
}

type Clique = Box<dyn Fn(Botao) + Send>;

static ESTADO: Mutex<Estado> = Mutex::new(Estado { ligada: false, musica: false, tocando: false, modo: None });
static BARRA: Mutex<Barra> = Mutex::new(Barra { hwnd: 0, criada: false, mostrado: None });
static CLIQUE: Mutex<Option<Clique>> = Mutex::new(None);

pub fn instala(hwnd: isize, clique: impl Fn(Botao) + Send + 'static) {
    if let (Ok(mut b), Ok(mut c)) = (BARRA.lock(), CLIQUE.lock()) {
        *b = Barra { hwnd, criada: false, mostrado: None };
        *c = Some(Box::new(clique));
    }
    unsafe {
        let _ = SetWindowSubclass(HWND(hwnd as _), Some(ouve), APELIDO, 0);
    }
}

pub fn atualiza(e: Estado) {
    let mudou = ESTADO.lock().is_ok_and(|mut g| std::mem::replace(&mut *g, e) != e);
    let hwnd = BARRA.lock().map_or(0, |b| b.hwnd);
    if mudou && hwnd != 0 {
        unsafe {
            let _ = PostMessageW(Some(HWND(hwnd as _)), ATUALIZA, WPARAM(0), LPARAM(0));
        }
    }
}

unsafe extern "system" fn ouve(h: HWND, m: u32, a: WPARAM, b: LPARAM, _: usize, _: usize) -> LRESULT {
    match m {
        ATUALIZA => {
            let _ = desenha(h);
            return LRESULT(0);
        }
        WM_COMMAND if a.0 >> 16 & 0xFFFF == CLICOU => {
            let n = (a.0 as u32 & 0xFFFF).wrapping_sub(PRIMEIRO) as usize;
            if let (Some(b), Ok(c)) = (BOTOES.get(n), CLIQUE.lock()) {
                if let Some(c) = c.as_ref() {
                    c(*b);
                }
            }
            return LRESULT(0);
        }
        WM_SETTINGCHANGE => {
            if let Ok(mut b) = BARRA.lock() {
                b.mostrado = None;
            }
            let _ = PostMessageW(Some(h), ATUALIZA, WPARAM(0), LPARAM(0));
        }
        WM_NCDESTROY => {
            if let Ok(mut b) = BARRA.lock() {
                b.hwnd = 0;
            }
            let _ = RemoveWindowSubclass(h, Some(ouve), APELIDO);
        }
        _ if m == RegisterWindowMessageW(w!("TaskbarButtonCreated")) => {
            if let Ok(mut b) = BARRA.lock() {
                (b.criada, b.mostrado) = (false, None);
            }
            let r = DefSubclassProc(h, m, a, b);
            PRONTA.with(|p| p.set(true));
            let _ = desenha(h);
            return r;
        }
        _ => {}
    }
    DefSubclassProc(h, m, a, b)
}

thread_local! {
    static PRONTA: std::cell::Cell<bool> = const { std::cell::Cell::new(false) };
}

unsafe fn desenha(h: HWND) -> Result<()> {
    if !PRONTA.with(std::cell::Cell::get) {
        return Ok(());
    }
    let e = ESTADO.lock().map(|g| *g).unwrap_or_default();
    let criada = {
        let Ok(b) = BARRA.lock() else { return Ok(()) };
        if b.mostrado == Some(e) || !b.criada && !e.ligada {
            return Ok(());
        }
        b.criada
    };
    let barra: ITaskbarList3 = CoCreateInstance(&TaskbarList, None, CLSCTX_INPROC_SERVER)?;
    barra.HrInit()?;
    let lado = GetSystemMetricsForDpi(SM_CXSMICON, GetDpiForWindow(h));
    let icones = BOTOES.map(|b| icone(b, e, lado));
    let mut l: [THUMBBUTTON; 4] = Default::default();
    for (n, b) in BOTOES.into_iter().enumerate() {
        l[n] = THUMBBUTTON {
            dwMask: THB_FLAGS | THB_TOOLTIP | if icones[n].is_ok() { THB_ICON } else { THUMBBUTTONMASK(0) },
            iId: PRIMEIRO + n as u32,
            hIcon: *icones[n].as_ref().unwrap_or(&HICON::default()),
            dwFlags: jeito(b, e),
            ..Default::default()
        };
        for (d, o) in l[n].szTip.iter_mut().zip(dica(b, e).encode_utf16()) {
            *d = o;
        }
    }
    let r = if criada { barra.ThumbBarUpdateButtons(h, &l) } else { barra.ThumbBarAddButtons(h, &l) };
    for i in icones.into_iter().flatten() {
        let _ = DestroyIcon(i);
    }
    r?;
    if let Ok(mut b) = BARRA.lock() {
        (b.criada, b.mostrado) = (true, Some(e));
    }
    Ok(())
}

fn jeito(b: Botao, e: Estado) -> THUMBBUTTONFLAGS {
    let pode = if b == Botao::Modo { e.modo.is_some() } else { e.musica };
    if !e.ligada {
        THBF_HIDDEN
    } else if pode {
        THBF_ENABLED
    } else {
        THBF_DISABLED
    }
}

fn dica(b: Botao, e: Estado) -> &'static str {
    match (b, e.modo) {
        (Botao::Anterior, _) => tr("Faixa anterior"),
        (Botao::Tocar, _) if e.tocando => tr("Pausar"),
        (Botao::Tocar, _) => tr("Tocar"),
        (Botao::Proxima, _) => tr("Próxima faixa"),
        (Botao::Modo, None) => tr("Fone desconectado"),
        (Botao::Modo, Some(1)) => tr("ANC ligado. Mudar para ambiente"),
        (Botao::Modo, Some(2)) => tr("Som ambiente. Mudar para adaptativo"),
        (Botao::Modo, Some(3)) => tr("Adaptativo. Desligar"),
        (Botao::Modo, Some(_)) => tr("Ruído desligado. Ligar ANC"),
    }
}

fn icone(b: Botao, e: Estado, lado: i32) -> Result<HICON> {
    let f = Folha::nova(lado, lado)?;
    let cor = if windows_claro() { Cor(0.1, 0.1, 0.1, 1.0) } else { Cor(1.0, 1.0, 1.0, 1.0) };
    let simbolo = match b {
        Botao::Anterior => "\u{E892}",
        Botao::Tocar if e.tocando => "\u{E769}",
        Botao::Tocar => "\u{E768}",
        Botao::Proxima => "\u{E893}",
        Botao::Modo => "",
    };
    let l = lado as f32;
    let texto = f.texto(simbolo, SIMBOLOS, l * 0.9, 400)?;
    f.pinta(|f| {
        if b == Botao::Modo {
            return barras(f, l * 0.05, l * 0.05, l * 0.9, alturas(e.modo.unwrap_or(0)), cor);
        }
        let (x, y) = medida(&texto);
        f.escreve(&texto, (l - x) / 2.0, (l - y) / 2.0, cor);
    })?;
    vira_icone(&f)
}

fn vira_icone(f: &Folha) -> Result<HICON> {
    let retos: Vec<u32> = f.pixels().iter().map(|p| solta(*p)).collect();
    unsafe {
        let cor = CreateBitmap(f.largura, f.altura, 1, 32, Some(retos.as_ptr().cast()));
        let mascara = CreateBitmap(f.largura, f.altura, 1, 1, None);
        let i = CreateIconIndirect(&ICONINFO { fIcon: true.into(), hbmMask: mascara, hbmColor: cor, ..Default::default() });
        let _ = DeleteObject(cor.into());
        let _ = DeleteObject(mascara.into());
        i
    }
}

fn solta(p: u32) -> u32 {
    let a = p >> 24;
    if a == 0 {
        return 0;
    }
    let c = |d: u32| ((p >> d & 0xFF) * 255 / a).min(255) << d;
    a << 24 | c(16) | c(8) | c(0)
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn cor_solta_do_alfa() {
        assert_eq!(solta(0x8040_4040) >> 24, 0x80);
        assert_eq!(solta(0x8040_4040) & 0xFF, 0x7F);
        assert_eq!(solta(0), 0);
    }

    #[test]
    fn sem_fone_ou_sem_musica_fica_apagado() {
        let e = Estado { ligada: true, musica: false, tocando: false, modo: None };
        assert_eq!(jeito(Botao::Modo, e), THBF_DISABLED);
        assert_eq!(jeito(Botao::Tocar, Estado { musica: true, ..e }), THBF_ENABLED);
        assert_eq!(jeito(Botao::Tocar, Estado { ligada: false, ..e }), THBF_HIDDEN);
    }

    #[test]
    fn dicas_cabem() {
        for modo in [None, Some(0), Some(1), Some(2), Some(3)] {
            for b in BOTOES {
                assert!(dica(b, Estado { modo, ..Default::default() }).encode_utf16().count() < 260);
            }
        }
    }

    #[test]
    fn icones_saem_desenhados() {
        for b in BOTOES {
            assert!(icone(b, Estado { modo: Some(1), ..Default::default() }, 16).is_ok());
        }
    }
}
