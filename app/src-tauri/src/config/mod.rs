mod perfil;

pub use perfil::{Perfil, Quando};

use crate::arquivos;
use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;

const ARQUIVO: &str = "config.json";

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct EqSalvo {
    pub nome: String,
    pub bandas: [i8; 9],
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
#[serde(default)]
pub struct Config {
    pub idioma: String,
    pub tema: String,
    pub cor: String,
    pub cor_fone: String,
    pub bandeja_bateria: bool,
    pub aviso_de_modo: bool,
    pub botoes_na_miniatura: bool,
    pub paleta: bool,
    pub widget: bool,
    pub iniciar_com_windows: bool,
    pub fechar_para_bandeja: bool,
    pub cartao_ao_conectar: bool,
    pub estilo_aviso: String,
    pub posicao_cartao: String,
    pub alerta_bateria: u8,
    pub proximidade: bool,
    pub alcance: String,
    pub conectar_sozinho: bool,
    pub avisar_no_celular: bool,
    pub troca_automatica: bool,
    pub chamar_ao_tocar: bool,
    pub pausar_ao_perder: bool,
    pub tirar_bloqueia: bool,
    pub tirar_pausa: bool,
    pub colocar_retoma: bool,
    pub postura: bool,
    pub postura_graus: u8,
    pub gestos_cabeca: bool,
    pub gesto_sim: String,
    pub gesto_nao: String,
    pub segurar_e: String,
    pub segurar_d: String,
    pub bixby_acao: String,
    pub atalhos: BTreeMap<String, String>,
    pub perfis: Vec<Perfil>,
    pub perfis_voltam: bool,
    pub eq_salvos: Vec<EqSalvo>,
    pub escuta_microfone: String,
    pub escuta_volume: u16,
    pub eixo_sim: Option<[f32; 3]>,
    pub eixo_nao: Option<[f32; 3]>,
    pub endereco: Option<u64>,
    pub porta_troca: Option<u32>,
    pub dono: Option<u16>,
}

impl Default for Config {
    fn default() -> Self {
        let s = String::from;
        Self {
            idioma: String::new(),
            tema: s("dark"),
            cor: s("pessego"),
            cor_fone: s("auto"),
            bandeja_bateria: false,
            aviso_de_modo: true,
            botoes_na_miniatura: true,
            paleta: true,
            widget: true,
            iniciar_com_windows: false,
            fechar_para_bandeja: true,
            cartao_ao_conectar: true,
            estilo_aviso: s("cartao"),
            posicao_cartao: s("baixo_direita"),
            alerta_bateria: 15,
            proximidade: true,
            alcance: s("sala"),
            conectar_sozinho: false,
            avisar_no_celular: false,
            troca_automatica: true,
            chamar_ao_tocar: true,
            pausar_ao_perder: true,
            tirar_bloqueia: false,
            tirar_pausa: false,
            colocar_retoma: false,
            postura: false,
            postura_graus: 25,
            gestos_cabeca: false,
            gesto_sim: s("tocar"),
            gesto_nao: s("proxima"),
            segurar_e: s("microfone"),
            segurar_d: s("microfone"),
            bixby_acao: s("nada"),
            atalhos: BTreeMap::new(),
            perfis: Perfil::exemplos(),
            perfis_voltam: true,
            eq_salvos: Vec::new(),
            escuta_microfone: String::new(),
            escuta_volume: 100,
            eixo_sim: None,
            eixo_nao: None,
            endereco: None,
            porta_troca: None,
            dono: None,
        }
    }
}

impl Config {
    pub fn carrega() -> Self {
        arquivos::le(ARQUIVO).unwrap_or_default()
    }

    pub fn salva(&self) {
        arquivos::grava(ARQUIVO, self);
    }

    pub fn junta(&self, partes: serde_json::Value) -> Result<Self, String> {
        let mut v = serde_json::to_value(self).map_err(|e| e.to_string())?;
        let (Some(o), serde_json::Value::Object(p)) = (v.as_object_mut(), partes) else {
            return Err("formato inválido".into());
        };
        for (k, x) in p {
            if !o.contains_key(&k) {
                return Err(format!("preferência desconhecida: {k}"));
            }
            o.insert(k, x);
        }
        let mut c: Self = serde_json::from_value(v).map_err(|e| e.to_string())?;
        c.alerta_bateria = c.alerta_bateria.clamp(5, 50);
        c.postura_graus = c.postura_graus.clamp(10, 60);
        c.escuta_volume = c.escuta_volume.clamp(50, 800);
        Ok(c)
    }

    pub fn aplica_idioma(&self) {
        b4_idioma::define(if self.idioma.is_empty() { b4_windows::sistema::lingua_do_windows() } else { &self.idioma });
    }

    pub fn sinal_minimo(&self) -> i16 {
        match self.alcance.as_str() {
            "perto" => -60,
            "longe" => -90,
            _ => -76,
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;
    use serde_json::json;

    #[test]
    fn junta_so_o_que_veio() {
        let c = Config::default();
        let n = c.junta(json!({"tema": "light", "alerta_bateria": 200})).unwrap();
        assert_eq!((n.tema.as_str(), n.alerta_bateria), ("light", 50));
        assert_eq!(n.perfis, c.perfis);
        assert!(c.junta(json!({"inventado": 1})).is_err());
        assert!(c.junta(json!({"postura": "sim"})).is_err());
    }

    #[test]
    fn arquivo_antigo_ganha_os_campos_novos() {
        let c: Config = serde_json::from_value(json!({"tema": "light"})).unwrap();
        assert!(c.proximidade);
        assert!(c.aviso_de_modo && c.botoes_na_miniatura && c.paleta && c.widget);
    }
}
