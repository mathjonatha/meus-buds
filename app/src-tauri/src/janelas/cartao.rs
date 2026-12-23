use super::area;
use std::sync::atomic::{AtomicBool, AtomicU32, Ordering};
use std::time::Duration;
use tauri::{AppHandle, LogicalPosition, Manager, WebviewUrl, WebviewWindowBuilder};

const LARGURA: f64 = 440.0;
const ALTURA: f64 = 400.0;
const DESCARTE: Duration = Duration::from_secs(45);
const TENTATIVAS: u32 = 5;
const ESPERA: Duration = Duration::from_millis(200);
static VEZ: AtomicU32 = AtomicU32::new(0);
static CRIANDO: AtomicBool = AtomicBool::new(false);

fn lugar(app: &AppHandle, posicao: &str) -> Option<LogicalPosition<f64>> {
    let (x, y, l, a) = area(app)?;
    let h = if posicao.ends_with("esquerda") {
        x
    } else if posicao.ends_with("centro") {
        x + (l - LARGURA) / 2.0
    } else {
        x + l - LARGURA
    };
    let v = if posicao.starts_with("cima") { y } else { y + a - ALTURA };
    Some(LogicalPosition::new(h, v))
}

pub fn mostra(app: &AppHandle, posicao: &str) {
    VEZ.fetch_add(1, Ordering::SeqCst);
    let Some(p) = lugar(app, posicao) else { return };
    if let Some(w) = app.get_webview_window("cartao") {
        let _ = w.set_position(p);
        let _ = w.show();
        return;
    }
    if CRIANDO.swap(true, Ordering::SeqCst) {
        return;
    }
    let app = app.clone();
    std::thread::spawn(move || {
        for vez in 1..=TENTATIVAS {
            match cria(&app, p) {
                Ok(()) => break,
                Err(e) if vez == TENTATIVAS => crate::diario::escreve(&format!("cartão: {e}")),
                Err(_) => std::thread::sleep(ESPERA),
            }
        }
        CRIANDO.store(false, Ordering::SeqCst);
    });
}

fn cria(app: &AppHandle, p: LogicalPosition<f64>) -> tauri::Result<()> {
    WebviewWindowBuilder::new(app, "cartao", WebviewUrl::App("cartao.html".into()))
        .title(b4_idioma::tr("Aviso do fone"))
        .inner_size(LARGURA, ALTURA)
        .position(p.x, p.y)
        .decorations(false)
        .transparent(true)
        .shadow(false)
        .resizable(false)
        .skip_taskbar(true)
        .always_on_top(true)
        .focused(false)
        .focusable(false)
        .visible(false)
        .build()
        .map(drop)
}

pub fn esconde(app: &AppHandle) {
    let Some(w) = app.get_webview_window("cartao") else { return };
    let _ = w.hide();
    let vez = VEZ.load(Ordering::SeqCst);
    std::thread::spawn(move || {
        std::thread::sleep(DESCARTE);
        if VEZ.load(Ordering::SeqCst) == vez {
            let _ = w.close();
        }
    });
}
