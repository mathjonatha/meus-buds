use crate::motor::{Pedido, Visao};
use crate::pede;
use b4_windows::miniatura::{self, Botao, Estado};
use tauri::{AppHandle, WebviewWindow};

pub fn instala(app: &AppHandle, w: &WebviewWindow) {
    let (app, w) = (app.clone(), w.clone());
    let _ = w.clone().run_on_main_thread(move || {
        let Ok(h) = w.hwnd() else { return };
        miniatura::instala(h.0 as isize, move |b| {
            let acao = match b {
                Botao::Anterior => "anterior",
                Botao::Tocar => "tocar",
                Botao::Proxima => "proxima",
                Botao::Modo => "ruido",
            };
            pede(&app, Pedido::Agir(acao.into()));
        });
    });
}

pub fn atualiza(v: &Visao) {
    miniatura::atualiza(Estado {
        ligada: v.config.botoes_na_miniatura,
        musica: v.tocando.is_some(),
        tocando: v.tocando.as_ref().is_some_and(|t| t.tocando),
        modo: v.fone.sincronizado.then_some(v.fone.ajustes.modo),
    });
}
