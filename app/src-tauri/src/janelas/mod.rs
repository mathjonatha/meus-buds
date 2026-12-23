pub mod cartao;
pub mod painel;
pub mod principal;

use crate::{encerra, Central};
use tauri::{AppHandle, Manager, WebviewWindow};

pub fn fecha(app: &AppHandle, w: &WebviewWindow) {
    if w.label() == "cartao" {
        return cartao::esconde(app);
    }
    if w.label() == "painel" {
        return painel::esconde(app);
    }
    let _ = w.close();
    let sai = app.state::<Central>().visao.lock().is_ok_and(|v| v.as_ref().is_some_and(|v| !v.config.fechar_para_bandeja));
    if w.label() == "principal" && sai {
        encerra(app);
    }
}

pub fn fecha_auxiliares(app: &AppHandle) {
    for nome in ["cartao", "painel"] {
        if let Some(w) = app.get_webview_window(nome) {
            let _ = w.close();
        }
    }
}

fn area(app: &AppHandle) -> Option<(f64, f64, f64, f64)> {
    let m = app.primary_monitor().ok()??;
    let (a, e) = (m.work_area(), m.scale_factor());
    Some((f64::from(a.position.x) / e, f64::from(a.position.y) / e, f64::from(a.size.width) / e, f64::from(a.size.height) / e))
}
