use serde::{Deserialize, Serialize};
use serde_json::{Map, Value};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize, Default)]
#[serde(rename_all = "snake_case")]
pub enum Quando {
    #[default]
    NaFrente,
    Aberto,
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
    pub fn vale_para(&self, na_frente: Option<&str>, abertos: &[String]) -> bool {
        self.ativo
            && match self.quando {
                Quando::NaFrente => na_frente.is_some_and(|e| self.programas.iter().any(|p| p == e)),
                Quando::Aberto => self.programas.iter().any(|p| abertos.contains(p)),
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
            p("Reunião", &["ms-teams.exe", "teams.exe", "zoom.exe"], Quando::NaFrente, serde_json::json!({"modo": 2, "propria_voz": true})),
            p("Música", &["spotify.exe"], Quando::NaFrente, serde_json::json!({"modo": 1})),
            p("Jogo", &["steam.exe"], Quando::NaFrente, serde_json::json!({"modo": 1, "baixa_latencia": true})),
        ]
    }
}
