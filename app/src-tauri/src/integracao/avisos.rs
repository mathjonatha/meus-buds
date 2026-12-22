use crate::motor::{Cartao, Pedido};
use crate::{diario, pede, ID};
use b4_windows::sistema::{mostra_aviso, Aviso};
use tauri::AppHandle;

fn nivel(v: Option<u8>) -> String {
    v.map_or("sem leitura".into(), |n| format!("{n}%"))
}

pub fn mostra(app: &AppHandle, c: &Cartao) {
    let conectar: &[_] = &[("conectar", "Conectar"), ("agora_nao", "Agora não")];
    let baterias = |e, d, c| format!("Esquerdo {}, direito {}, estojo {}", nivel(e), nivel(d), nivel(c));
    let (titulo, texto, marca, botoes) = match *c {
        Cartao::Perto { em_uso: false, .. } => ("Seus Buds4 Pro estão por perto", "Quer conectar a este computador?".into(), "perto", conectar),
        Cartao::Perto { .. } => ("Seus Buds4 Pro estão por perto", "Estão em uso em outro aparelho. Quer trazer para cá?".into(), "perto", conectar),
        Cartao::Conectado { e, d, estojo } => ("Buds4 Pro conectado", baterias(e, d, estojo), "conexao", &[][..]),
        Cartao::Bateria { e, d, estojo } => ("Bateria do fone acabando", baterias(e, d, estojo), "bateria", &[][..]),
        Cartao::NaoRespondeu => ("Os fones não responderam", "Abra o estojo perto do computador e tente de novo.".into(), "conexao", &[("conectar", "Tentar de novo")][..]),
        Cartao::Postura => ("Hora de endireitar o pescoço", "Sua cabeça está inclinada há alguns minutos.".into(), "postura", &[("centralizar", "Estou reto agora")][..]),
    };
    let h = app.clone();
    let a = Aviso { titulo, texto: &texto, marca, botoes, silencioso: matches!(c, Cartao::Conectado { .. }) };
    let r = mostra_aviso(ID, &a, move |acao| {
        pede(&h, Pedido::Agir(if acao.is_empty() { "janela".into() } else { acao }));
    });
    if let Err(e) = r {
        diario::escreve(&format!("aviso do Windows: {e}"));
    }
}
