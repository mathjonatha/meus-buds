use super::Motor;
use serde::Serialize;
use std::time::Instant;

#[derive(Debug, Clone, Serialize)]
#[serde(tag = "tipo", rename_all = "snake_case")]
pub enum Cartao {
    Perto { sinal: i16, em_uso: bool },
    Conectado { e: Option<u8>, d: Option<u8>, estojo: Option<u8> },
    Bateria { e: Option<u8>, d: Option<u8>, estojo: Option<u8>, economia: Option<String> },
    Estojo { estojo: u8 },
    Carregado {
        #[serde(skip_serializing_if = "Option::is_none")]
        e: Option<u8>,
        #[serde(skip_serializing_if = "Option::is_none")]
        d: Option<u8>,
    },
    NaoRespondeu,
    Postura,
    Ia { titulo: String, texto: String },
    Atualizacao { versao: String },
    Atualizado { versao: String },
}

impl Motor {
    pub(super) fn mostra_conectado(&mut self) {
        if self.config.cartao_ao_conectar && !std::mem::replace(&mut self.conexao.avisou, true) {
            let e = &self.estado;
            let c = Cartao::Conectado { e: e.bateria_e, d: e.bateria_d, estojo: e.bateria_estojo };
            self.saida.cartao(&c, &self.config);
            self.fila.ocupa(&c, Instant::now());
        }
    }
}
