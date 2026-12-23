use crate::desenho::{alturas, area, barras, medida, mistura, Cor, Folha, LETRA, SIMBOLOS};
use std::sync::mpsc::{channel, Receiver, RecvTimeoutError, Sender};
use std::sync::Mutex;
use std::time::{Duration, Instant};
use windows::core::{w, Result};
use windows::Win32::Foundation::{COLORREF, HWND, LPARAM, LRESULT, POINT, RECT, SIZE, WPARAM};
use windows::Win32::Graphics::Gdi::{
    GetMonitorInfoW, MonitorFromPoint, AC_SRC_ALPHA, AC_SRC_OVER, BLENDFUNCTION, MONITORINFO, MONITOR_DEFAULTTOPRIMARY,
};
use windows::Win32::System::LibraryLoader::GetModuleHandleW;
use windows::Win32::UI::HiDpi::{GetDpiForMonitor, MDT_EFFECTIVE_DPI};
use windows::Win32::UI::WindowsAndMessaging::*;

const ENTRA: f32 = 0.22;
const FICA: f32 = 1.7;
const SAI: f32 = 0.2;
const TROCA: f32 = 0.38;
const FOLGA: f32 = 22.0;
const ALTO: f32 = 60.0;
const LADO: f32 = 26.0;
const DO_CHAO: f32 = 78.0;

#[derive(Debug, Clone)]
pub struct Cores {
    pub fundo: String,
    pub fio: String,
    pub tinta: String,
    pub apagado: String,
    pub destaque: String,
    pub alerta: String,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Desenho {
    Modo { antes: u8, modo: u8 },
    Microfone { mudo: bool },
}

impl Desenho {
    fn comeco(self) -> [f32; 5] {
        alturas(if let Self::Modo { antes, .. } = self { antes } else { 0 })
    }
    fn fim(self) -> [f32; 5] {
        alturas(if let Self::Modo { modo, .. } = self { modo } else { 0 })
    }
}

#[derive(Debug, Clone)]
pub struct Letreiro {
    pub titulo: String,
    pub detalhe: String,
    pub desenho: Desenho,
    pub cores: Cores,
}

static ABERTO: Mutex<Option<Sender<Letreiro>>> = Mutex::new(None);

pub fn mostra(l: Letreiro) {
    let Ok(mut aberto) = ABERTO.lock() else { return };
    let l = match aberto.as_ref().map(|tx| tx.send(l.clone())) {
        Some(Ok(())) => return,
        _ => l,
    };
    let (tx, rx) = channel();
    let _ = tx.send(l);
    *aberto = Some(tx);
    std::thread::spawn(move || {
        let _ = Janela::abre().map(|j| j.vive(&rx));
    });
}

struct Janela {
    hwnd: HWND,
    escala: f32,
    chao: POINT,
    calma: bool,
}

unsafe extern "system" fn mensagem(h: HWND, m: u32, a: WPARAM, b: LPARAM) -> LRESULT {
    DefWindowProcW(h, m, a, b)
}

fn sai(t: f32) -> f32 {
    1.0 - (1.0 - t.clamp(0.0, 1.0)).powi(3)
}

impl Janela {
    fn abre() -> Result<Self> {
        unsafe {
            let modulo = GetModuleHandleW(None)?;
            let nome = w!("MeusBudsLetreiro");
            RegisterClassW(&WNDCLASSW { lpfnWndProc: Some(mensagem), hInstance: modulo.into(), lpszClassName: nome, ..Default::default() });
            let hwnd = CreateWindowExW(
                WS_EX_LAYERED | WS_EX_TRANSPARENT | WS_EX_TOPMOST | WS_EX_TOOLWINDOW | WS_EX_NOACTIVATE,
                nome, w!("Meus Buds"), WS_POPUP, 0, 0, 0, 0, None, None, Some(modulo.into()), None,
            )?;
            let mut rato = POINT::default();
            let _ = GetCursorPos(&mut rato);
            let tela = MonitorFromPoint(rato, MONITOR_DEFAULTTOPRIMARY);
            let mut info = MONITORINFO { cbSize: size_of::<MONITORINFO>() as u32, ..Default::default() };
            let _ = GetMonitorInfoW(tela, &mut info);
            let (mut x, mut y) = (96, 96);
            let _ = GetDpiForMonitor(tela, MDT_EFFECTIVE_DPI, &mut x, &mut y);
            let RECT { left, right, bottom, .. } = info.rcWork;
            let mut anima = windows::core::BOOL(1);
            let _ = SystemParametersInfoW(SPI_GETCLIENTAREAANIMATION, 0, Some((&raw mut anima).cast()), SYSTEM_PARAMETERS_INFO_UPDATE_FLAGS(0));
            Ok(Self { hwnd, escala: x as f32 / 96.0, chao: POINT { x: (left + right) / 2, y: bottom }, calma: !anima.as_bool() })
        }
    }

