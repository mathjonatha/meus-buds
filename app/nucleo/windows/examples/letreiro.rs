use b4_windows::letreiro::{mostra, Cores, Letreiro};
use std::time::Duration;

fn main() {
    let modo: u8 = std::env::args().nth(1).and_then(|a| a.parse().ok()).unwrap_or(1);
    let (titulo, detalhe) = [("Desligado", "Sem controle de ruído"), ("ANC", "Intensidade 5 de 5"), ("Som ambiente", "Volume 3 de 5"), ("Adaptativo", "Resposta 2 de 5")]
        [usize::from(modo.min(3))];
    let [fundo, fio, tinta, apagado, destaque] = ["#1f2224", "#2c3032", "#f1f3f3", "#9ba3a6", "#f4ad88"].map(String::from);
    let cores = Cores { fundo, fio, tinta, apagado, destaque };
    mostra(Letreiro { titulo: titulo.into(), detalhe: detalhe.into(), modo, antes: 0, cores });
    std::thread::sleep(Duration::from_millis(2300));
}
