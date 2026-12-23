use super::{area, insiste};
use std::sync::atomic::{AtomicBool, AtomicU32, AtomicU64, Ordering::SeqCst};
use std::time::{Duration, SystemTime, UNIX_EPOCH};
use tauri::{AppHandle, Emitter, LogicalPosition, Manager, WebviewUrl, WebviewWindow, WebviewWindowBuilder, WindowEvent};

const LARGURA: f64 = 412.0;
const ALTURA: f64 = 520.0;
const DESCARTE: Duration = Duration::from_secs(90);

static FECHOU: AtomicU64 = AtomicU64::new(0);
static VEZ: AtomicU32 = AtomicU32::new(0);
static QUER: AtomicBool = AtomicBool::new(false);
static PRONTO: AtomicBool = AtomicBool::new(false);
static CRIANDO: AtomicBool = AtomicBool::new(false);

fn agora() -> u64 {
    SystemTime::now().duration_since(UNIX_EPOCH).map_or(0, |d| d.as_millis() as u64)
}

pub fn alterna(app: &AppHandle) {
    let aberto = app.get_webview_window("painel").is_some_and(|w| w.is_visible().unwrap_or(false));
    if aberto {
        return esconde(app);
    }
    if agora() - FECHOU.load(SeqCst) < 350 {
        return;
    }
    QUER.store(true, SeqCst);
    if PRONTO.load(SeqCst) {
        mostra(app);
    } else {
        prepara(app);
    }
}

pub fn pronta(app: &AppHandle) {
    PRONTO.store(true, SeqCst);
    if QUER.load(SeqCst) {
        mostra(app);
    }
}

fn lugar(app: &AppHandle) -> Option<LogicalPosition<f64>> {
    let (x, y, l, a) = area(app)?;
    Some(LogicalPosition::new(x + l - LARGURA, y + a - ALTURA))
}

fn mostra(app: &AppHandle) {
    let Some(w) = app.get_webview_window("painel") else { return };
    VEZ.fetch_add(1, SeqCst);
    if let Some(p) = lugar(app) {
        let _ = w.set_position(p);
    }
    let _ = app.emit_to("painel", "abriu", ());
    let _ = w.show();
    let _ = w.set_focus();
}

pub fn esconde(app: &AppHandle) {
    QUER.store(false, SeqCst);
    FECHOU.store(agora(), SeqCst);
    if let Some(w) = app.get_webview_window("painel") {
        let _ = w.hide();
        descarta_depois(app);
    }
}

fn descarta_depois(app: &AppHandle) {
    let vez = VEZ.fetch_add(1, SeqCst) + 1;
    let app = app.clone();
    std::thread::spawn(move || {
        std::thread::sleep(DESCARTE);
        if VEZ.load(SeqCst) == vez {
            PRONTO.store(false, SeqCst);
            if let Some(w) = app.get_webview_window("painel") {
                let _ = w.close();
            }
        }
    });
}

pub fn prepara(app: &AppHandle) {
    if app.get_webview_window("painel").is_some() || CRIANDO.swap(true, SeqCst) {
        return;
    }
    PRONTO.store(false, SeqCst);
    let app = app.clone();
    std::thread::spawn(move || {
        if let Some(p) = lugar(&app) {
            if let Some(w) = insiste("painel", || cria(&app, p)) {
                fecha_ao_sair(&app, &w);
            }
        }
        CRIANDO.store(false, SeqCst);
        if !QUER.load(SeqCst) {
            descarta_depois(&app);
        }
    });
}

fn cria(app: &AppHandle, p: LogicalPosition<f64>) -> tauri::Result<WebviewWindow> {
    WebviewWindowBuilder::new(app, "painel", WebviewUrl::App("painel.html".into()))
        .title(b4_idioma::tr("Painel rápido"))
        .inner_size(LARGURA, ALTURA)
        .position(p.x, p.y)
        .decorations(false)
        .transparent(true)
        .shadow(false)
        .resizable(false)
        .skip_taskbar(true)
        .always_on_top(true)
        .visible(false)
        .build()
}

fn fecha_ao_sair(app: &AppHandle, w: &WebviewWindow) {
    let app = app.clone();
    w.on_window_event(move |e| {
        if let WindowEvent::Focused(false) = e {
            if app.get_webview_window("painel").is_some_and(|w| w.is_visible().unwrap_or(false)) {
                esconde(&app);
            }
        }
    });
}
