mod exporta;
mod perfil;

pub use exporta::{exporta, Lido};
pub use perfil::{Perfil, Quando};

use crate::arquivos;
use serde::{Deserialize, Serialize};
use serde_json::{json, Map, Value};
use std::collections::BTreeMap;

const ARQUIVO: &str = "config.json";
const RESERVA: &str = "config.antigo.json";
const ACOES_QUE_SAIRAM: [&str; 4] = ["conversar", "traduzir", "foco", "gravar"];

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
    pub aviso_de_microfone: bool,
    pub botoes_na_miniatura: bool,
    pub paleta: bool,
    pub widget: bool,
    pub iniciar_com_windows: bool,
    pub atualizar_sozinho: bool,
    pub fechar_para_bandeja: bool,
    pub cartao_ao_conectar: bool,
    pub estilo_aviso: String,
    pub posicao_cartao: String,
    pub alerta_bateria: u8,
    pub aviso_de_carga: bool,
    pub economia_ligada: bool,
    pub economia_nivel: u8,
    pub economia_itens: Vec<String>,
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
    pub daqui_ligado: bool,
    pub daqui_modo: Option<u8>,
    pub daqui_eq: Option<u8>,
    pub escuta_microfone: String,
    pub escuta_volume: u16,
    pub eixo_sim: Option<[f32; 3]>,
    pub eixo_nao: Option<[f32; 3]>,
    pub endereco: Option<u64>,
    pub porta_troca: Option<u32>,
    pub dono: Option<u16>,
    pub ambiente_sons: Vec<String>,
    pub ambiente_perfis: Vec<crate::motor::Mistura>,
    pub ambiente_minutos: u16,
    pub ambiente_volume: u8,
    pub ia_ativa: bool,
    #[serde(alias = "ia_janela")]
    pub auto_janela: bool,
    pub auto_so_musica: bool,
    pub auto_reserva: String,
    #[serde(alias = "ia_conteudo")]
    pub auto_conteudo: bool,
    #[serde(alias = "ia_tabela")]
    pub auto_tabela: BTreeMap<String, [i8; 9]>,
    #[serde(alias = "ia_hora")]
    pub auto_hora: bool,
    #[serde(alias = "ia_hora_inicio")]
    pub auto_hora_inicio: u8,
    #[serde(alias = "ia_hora_fim")]
    pub auto_hora_fim: u8,
    #[serde(alias = "ia_volume")]
    pub auto_volume: bool,
    #[serde(skip_serializing)]
    pub ia_haste: String,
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
            aviso_de_microfone: true,
            botoes_na_miniatura: true,
            paleta: true,
            widget: true,
            iniciar_com_windows: false,
            atualizar_sozinho: true,
            fechar_para_bandeja: true,
            cartao_ao_conectar: true,
            estilo_aviso: s("cartao"),
            posicao_cartao: s("baixo_direita"),
            alerta_bateria: 15,
            aviso_de_carga: true,
            economia_ligada: false,
            economia_nivel: 20,
            economia_itens: crate::motor::economia_padrao(),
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
            daqui_ligado: false,
            daqui_modo: None,
            daqui_eq: None,
            escuta_microfone: String::new(),
            escuta_volume: 100,
            eixo_sim: None,
            eixo_nao: None,
            endereco: None,
            porta_troca: None,
            dono: None,
            ambiente_sons: vec![s("chuva_telhado")],
            ambiente_perfis: crate::motor::misturas_prontas(),
            ambiente_minutos: 0,
            ambiente_volume: 40,
            ia_ativa: false,
            auto_janela: true,
            auto_conteudo: false,
            auto_so_musica: true,
            auto_reserva: String::new(),
            auto_tabela: BTreeMap::new(),
            auto_hora: false,
            auto_hora_inicio: 22,
            auto_hora_fim: 7,
            auto_volume: false,
            ia_haste: String::new(),
        }
    }
}

impl Config {
    pub fn carrega() -> Self {
        let Some(guardado) = arquivos::le::<Value>(ARQUIVO) else {
            arquivos::copia(ARQUIVO, RESERVA);
            return Self::default();
        };
        let sem_mcp = guardado["ia_mcp"] == false;
        let (mut c, recusados) = Self::aproveita(guardado);
        c.ia_ativa &= !sem_mcp;
        c.tira_acoes_que_sairam();
        if !recusados.is_empty() {
            crate::diario::escreve(&format!("preferências que não deu para ler: {recusados:?}"));
            arquivos::copia(ARQUIVO, RESERVA);
        }
        c.perfis.iter_mut().for_each(Perfil::atualiza_exemplo);
        c
    }

