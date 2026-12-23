use super::Motor;
use serde::Serialize;

#[derive(Debug, Clone, Serialize)]
#[serde(tag = "tipo", rename_all = "snake_case")]
pub enum Cartao {
    Perto { sinal: i16, em_uso: bool },
    Conectado { e: Option<u8>, d: Option<u8>, estojo: Option<u8> },
    Bateria { e: Option<u8>, d: Option<u8>, estojo: Option<u8> },
    NaoRespondeu,
    Postura,
    Atualizacao { versao: String },
    Atualizado { versao: String },
}

impl Motor {
    pub(super) fn mostra_conectado(&mut self) {
        if self.config.cartao_ao_conectar && !std::mem::replace(&mut self.conexao.avisou, true) {
            let e = &self.estado;
            let c = Cartao::Conectado { e: e.bateria_e, d: e.bateria_d, estojo: e.bateria_estojo };
            self.saida.cartao(&c, &self.config);
        }
    }
}
