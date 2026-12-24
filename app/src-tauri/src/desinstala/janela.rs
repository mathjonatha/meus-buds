use super::remocao;
use crate::config::Config;
use b4_windows::sistema::rascunho_do_instalador;
use serde_json::{json, Value};
use std::sync::atomic::{AtomicBool, Ordering::SeqCst};
use tauri::{AppHandle, Emitter, Manager, RunEvent, State, WebviewUrl, WebviewWindow, WebviewWindowBuilder};

struct Estado {
    visao: Value,
    removendo: AtomicBool,
}

#[tauri::command]
fn visao(e: State<Estado>) -> Value {
    e.visao.clone()
}

#[tauri::command]
fn idioma() -> &'static str {
    b4_idioma::atual()
}

#[tauri::command]
fn cor_do_windows(escuro: bool) -> Option<String> {
    b4_windows::sistema::cor_do_windows(escuro)
}

#[tauri::command(async)]
fn desinstalar(app: AppHandle, w: WebviewWindow, e: State<Estado>, preferencias: bool) -> bool {
    if e.removendo.swap(true, SeqCst) {
        return false;
    }
    let r = remocao::remove(preferencias, |n| drop(app.emit("progresso", n)));
    e.removendo.store(false, SeqCst);
    if !w.is_visible().unwrap_or(true) {
        app.exit(0);
    }
    r.is_ok()
}

#[tauri::command]
fn janela(app: AppHandle, w: WebviewWindow, e: State<Estado>, acao: &str) {
    match acao {
        "pronta" => {
            let _ = w.show();
            let _ = w.set_focus();
        }
        "fechar" if e.removendo.load(SeqCst) => drop(w.hide()),
        "fechar" => app.exit(0),
        _ => {}
    }
}

fn retrato(c: &Config) -> Value {
    json!({
        "situacao": "conectado",
        "fone": { "sincronizado": true, "ajustes": { "modo": 1, "nivel_anc": 4, "volume_ambiente": 2, "nivel_adaptativo": 2 } },
        "config": { "tema": c.tema, "cor": c.cor, "cor_fone": c.cor_fone },
    })
}

pub fn roda(config: &Config) -> tauri::Result<()> {
    let app = tauri::Builder::default()
        .manage(Estado { visao: retrato(config), removendo: AtomicBool::default() })
        .invoke_handler(tauri::generate_handler![visao, idioma, cor_do_windows, desinstalar, janela])
        .setup(|app| {
            WebviewWindowBuilder::new(app, "desinstalador", WebviewUrl::App("desinstalador.html".into()))
                .title("Meus Buds")
                .inner_size(440.0, 520.0)
                .resizable(false)
                .maximizable(false)
                .center()
                .decorations(false)
                .shadow(true)
                .visible(false)
                .data_directory(rascunho_do_instalador().join("tela"))
                .build()?;
            Ok(())
        })
        .build(crate::contexto())?;
    app.run_return(|app, ev| {
        if let RunEvent::ExitRequested { code: None, api, .. } = ev {
            if app.state::<Estado>().removendo.load(SeqCst) {
                api.prevent_exit();
            }
        }
    });
    Ok(())
}
