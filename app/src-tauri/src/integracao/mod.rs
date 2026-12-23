pub mod atalhos;
pub mod atualizacao;
pub mod avisos;
pub mod bandeja;
mod icone_bateria;
pub mod letreiro;
pub mod linha_de_comando;
pub mod miniatura;
pub mod pacote;
pub mod vitrine;

use b4_idioma::tr;
use crate::config::Config;
use crate::{diario, ID, NOME};
use b4_windows::sistema::{self, ItemDeAtalho};
use tauri::AppHandle;
use tauri_plugin_autostart::ManagerExt;

pub fn le_inicio_automatico(app: &AppHandle, c: &mut Config) {
    if let Ok(ligado) = app.autolaunch().is_enabled() {
        if c.iniciar_com_windows != ligado {
            c.iniciar_com_windows = ligado;
            c.salva();
        }
    }
}

pub fn inicia(app: &AppHandle, c: &Config) -> tauri::Result<()> {
    sistema::registra_app(ID, NOME, None);
    sistema::registra_link(linha_de_comando::ESQUEMA, NOME);
    std::thread::spawn(cria_lista_de_atalhos);
    bandeja::cria(app)?;
    aplica(app, None, c);
    Ok(())
}

fn cria_lista_de_atalhos() {
    b4_windows::inicia_com();
    let itens = [
        ("ANC", "--agir modo:1"),
        (tr("Som ambiente"), "--agir modo:2"),
        (tr("Adaptativo"), "--agir modo:3"),
        (tr("Desligar ruído"), "--agir modo:0"),
        (tr("Trazer áudio para cá"), "--agir trazer"),
    ]
    .map(|(titulo, argumentos)| ItemDeAtalho { titulo, argumentos });
    if let Err(e) = sistema::define_lista_de_atalhos(ID, &itens) {
        diario::escreve(&format!("lista de atalhos: {e}"));
    }
}

pub fn aplica(app: &AppHandle, antes: Option<&Config>, c: &Config) {
    if antes.is_none_or(|a| a.atalhos != c.atalhos) {
        atalhos::registra(app, c);
    }
    if antes.is_some_and(|a| a.idioma != c.idioma) {
        c.aplica_idioma();
        bandeja::troca_idioma(app);
        std::thread::spawn(cria_lista_de_atalhos);
        crate::janelas::fecha_auxiliares(app);
    }
    if antes.is_some_and(|a| a.iniciar_com_windows != c.iniciar_com_windows) {
        let a = app.autolaunch();
        let r = if c.iniciar_com_windows { a.enable() } else { a.disable() };
        if let Err(e) = r {
            diario::escreve(&format!("início automático: {e}"));
        }
    }
}
