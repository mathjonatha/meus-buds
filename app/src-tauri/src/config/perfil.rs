use serde::{Deserialize, Serialize};
use serde_json::{Map, Value};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize, Default)]
#[serde(rename_all = "snake_case")]
pub enum Quando {
    #[default]
    NaFrente,
    Aberto,
    Microfone,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, Default)]
#[serde(default)]
pub struct Perfil {
    pub nome: String,
    pub programas: Vec<String>,
    pub quando: Quando,
    pub ativo: bool,
    pub ajustes: Map<String, Value>,
}

impl Perfil {
    pub fn vale_para(&self, na_frente: Option<&str>, abertos: &[String], no_microfone: &[String]) -> bool {
        self.ativo
            && match self.quando {
                Quando::Microfone if self.programas.is_empty() => !no_microfone.is_empty(),
                Quando::Microfone => self.programas.iter().any(|p| no_microfone.contains(p)),
                Quando::NaFrente => na_frente.is_some_and(|e| self.programas.iter().any(|p| p == e)),
                Quando::Aberto => self.programas.iter().any(|p| abertos.contains(p)),
            }
    }

    pub fn atualiza_exemplo(&mut self) {
        let de_antes = !self.ativo && self.nome == "Reunião" && self.quando == Quando::NaFrente && Value::Object(self.ajustes.clone()) == reuniao();
        if de_antes && self.programas == ["ms-teams.exe", "teams.exe", "zoom.exe"] {
            self.quando = Quando::Microfone;
            self.programas.clear();
        }
    }

    pub fn exemplos() -> Vec<Self> {
        let p = |nome: &str, exes: &[&str], quando, aj: Value| Self {
            nome: nome.into(),
            programas: exes.iter().map(|e| (*e).into()).collect(),
            quando,
            ativo: false,
            ajustes: aj.as_object().cloned().unwrap_or_default(),
        };
        vec![
            p("Reunião", &[], Quando::Microfone, reuniao()),
            p("Música", &["spotify.exe"], Quando::NaFrente, serde_json::json!({"modo": 1})),
            p("Jogo", &["steam.exe"], Quando::NaFrente, serde_json::json!({"modo": 1, "baixa_latencia": true})),
        ]
    }
}

fn reuniao() -> Value {
    serde_json::json!({"modo": 2, "propria_voz": true})
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn reuniao_vale_com_qualquer_programa_no_microfone() {
        let mut p = Perfil::exemplos().remove(0);
        p.ativo = true;
        let meet = ["chrome.exe".to_string()];
        assert!(!p.vale_para(Some("chrome.exe"), &meet, &[]));
        assert!(p.vale_para(None, &[], &meet));
        p.programas = vec!["zoom.exe".into()];
        assert!(!p.vale_para(None, &[], &meet));
    }

    #[test]
    fn exemplo_antigo_intocado_passa_a_usar_o_microfone() {
        let antigo = |ativo| Perfil {
            nome: "Reunião".into(),
            programas: ["ms-teams.exe", "teams.exe", "zoom.exe"].map(Into::into).into(),
            ativo,
            ajustes: reuniao().as_object().cloned().unwrap(),
            ..Default::default()
        };
        let (mut intocado, mut em_uso) = (antigo(false), antigo(true));
        intocado.atualiza_exemplo();
        em_uso.atualiza_exemplo();
        assert_eq!((intocado.quando, em_uso.quando), (Quando::Microfone, Quando::NaFrente));
    }
}
