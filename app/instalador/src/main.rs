#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod andamento;
mod aparencia;
mod carga;
mod janela;
mod pedido;

use aparencia::Aparencia;
use pedido::Pedido;
use std::sync::atomic::{AtomicBool, AtomicU8};

pub struct Estado {
    pub pedido: Pedido,
    pub aparencia: Aparencia,
    pub fase: AtomicU8,
    pub idioma_escolhido: AtomicBool,
}

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    let pedido = Pedido::le(&args);
    if pedido.silencioso {
        std::process::exit(carga::repassa(&args));
    }
    std::thread::spawn(b4_windows::sistema::limpa_rascunhos);
    let aparencia = Aparencia::do_usuario();
    b4_idioma::define(aparencia.idioma);
    if janela::roda(Estado { pedido, aparencia, fase: AtomicU8::new(janela::PARADO), idioma_escolhido: AtomicBool::default() }).is_err() {
        std::process::exit(carga::repassa(&args));
    }
}
