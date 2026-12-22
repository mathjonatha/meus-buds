use super::icone_bateria;
use crate::motor::{Pedido, Visao};
use crate::{encerra, janelas, pede, NOME};
use std::sync::Mutex;
use tauri::image::Image;
use tauri::menu::{CheckMenuItem, Menu, MenuItem, PredefinedMenuItem};
use tauri::tray::{MouseButton, MouseButtonState, TrayIconBuilder, TrayIconEvent};
use tauri::{AppHandle, Manager, Wry};

const MODOS: [&str; 4] = ["Desligado", "ANC", "Som ambiente", "Adaptativo"];

struct Itens {
    modos: Vec<CheckMenuItem<Wry>>,
    trazer: MenuItem<Wry>,
    resumo: MenuItem<Wry>,
    atual: Mutex<Option<(String, Option<u8>, u8)>>,
}

pub fn cria(app: &AppHandle) -> tauri::Result<()> {
    let modos = (0..4)
        .map(|i| CheckMenuItem::with_id(app, format!("modo:{i}"), MODOS[i], false, false, None::<&str>))
        .collect::<tauri::Result<Vec<_>>>()?;
    let trazer = MenuItem::with_id(app, "trazer", "Trazer áudio para cá", true, None::<&str>)?;
    let resumo = MenuItem::with_id(app, "resumo", "Fone desconectado", false, None::<&str>)?;
    let abrir = MenuItem::with_id(app, "janela", "Abrir Meus Buds", true, None::<&str>)?;
    let sair = MenuItem::with_id(app, "sair", "Sair", true, None::<&str>)?;
    let (r1, r2) = (PredefinedMenuItem::separator(app)?, PredefinedMenuItem::separator(app)?);
    let m = Menu::with_items(app, &[&resumo, &abrir, &r1, &modos[1], &modos[2], &modos[3], &modos[0], &trazer, &r2, &sair])?;
    TrayIconBuilder::with_id("bandeja")
        .icon(icone_do_app())
        .tooltip(NOME)
        .menu(&m)
        .show_menu_on_left_click(false)
        .on_menu_event(|app, e| match e.id().as_ref() {
            "sair" => encerra(app),
            "janela" => janelas::principal::abre(app),
            a => pede(app, Pedido::Agir(a.into())),
        })
        .on_tray_icon_event(|t, e| {
            let app = t.app_handle();
            match e {
                TrayIconEvent::Enter { .. } => janelas::painel::prepara(app),
                TrayIconEvent::Click { button: MouseButton::Left, button_state: MouseButtonState::Up, .. } => janelas::painel::alterna(app),
                TrayIconEvent::Click { button: MouseButton::Middle, button_state: MouseButtonState::Up, .. } => pede(app, Pedido::Agir("ruido".into())),
                _ => {}
            }
        })
        .build(app)?;
    app.manage(Itens { modos, trazer, resumo, atual: Mutex::default() });
    Ok(())
}

fn icone_do_app() -> Image<'static> {
    tauri::include_image!("icons/32x32.png")
}

pub fn atualiza(app: &AppHandle, v: &Visao) {
    let (Some(t), Some(i)) = (app.tray_by_id("bandeja"), app.try_state::<Itens>()) else { return };
    let f = &v.fone;
    let ligado = f.sincronizado;
    let menor = f.bateria_e.into_iter().chain(f.bateria_d).min().filter(|_| ligado);
    let dica = if ligado {
        let n = |b: Option<u8>| b.map_or("–".into(), |b| format!("{b}%"));
        let estojo = f.bateria_estojo.map_or(String::new(), |b| format!(", estojo {b}%"));
        format!("Buds4 Pro: {}\nEsquerdo {}, direito {}{estojo}", MODOS[usize::from(f.ajustes.modo.min(3))], n(f.bateria_e), n(f.bateria_d))
    } else {
        format!("{NOME}: fone desconectado")
    };
    let modo = if ligado { f.ajustes.modo } else { 9 };
    let novo = (dica, menor.filter(|_| v.config.bandeja_bateria), modo);
    let Ok(mut g) = i.atual.lock() else { return };
    if g.as_ref() == Some(&novo) {
        return;
    }
    let _ = t.set_tooltip(Some(&novo.0));
    let _ = i.resumo.set_text(novo.0.lines().last().unwrap_or(NOME));
    if g.as_ref().map(|a| a.1) != Some(novo.1) {
        let _ = t.set_icon(Some(novo.1.map_or_else(icone_do_app, icone_bateria::desenha)));
    }
    for (n, m) in i.modos.iter().enumerate() {
        let _ = m.set_enabled(ligado);
        let _ = m.set_checked(n == usize::from(modo));
    }
    let _ = i.trazer.set_enabled(!f.multiponto.is_some_and(|m| m.aqui));
    *g = Some(novo);
}