    fn tira_acoes_que_sairam(&mut self) {
        let saiu = |a: &str| ACOES_QUE_SAIRAM.contains(&a.split(':').next().unwrap_or(""));
        for a in [&mut self.segurar_e, &mut self.segurar_d].into_iter().filter(|a| saiu(a)) {
            *a = "microfone".into();
        }
        for a in [&mut self.gesto_sim, &mut self.gesto_nao, &mut self.bixby_acao].into_iter().filter(|a| saiu(a)) {
            *a = "nada".into();
        }
        self.atalhos.retain(|a, _| !saiu(a));
    }

    fn aproveita(guardado: Value) -> (Self, Vec<String>) {
        if let Ok(c) = serde_json::from_value(guardado.clone()) {
            return (c, Vec::new());
        }
        Self::default().junta_uma_a_uma(guardado.as_object().cloned().unwrap_or_default())
    }

    fn junta_uma_a_uma(mut self, partes: Map<String, Value>) -> (Self, Vec<String>) {
        let mut recusados = Vec::new();
        for (k, v) in partes {
            match self.junta(json!({ k.as_str(): v })) {
                Ok(n) => self = n,
                Err(_) => recusados.push(k),
            }
        }
        (self, recusados)
    }

    pub fn salva(&self) {
        arquivos::grava(ARQUIVO, self);
    }

    pub fn junta(&self, partes: Value) -> Result<Self, String> {
        let mut v = serde_json::to_value(self).map_err(|e| e.to_string())?;
        let (Some(o), Value::Object(p)) = (v.as_object_mut(), partes) else {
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
        c.economia_nivel = c.economia_nivel.clamp(10, 50);
        c.economia_itens = crate::motor::economia_certa(&c.economia_itens);
        c.postura_graus = c.postura_graus.clamp(10, 60);
        c.escuta_volume = c.escuta_volume.clamp(50, 800);
        c.ambiente_sons = crate::motor::sons_conhecidos(&c.ambiente_sons);
        c.ambiente_perfis = crate::motor::misturas_certas(&c.ambiente_perfis);
        c.ambiente_minutos = c.ambiente_minutos.min(720);
        c.ambiente_volume = c.ambiente_volume.min(100);
        c.auto_hora_inicio = c.auto_hora_inicio.min(23);
        c.auto_hora_fim = c.auto_hora_fim.min(23);
        c.auto_tabela.values_mut().flatten().for_each(|b| *b = (*b).clamp(-10, 10));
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
    fn um_campo_ruim_nao_derruba_os_outros() {
        let (c, recusados) = Config::aproveita(json!({"tema": "light", "postura": "sim", "atalhos": {"ruido": "Ctrl+Alt+N"}, "inventado": 1}));
        assert_eq!((c.tema.as_str(), c.postura, c.atalhos.len()), ("light", false, 1));
        assert_eq!(recusados, ["postura", "inventado"]);
    }

    #[test]
    fn nomes_da_versao_de_teste_ainda_valem() {
        let c: Config = serde_json::from_value(json!({"ia_conteudo": true, "ia_hora_inicio": 21})).unwrap();
        assert_eq!((c.auto_conteudo, c.auto_hora_inicio), (true, 21));
    }

    #[test]
    fn acoes_que_sairam_do_app_viram_as_de_fabrica() {
        let mut c: Config = serde_json::from_value(json!({"segurar_e": "conversar", "gesto_sim": "foco:25", "gesto_nao": "proxima", "ia_haste": "e", "ia_voz": "x", "atalhos": {"gravar": "Ctrl+Alt+G", "ruido": "Ctrl+Alt+N"}})).unwrap();
        c.tira_acoes_que_sairam();
        assert_eq!((c.segurar_e.as_str(), c.gesto_sim.as_str(), c.gesto_nao.as_str(), c.ia_haste.as_str()), ("microfone", "nada", "proxima", "e"));
        assert_eq!(c.atalhos.keys().collect::<Vec<_>>(), ["ruido"]);
        assert!(json!(c).get("ia_haste").is_none());
    }

    #[test]
    fn arquivo_antigo_ganha_os_campos_novos() {
        let c: Config = serde_json::from_value(json!({"tema": "light"})).unwrap();
        assert!(c.proximidade);
        assert!(c.aviso_de_modo && c.botoes_na_miniatura && c.paleta && c.widget);
    }
}