    fn vive(self, rx: &Receiver<Letreiro>) {
        let Ok(mut atual) = rx.recv() else { return };
        let nasceu = Instant::now();
        let mut trocou = nasceu;
        let mut de = atual.desenho.comeco();
        let mut folha = self.folha(&atual);
        loop {
            unsafe {
                let mut m = MSG::default();
                while PeekMessageW(&mut m, None, 0, 0, PM_REMOVE).as_bool() {
                    DispatchMessageW(&m);
                }
            }
            let (vida, troca) = (nasceu.elapsed().as_secs_f32(), trocou.elapsed().as_secs_f32());
            let fim = troca - FICA.max(ENTRA);
            if fim >= SAI {
                let Ok(mut aberto) = ABERTO.lock() else { break };
                if let Ok(novo) = rx.try_recv() {
                    drop(aberto);
                    (de, atual, trocou) = (atual.desenho.fim(), novo, Instant::now());
                    folha = self.folha(&atual);
                    continue;
                }
                *aberto = None;
                break;
            }
            let entrada = if self.calma { 1.0 } else { sai(vida / ENTRA) };
            let saida = if fim > 0.0 { 1.0 - fim / SAI } else { 1.0 };
            let giro = if self.calma { 1.0 } else { sai(troca / TROCA) };
            if let Ok(f) = &folha {
                self.pinta(f, &atual, mistura(de, atual.desenho.fim(), giro), entrada, saida);
            }
            let parado = vida > ENTRA && troca > TROCA && fim < 0.0;
            let espera = if parado { Duration::from_secs_f32((-fim).max(0.005)) } else { Duration::from_millis(14) };
            match rx.recv_timeout(espera) {
                Ok(novo) => {
                    de = mistura(de, atual.desenho.fim(), giro);
                    (atual, trocou) = (novo, Instant::now());
                    folha = self.folha(&atual);
                }
                Err(RecvTimeoutError::Timeout) => {}
                Err(RecvTimeoutError::Disconnected) => break,
            }
        }
        unsafe {
            let _ = DestroyWindow(self.hwnd);
        }
    }

    fn folha(&self, l: &Letreiro) -> Result<Folha> {
        let regua = Folha::nova(1, 1)?;
        let titulo = medida(&regua.texto(&l.titulo, LETRA, 15.0 * self.escala, 600)?).0;
        let detalhe = medida(&regua.texto(&l.detalhe, LETRA, 12.5 * self.escala, 400)?).0;
        let largura = titulo.max(detalhe) + (20.0 + LADO + 16.0 + 26.0 + FOLGA * 2.0) * self.escala;
        Folha::nova(largura.max(210.0 * self.escala).ceil() as i32, ((ALTO + FOLGA * 2.0) * self.escala).ceil() as i32)
    }

    fn pinta(&self, f: &Folha, l: &Letreiro, h: [f32; 5], entrada: f32, saida: f32) {
        let e = self.escala;
        let (largo, alto) = (f.largura as f32 - FOLGA * 2.0 * e, ALTO * e);
        let (x, y) = (FOLGA * e, FOLGA * e);
        let raio = alto / 2.0;
        let c = &l.cores;
        let ok = f.pinta(|f| {
            for n in (1..=8).rev() {
                let d = n as f32 * 2.0 * e;
                f.cheia(area(x - d, y - d + 5.0 * e, largo + d * 2.0, alto + d * 2.0), raio + d, Cor(0.0, 0.0, 0.0, 0.022));
            }
            f.cheia(area(x, y, largo, alto), raio, Cor::de(&c.fundo));
            f.borda(area(x + 0.5, y + 0.5, largo - 1.0, alto - 1.0), raio, 1.0, Cor::de(&c.fio));
            let cor = Cor::de(match l.desenho {
                Desenho::Microfone { mudo: true } => &c.alerta,
                Desenho::Modo { modo: 0, .. } => &c.apagado,
                _ => &c.destaque,
            });
            match l.desenho {
                Desenho::Modo { .. } => barras(f, x + 20.0 * e, y + (alto - LADO * e) / 2.0, LADO * e, h, cor),
                Desenho::Microfone { mudo } => {
                    if let Ok(t) = f.texto(if mudo { "\u{F781}" } else { "\u{E720}" }, SIMBOLOS, LADO * e, 400) {
                        let (l, a) = medida(&t);
                        f.escreve(&t, x + (20.0 + LADO / 2.0) * e - l / 2.0, y + (alto - a) / 2.0, cor);
                    }
                }
            }
            let tx = x + (20.0 + LADO + 16.0) * e;
            let textos = (f.texto(&l.titulo, LETRA, 15.0 * e, 600), f.texto(&l.detalhe, LETRA, 12.5 * e, 400));
            if let (Ok(t), Ok(d)) = textos {
                let (at, ad) = (medida(&t).1, if l.detalhe.is_empty() { 0.0 } else { medida(&d).1 });
                let ty = y + (alto - at - ad) / 2.0;
                f.escreve(&t, tx, ty, Cor::de(&c.tinta));
                f.escreve(&d, tx, ty + at, Cor::de(&c.apagado));
            }
        });
        if ok.is_err() {
            return;
        }
        let topo = self.chao.y as f32 - (DO_CHAO + ALTO + FOLGA) * e + (1.0 - entrada) * 16.0 * e;
        let mistura = BLENDFUNCTION {
            BlendOp: AC_SRC_OVER as u8,
            SourceConstantAlpha: (entrada * saida * 255.0) as u8,
            AlphaFormat: AC_SRC_ALPHA as u8,
            ..Default::default()
        };
        unsafe {
            let _ = UpdateLayeredWindow(
                self.hwnd, None, Some(&POINT { x: self.chao.x - f.largura / 2, y: topo as i32 }), Some(&SIZE { cx: f.largura, cy: f.altura }),
                Some(f.dc), Some(&POINT::default()), COLORREF(0), Some(&mistura), ULW_ALPHA,
            );
            let _ = ShowWindow(self.hwnd, SW_SHOWNOACTIVATE);
        }
    }
}
