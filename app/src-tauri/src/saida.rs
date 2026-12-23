use crate::config::Config;
use crate::motor::{Cartao, Saida, Visao};
use crate::{encerra, integracao, janelas, Central};
use b4_protocolo::Ajustes;
use serde_json::Value;
use tauri::{AppHandle, Emitter, Manager};

pub struct Tauri(pub AppHandle);

impl Saida for Tauri {
    fn visao(&self, v: &Visao) {
        if let Ok(mut g) = self.0.state::<Central>().visao.lock() {
            *g = Some(v.clone());
        }
        let _ = self.0.emit("visao", v);
        integracao::bandeja::atualiza(&self.0, v);
        integracao::miniatura::atualiza(v);
        integracao::vitrine::atualiza(v);
    }

    fn sinal(&self, nome: &str, dado: Value) {
        let _ = self.0.emit(nome, dado);
    }

    fn cartao(&self, c: &Cartao, config: &Config) {
        if b4_windows::sistema::nao_incomodar() {
            return;
        }
        if config.estilo_aviso == "windows" {
            return integracao::avisos::mostra(&self.0, c);
        }
        if let Ok(mut g) = self.0.state::<Central>().cartao.lock() {
            *g = Some(c.clone());
        }
        janelas::cartao::mostra(&self.0, &config.posicao_cartao);
        let _ = self.0.emit_to("cartao", "cartao", c);
    }

    fn modo_mudou(&self, antes: u8, agora: &Ajustes, config: &Config) {
        integracao::letreiro::mostra(antes, agora, config);
    }

    fn microfone_mudou(&self, mudo: bool, config: &Config) {
        integracao::letreiro::mostra_microfone(mudo, config);
    }

    fn procura_atualizacao(&self) {
        integracao::atualizacao::procura(&self.0);
    }

    fn instala_atualizacao(&self) {
        integracao::atualizacao::instala(&self.0);
    }

    fn janela_aberta(&self) -> bool {
        janelas::alguma_aberta(&self.0)
    }

    fn janela(&self, qual: &str) {
        match qual {
            "painel" => janelas::painel::alterna(&self.0),
            "sair" => encerra(&self.0),
            _ => janelas::principal::abre(&self.0),
        }
    }

    fn configurou(&self, antes: &Config, agora: &Config) {
        integracao::aplica(&self.0, Some(antes), agora);
    }
}
