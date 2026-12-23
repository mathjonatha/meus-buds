use b4_windows::letreiro::{mostra, Cores, Desenho, Letreiro};
use std::time::Duration;

fn main() {
    let pedido = std::env::args().nth(1).unwrap_or_default();
    let mic = matches!(pedido.as_str(), "mudo" | "ligado").then_some(pedido == "mudo");
    let modo: u8 = std::env::args().nth(1).and_then(|a| a.parse().ok()).unwrap_or(1);
    let (titulo, detalhe) = [("Desligado", "Sem controle de ruído"), ("ANC", "Intensidade 5 de 5"), ("Som ambiente", "Volume 3 de 5"), ("Adaptativo", "Resposta 2 de 5")]
        [usize::from(modo.min(3))];
    let [fundo, fio, tinta, apagado, destaque, alerta] = ["#1f2224", "#2c3032", "#f1f3f3", "#9ba3a6", "#f4ad88", "#ff8a75"].map(String::from);
    let cores = Cores { fundo, fio, tinta, apagado, destaque, alerta };
    let letreiro = match mic {
        Some(mudo) => Letreiro { titulo: "Microfone silenciado".into(), detalhe: "Ninguém ouve você".into(), desenho: Desenho::Microfone { mudo }, cores },
        None => Letreiro { titulo: titulo.into(), detalhe: detalhe.into(), desenho: Desenho::Modo { antes: 0, modo }, cores },
    };
    mostra(letreiro);
    std::thread::sleep(Duration::from_millis(2300));
}
