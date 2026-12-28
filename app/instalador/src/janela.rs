use crate::obra::Fase;
use crate::{carga, registro, Estado};
use serde_json::{json, Value};
use std::sync::atomic::Ordering::SeqCst;
use tauri::{AppHandle, Emitter, Manager, RunEvent, State, WebviewUrl, WebviewWindow, WebviewWindowBuilder};

#[tauri::command]
fn visao(e: State<Estado>) -> Value {
    e.aparencia.visao()
}

#[tauri::command]
fn idioma() -> &'static str {
    b4_idioma::atual()
}

#[tauri::command]
fn configurar(e: State<Estado>, partes: Value) {
    if let Some(id) = partes.get("idioma").and_then(Value::as_str).filter(|id| b4_idioma::IDIOMAS.contains(id)) {
        b4_idioma::define(id);
        e.idioma_escolhido.store(true, SeqCst);
    }
}

#[tauri::command]
fn cor_do_windows(escuro: bool) -> Option<String> {
    b4_windows::sistema::cor_do_windows(escuro)
}

#[tauri::command]
fn comeca(e: State<Estado>) -> Value {
    json!({ "atualiza": e.pedido.atualiza, "versao": env!("CARGO_PKG_VERSION"), "porcento": e.obra.porcento() })
}

fn trabalha(app: &AppHandle) {
    let e = app.state::<Estado>();
    let idioma = || e.idioma_escolhido.load(SeqCst).then(b4_idioma::atual);
    e.obra.faz(e.pedido.atualiza, &e.pedido.volta, idioma, |n| drop(app.emit("progresso", n)));
}

#[tauri::command(async)]
fn instalar(app: AppHandle, w: WebviewWindow, e: State<Estado>) -> &'static str {
    trabalha(&app);
    let fase = e.obra.espera();
    if !w.is_visible().unwrap_or(true) {
        termina(&app, &e);
    }
    match fase {
        Fase::Pronta => "certo",
        Fase::Presa => "preso",
        _ => "falhou",
    }
}

#[tauri::command]
fn abrir(app: AppHandle, e: State<Estado>) {
    if !e.pedido.atualiza {
        carga::abre_o_app(&e.pedido.volta);
    }
    app.exit(0);
}

#[tauri::command]
fn janela(app: AppHandle, w: WebviewWindow, e: State<Estado>, acao: &str) {
    match acao {
        "pronta" => {
            registro::anota("a janela apareceu");
            let _ = w.show();
            if !e.pedido.discreto() {
                let _ = w.set_focus();
            }
        }
        "fechar" if e.obra.fase() == Fase::Andando => drop(w.hide()),
        "fechar" => termina(&app, &e),
        _ => {}
    }
}

fn termina(app: &AppHandle, e: &Estado) {
    if e.pedido.atualiza && e.obra.fase() != Fase::Pronta {
        carga::abre_o_app(&e.pedido.volta);
    }
    app.exit(0);
}

pub fn roda(estado: Estado) -> tauri::Result<()> {
    let (foca, atualiza) = (!estado.pedido.discreto(), estado.pedido.atualiza);
    let app = tauri::Builder::default()
        .plugin(tauri_plugin_single_instance::init(|app, _, _| {
            if let Some(w) = app.get_webview_window("instalador") {
                let _ = w.show();
                let _ = w.set_focus();
            }
        }))
        .manage(estado)
        .invoke_handler(tauri::generate_handler![visao, idioma, configurar, cor_do_windows, comeca, instalar, abrir, janela])
        .setup(move |app| {
            if atualiza {
                let h = app.handle().clone();
                std::thread::spawn(move || trabalha(&h));
            }
            WebviewWindowBuilder::new(app, "instalador", WebviewUrl::App("instalador.html".into()))
                .title("Meus Buds")
                .inner_size(440.0, 520.0)
                .resizable(false)
                .maximizable(false)
                .center()
                .decorations(false)
                .shadow(true)
                .visible(false)
                .focused(foca)
                .data_directory(b4_windows::sistema::rascunho_do_instalador().join("tela"))
                .build()?;
            Ok(())
        })
        .build(tauri::generate_context!())?;
    app.run(|app, ev| match ev {
        RunEvent::ExitRequested { code: None, api, .. } if app.state::<Estado>().obra.fase() == Fase::Andando => api.prevent_exit(),
        RunEvent::Exit => carga::limpa(),
        _ => {}
    });
    Ok(())
}
