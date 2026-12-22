use tauri::{AppHandle, Emitter, Manager, WebviewUrl, WebviewWindowBuilder};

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
    let app = app.clone();
    std::thread::spawn(move || {
        let r = WebviewWindowBuilder::new(&app, "principal", WebviewUrl::App("index.html".into()))
            .title(crate::NOME)
            .initialization_script(format!("window.telaInicial={tela:?}"))
            .inner_size(1080.0, 730.0)
            .min_inner_size(480.0, 560.0)
            .center()
            .decorations(false)
            .shadow(true)
            .visible(false)
            .build();
        match r {
            Ok(w) => crate::integracao::miniatura::instala(&app, &w),
            Err(e) => crate::diario::escreve(&format!("janela principal: {e}")),
        }
    });
}
