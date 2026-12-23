use crate::motor::{Amostra, Cartao, Pedido, Visao};
use crate::{arquivos, integracao, janelas, Central};
use b4_windows::audio::{self, Microfone};
use b4_windows::sistema::{self, Programa};
use serde_json::Value;
use tauri::{AppHandle, State, WebviewWindow};
use tauri_plugin_dialog::DialogExt;

type C<'a> = State<'a, Central>;

#[tauri::command]
pub fn visao(c: C) -> Option<Visao> {
    c.visao.lock().ok()?.clone()
}

#[tauri::command]
pub fn idioma() -> &'static str {
    b4_idioma::atual()
}

#[tauri::command]
pub fn cartao(c: C) -> Option<Cartao> {
    c.cartao.lock().ok()?.clone()
}

#[tauri::command]
pub fn curva(c: C) -> Option<String> {
    c.curva.lock().ok()?.take()
}

#[tauri::command]
pub fn ajustar(c: C, chave: String, valor: Value) {
    c.pede(Pedido::Ajustar(chave, valor));
}

#[tauri::command]
pub fn agir(c: C, acao: String) {
    c.pede(Pedido::Agir(acao));
}

#[tauri::command]
pub fn configurar(c: C, partes: Value) {
    c.pede(Pedido::Configurar(partes));
}

#[tauri::command]
pub fn desfazer_tudo(c: C) {
    c.pede(Pedido::DesfazerTudo);
}

#[tauri::command]
pub fn restaurar_fabrica(c: C, texto: String) {
    c.pede(Pedido::RestaurarFabrica(texto));
}

#[tauri::command]
pub fn programas() -> Vec<Programa> {
    sistema::programas_abertos()
}

#[tauri::command(async)]
pub fn microfones(c: C) -> Vec<Microfone> {
    b4_windows::inicia_com();
    let endereco = c.visao.lock().ok().and_then(|v| v.as_ref()?.config.endereco).unwrap_or(0);
    audio::microfones(endereco)
}

#[tauri::command]
pub fn historico() -> Vec<Amostra> {
    arquivos::le("bateria.json").unwrap_or_default()
}

#[tauri::command]
pub fn cor_do_windows(escuro: bool) -> Option<String> {
    sistema::cor_do_windows(escuro)
}

#[tauri::command]
pub fn sbc() -> bool {
    sistema::sbc_forcado()
}

#[tauri::command(async)]
pub fn definir_sbc(ligado: bool) -> bool {
    sistema::define_sbc(ligado) && sistema::sbc_forcado() == ligado
}

#[tauri::command(async)]
pub fn integracao_instalada() -> integracao::pacote::Situacao {
    integracao::pacote::situacao()
}

#[tauri::command]
pub fn modo_de_desenvolvedor() -> bool {
    sistema::modo_de_desenvolvedor()
}

#[tauri::command(async)]
pub fn instalar_integracao(app: AppHandle) -> bool {
    integracao::pacote::instala(&app)
}

#[tauri::command(async)]
pub fn escolher_programa(app: AppHandle) -> Option<String> {
    let f = app.dialog().file().add_filter(b4_idioma::tr("Programas e atalhos"), &["exe", "lnk", "bat", "cmd"]).blocking_pick_file()?;
    Some(f.into_path().ok()?.display().to_string())
}

#[tauri::command(async)]
pub fn janela(app: AppHandle, w: WebviewWindow, acao: String) {
    match acao.as_str() {
        "minimizar" => drop(w.minimize()),
        "maximizar" => drop(if w.is_maximized().unwrap_or(false) { w.unmaximize() } else { w.maximize() }),
        "fechar" => janelas::fecha(&app, &w),
        "principal" => janelas::principal::abre(&app),
        "ajustes" => janelas::principal::abre_em(&app, "ajustes"),
        "pronta" if w.label() == "painel" => janelas::painel::pronta(&app),
        "pronta" => {
            let _ = w.show();
            if w.label() != "cartao" {
                let _ = w.set_focus();
            }
        }
        _ => {}
    }
}
