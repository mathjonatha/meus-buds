use crate::motor::{self, Amostra, Cartao, Pedido, Visao};
use crate::{arquivos, config, ia, integracao, janelas, Central};
use b4_protocolo::Resultado;
use b4_windows::audio::{self, Microfone};
use b4_windows::sistema::{self, Programa};
use serde_json::{json, Value};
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
pub fn saude() -> Option<Resultado> {
    motor::saude()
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
pub fn exportar_preferencias(app: AppHandle, w: WebviewWindow, c: C, nome: String) -> Option<bool> {
    let texto = config::exporta(&c.visao.lock().ok()?.as_ref()?.config);
    let f = app.dialog().file().set_parent(&w).set_file_name(nome).add_filter("JSON", &["json"]).blocking_save_file()?;
    Some(f.into_path().is_ok_and(|p| std::fs::write(p, texto).is_ok()))
}

#[tauri::command(async)]
pub fn escolher_preferencias(app: AppHandle, w: WebviewWindow, c: C) -> Option<&'static str> {
    let f = app.dialog().file().set_parent(&w).add_filter("JSON", &["json"]).blocking_pick_file()?;
    let lido = f.into_path().ok().and_then(|p| config::Lido::abre(&p));
    let tipo = lido.as_ref().map_or("invalido", |l| if l.so_curvas() { "curvas" } else { "tudo" });
    *c.importada.lock().ok()? = lido;
    Some(tipo)
}

#[tauri::command]
pub fn importar_preferencias(c: C) {
    if let Some(l) = c.importada.lock().ok().and_then(|mut g| g.take()) {
        c.pede(Pedido::Importar(l));
    }
}

#[tauri::command]
pub fn descartar_preferencias(c: C) {
    if let Ok(mut g) = c.importada.lock() {
        *g = None;
    }
}

#[tauri::command(async)]
pub fn ia_programas() -> Vec<ia::ligacao::Programa> {
    b4_windows::inicia_com();
    ia::ligacao::programas()
}

#[tauri::command(async)]
pub fn ia_ligar(id: String, sim: bool) -> bool {
    ia::ligacao::liga(&id, sim)
}

#[tauri::command]
pub fn ia_prompt() -> String {
    ia::ligacao::prompt()
}

#[tauri::command(async)]
pub fn ia_gravacoes() -> Vec<ia::gravacao::Gravacao> {
    ia::gravacao::todas()
}

#[tauri::command(async)]
pub fn ia_entradas(c: C) -> Vec<audio::Entrada> {
    b4_windows::inicia_com();
    let endereco = c.visao.lock().ok().and_then(|v| v.as_ref()?.config.endereco).unwrap_or(0);
    audio::entradas(endereco)
}

#[tauri::command(async)]
pub fn ia_abrir_gravacao(id: String) {
    let p = ia::gravacao::wav(&id);
    if ia::gravacao::id_certo(&id) && p.is_file() {
        sistema::abre(&p.display().to_string());
    }
}

#[tauri::command(async)]
pub fn ia_nomear(id: String, nome: String) {
    let nome = nome.trim().chars().filter(|c| !c.is_control()).take(60).collect();
    ia::gravacao::muda_a(&id, |g| g.nome = nome);
}

#[tauri::command]
pub fn ia_catalogo() -> Value {
    let categorias: Vec<_> = ia::CATEGORIAS.iter().map(|c| json!({ "id": c.id, "nome": b4_idioma::tr(c.nome) })).collect();
    json!({ "categorias": categorias, "estilos": *ia::ESTILOS })
}

#[tauri::command(async)]
pub fn ia_voz() -> Value {
    b4_windows::inicia_com();
    let l = b4_idioma::atual();
    let vozes: Vec<_> = b4_windows::voz::vozes().into_iter().filter(|v| v.lingua.starts_with(l)).collect();
    json!({ "vozes": vozes, "ouve": b4_windows::voz::linguas_que_ouve(), "consentiu": b4_windows::voz::fala_online() })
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
