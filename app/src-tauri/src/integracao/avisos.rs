use b4_idioma::{com, tr};
use crate::motor::{Cartao, Pedido};
use crate::{diario, pede, ID};
use b4_windows::sistema::{mostra_aviso, Aviso};
use tauri::AppHandle;

pub fn novidades_de(versao: &str) -> String {
    format!("abrir:https://github.com/mathjonatha/meus-buds/releases/tag/v{versao}")
}

fn nivel(v: Option<u8>) -> String {
    v.map_or(tr("sem leitura").into(), |n| format!("{n}%"))
}

pub fn mostra(app: &AppHandle, c: &Cartao) {
    let conectar: &[_] = &[("conectar", tr("Conectar")), ("agora_nao", tr("Agora não"))];
    let baterias = |e, d, c| com(tr("Esquerdo {0}, direito {1}, estojo {2}"), &[&nivel(e), &nivel(d), &nivel(c)]);
    let ver = novidades_de(match c {
        Cartao::Atualizado { versao } => versao,
        _ => "",
    });
    let pronta = com(tr("Versão {0} pronta"), &[match c {
        Cartao::Atualizacao { versao } => versao,
        _ => &"",
    }]);
    let atualizado: &[_] = &[(ver.as_str(), tr("Ver novidades"))];
    let (titulo, texto, marca, botoes) = match *c {
        Cartao::Perto { em_uso: false, .. } => (tr("Seus Buds4 Pro estão por perto"), tr("Quer conectar a este computador?").into(), "perto", conectar),
        Cartao::Perto { .. } => (tr("Seus Buds4 Pro estão por perto"), tr("Estão em uso em outro aparelho. Quer trazer para cá?").into(), "perto", conectar),
        Cartao::Conectado { e, d, estojo } => (tr("Buds4 Pro conectado"), baterias(e, d, estojo), "conexao", &[][..]),
        Cartao::Bateria { e, d, estojo, ref economia } => (
            tr("Bateria do fone acabando"),
            economia.iter().cloned().chain([baterias(e, d, estojo)]).collect::<Vec<_>>().join("\n"),
            "bateria",
            &[][..],
        ),
        Cartao::Estojo { .. } => (tr("Estojo com pouca carga"), tr("Carregue o estojo quando puder.").into(), "estojo", &[][..]),
        Cartao::Carregado { e, d } => (
            match (e, d) {
                (Some(_), Some(_)) => tr("Fones carregados"),
                (Some(_), None) => tr("Fone esquerdo carregado"),
                _ => tr("Fone direito carregado"),
            },
            tr("Já pode voltar a usar.").into(),
            "carga",
            &[][..],
        ),
        Cartao::NaoRespondeu => (tr("Os fones não responderam"), tr("Abra o estojo perto do computador e tente de novo.").into(), "conexao", &[("conectar", tr("Tentar de novo"))][..]),
        Cartao::Atualizacao { .. } => (
            pronta.as_str(),
            tr("O app fecha por alguns segundos e volta sozinho.").into(),
            "atualizacao",
            &[("atualizar", tr("Atualizar agora")), ("nada", tr("Depois"))][..],
        ),
        Cartao::Atualizado { ref versao } => (tr("Meus Buds atualizado"), com(tr("Agora na versão {0}."), &[versao]), "atualizacao", atualizado),
        Cartao::Ia { ref titulo, ref texto } => (titulo.as_str(), texto.clone(), "ia", &[][..]),
        Cartao::Postura => (tr("Hora de endireitar o pescoço"), tr("Sua cabeça está inclinada há alguns minutos.").into(), "postura", &[("centralizar", tr("Estou reto agora"))][..]),
    };
    let h = app.clone();
    let a = Aviso { titulo, texto: &texto, marca, botoes, silencioso: matches!(c, Cartao::Conectado { .. } | Cartao::Ia { .. } | Cartao::Carregado { .. } | Cartao::Atualizado { .. }) };
    let r = mostra_aviso(ID, &a, move |acao| {
        pede(&h, Pedido::Agir(if acao.is_empty() { "janela".into() } else { acao }));
    });
    if let Err(e) = r {
        diario::escreve(&format!("aviso do Windows: {e}"));
    }
}
