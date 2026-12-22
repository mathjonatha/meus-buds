use crate::config::Config;
use crate::motor::Pedido;
use crate::{diario, pede};
use serde_json::json;
use tauri::{AppHandle, Emitter};
use tauri_plugin_global_shortcut::{GlobalShortcutExt, Shortcut, ShortcutState};

pub fn registra(app: &AppHandle, c: &Config) {
    let g = app.global_shortcut();
    let _ = g.unregister_all();
    let mut recusados = Vec::new();
    for (acao, combo) in &c.atalhos {
        let Ok(s) = combo.parse::<Shortcut>() else {
            recusados.push(acao.clone());
            continue;
        };
        let a = acao.clone();
        let r = g.on_shortcut(s, move |app, _, e| {
            if e.state == ShortcutState::Pressed {
                pede(app, Pedido::Agir(a.clone()));
            }
        });
        if r.is_err() {
            recusados.push(acao.clone());
        }
    }
    if !recusados.is_empty() {
        diario::escreve(&format!("atalhos em uso por outro programa: {recusados:?}"));
    }
    let _ = app.emit("atalhos", json!({ "recusados": recusados }));
}
