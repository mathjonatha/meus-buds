use super::insiste;
use std::sync::atomic::{AtomicBool, Ordering::SeqCst};
use tauri::{AppHandle, Emitter, Manager, WebviewUrl, WebviewWindow, WebviewWindowBuilder};

static CRIANDO: AtomicBool = AtomicBool::new(false);

pub fn aberta(app: &AppHandle) -> bool {
    app.get_webview_window("principal").is_some_and(|w| w.is_visible().unwrap_or(false))
}

pub fn abre(app: &AppHandle) {
    abre_em(app, "inicio");
}

pub fn abre_em(app: &AppHandle, tela: &'static str) {
    if let Some(w) = app.get_webview_window("principal") {
        let _ = w.unminimize();
        let _ = w.show();
        let _ = w.set_focus();
        if tela != "inicio" {
            let _ = app.emit_to("principal", "ir", tela);
        }
        return;
    }
    if CRIANDO.swap(true, SeqCst) {
        return;
    }
    let app = app.clone();
    std::thread::spawn(move || {
        if let Some(w) = insiste("janela principal", || cria(&app, tela)) {
            crate::integracao::miniatura::instala(&app, &w);
        }
        CRIANDO.store(false, SeqCst);
    });
}

fn cria(app: &AppHandle, tela: &str) -> tauri::Result<WebviewWindow> {
    WebviewWindowBuilder::new(app, "principal", WebviewUrl::App("index.html".into()))
        .title(crate::NOME)
        .initialization_script(format!("window.telaInicial={tela:?}"))
        .inner_size(1080.0, 730.0)
        .min_inner_size(480.0, 560.0)
        .center()
        .decorations(false)
        .shadow(true)
        .visible(false)
        .build()
}
