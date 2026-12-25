#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod arquivos;
mod comandos;
mod config;
mod desinstala;
mod diario;
mod ia;
mod integracao;
mod janelas;
mod motor;
mod saida;

use motor::{Evento, Motor, Pedido};
use std::sync::mpsc::{channel, Sender};
use std::sync::Mutex;
use tauri::{Manager, RunEvent};

pub const ID: &str = "MeusBuds.App";
pub const NOME: &str = "Meus Buds";
const ESPERA_O_INSTALADOR: std::time::Duration = std::time::Duration::from_secs(20);
pub const VERSAO: &str = env!("CARGO_PKG_VERSION");

pub struct Central {
    tx: Mutex<Sender<Evento>>,
    pub visao: Mutex<Option<motor::Visao>>,
    pub cartao: Mutex<Option<motor::Cartao>>,
    pub curva: Mutex<Option<String>>,
    pub importada: Mutex<Option<config::Lido>>,
}

impl Central {
    pub fn pede(&self, p: Pedido) {
        self.evento(Evento::Pedido(p));
    }

    pub fn evento(&self, e: Evento) {
        if let Ok(tx) = self.tx.lock() {
            let _ = tx.send(e);
        }
    }
}

fn main() {
    std::panic::set_hook(Box::new(|p| diario::escreve(&format!("FALHA: {p}"))));
    match std::env::args().nth(1).as_deref() {
        Some(ia::ponte::PEDIDO) => return ia::ponte::roda(),
        Some(ia::ponte::AVISAR) => return ia::ponte::avisa(),
        _ => {}
    }
    let mut config = config::Config::carrega();
    config.aplica_idioma();
    if std::env::args().any(|a| a == desinstala::PEDIDO) {
        return desinstala::roda(&config);
    }
    let (tx, rx) = channel();
    let central = Central { tx: Mutex::new(tx.clone()), visao: Mutex::default(), cartao: Mutex::default(), curva: Mutex::default(), importada: Mutex::default() };

    tauri::Builder::default()
        .plugin(tauri_plugin_single_instance::init(|app, args, _| integracao::linha_de_comando::executa(app, &args[1..], true)))
        .plugin(tauri_plugin_autostart::init(tauri_plugin_autostart::MacosLauncher::LaunchAgent, Some(vec!["--bandeja"])))
        .plugin(tauri_plugin_global_shortcut::Builder::new().build())
        .plugin(tauri_plugin_dialog::init())
        .plugin(tauri_plugin_updater::Builder::new().build())
        .manage(central)
        .invoke_handler(tauri::generate_handler![
            comandos::visao,
            comandos::idioma,
            comandos::ajustar,
            comandos::agir,
            comandos::configurar,
            comandos::desfazer_tudo,
            comandos::restaurar_fabrica,
            comandos::programas,
            comandos::historico,
            comandos::saude,
            comandos::microfones,
            comandos::cartao,
            comandos::curva,
            comandos::janela,
            comandos::escolher_programa,
            comandos::cor_do_windows,
            comandos::sbc,
            comandos::definir_sbc,
            comandos::integracao_instalada,
            comandos::instalar_integracao,
            comandos::modo_de_desenvolvedor,
            comandos::exportar_preferencias,
            comandos::escolher_preferencias,
            comandos::importar_preferencias,
            comandos::descartar_preferencias,
            comandos::ia_programas,
            comandos::ia_ligar,
            comandos::ia_prompt,
            comandos::ia_voz,
            comandos::ia_catalogo,
            comandos::ia_gravacoes,
            comandos::ia_entradas,
            comandos::ia_abrir_gravacao,
            comandos::ia_nomear,
        ])
        .setup(move |app| {
            let h = app.handle().clone();
            integracao::le_inicio_automatico(&h, &mut config);
            integracao::inicia(&h, &config)?;
            let saida = saida::Tauri(h.clone());
            std::thread::Builder::new().name("motor".into()).spawn(move || Motor::novo(Box::new(saida), tx, config).roda(rx))?;
            integracao::atualizacao::restaura(&h);
            ia::ponte::serve(&h);
            std::thread::spawn(|| {
                std::thread::sleep(ESPERA_O_INSTALADOR);
                b4_windows::sistema::limpa_rascunhos();
            });
            let args: Vec<_> = std::env::args().skip(1).collect();
            integracao::linha_de_comando::executa(&h, &args, false);
            Ok(())
        })
        .build(contexto())
        .expect("não foi possível iniciar o app")
        .run(|_, e| {
            if let RunEvent::ExitRequested { api, code: None, .. } = e {
                api.prevent_exit();
            }
        });
}

pub fn contexto() -> tauri::Context {
    tauri::generate_context!()
}

pub fn encerra(app: &tauri::AppHandle) {
    app.exit(0);
}

pub fn pede(app: &tauri::AppHandle, p: Pedido) {
    app.state::<Central>().pede(p);
}
