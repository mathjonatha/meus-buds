#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod andamento;
mod aparencia;
mod carga;
mod janela;
mod obra;
mod pedido;
mod registro;

use aparencia::Aparencia;
use obra::Obra;
use pedido::Pedido;
use std::sync::atomic::AtomicBool;
use std::sync::Arc;

pub struct Estado {
    pub pedido: Pedido,
    pub aparencia: Aparencia,
    pub obra: Arc<Obra>,
    pub idioma_escolhido: AtomicBool,
}

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    let pedido = Pedido::le(&args);
    if pedido.silencioso {
        std::process::exit(carga::repassa(&args));
    }
    registro::comeca(&args);
    std::thread::spawn(b4_windows::sistema::limpa_rascunhos);
    let aparencia = Aparencia::do_usuario();
    b4_idioma::define(aparencia.idioma);
    let obra = Arc::new(Obra::default());
    if let Err(e) = janela::roda(Estado { pedido, aparencia, obra: obra.clone(), idioma_escolhido: AtomicBool::default() }) {
        registro::anota(&format!("a janela não abriu: {e}"));
        let ja_foi = obra.fase() != obra::Fase::Parada && obra.espera() == obra::Fase::Pronta;
        std::process::exit(if ja_foi { 0 } else { carga::repassa(&args) });
    }
}
