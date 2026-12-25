use super::Motor;
use crate::config::Config;
use crate::{arquivos, diario};
use serde::{Deserialize, Serialize};
use serde_json::{json, Map, Value};
use std::collections::BTreeMap;

const ARQUIVO: &str = "antes_da_ia.json";
const LISTAS: [&str; 4] = ["ambiente_perfis", "perfis", "eq_salvos", "atalhos"];
const DO_APARELHO: [&str; 3] = ["endereco", "porta_troca", "dono"];
const TENTATIVAS: u8 = 4;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Posta {
    pub chave: String,
    pub antes: Value,
    pub posto: Value,
}

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Memoria {
    pub devolver: bool,
    pub ajustes: BTreeMap<String, Value>,
    pub config: BTreeMap<String, Value>,
    pub itens: BTreeMap<String, BTreeMap<String, Value>>,
    pub ordem: BTreeMap<String, Vec<String>>,
    pub camada: Vec<Posta>,
    pub novos: BTreeMap<String, Value>,
    pub sem_estilo: Option<(Value, Value)>,
    pub curva: Option<Value>,
    #[serde(skip)]
    tentativas: u8,
}

fn itens(v: &Value) -> Vec<(String, Value)> {
    match v {
        Value::Object(o) => o.iter().map(|(k, v)| (k.clone(), v.clone())).collect(),
        Value::Array(l) => l.iter().filter_map(|i| Some((i["nome"].as_str()?.to_string(), i.clone()))).collect(),
        _ => Vec::new(),
    }
}

fn monta(modelo: &Value, l: Vec<(String, Value)>) -> Value {
    if modelo.is_object() {
        Value::Object(l.into_iter().collect())
    } else {
        l.into_iter().map(|(_, v)| v).collect()
    }
}

fn objeto(c: &Config) -> Map<String, Value> {
    json!(c).as_object().cloned().unwrap_or_default()
}

impl Memoria {
    pub fn carrega() -> Self {
        arquivos::le(ARQUIVO).unwrap_or_default()
    }

    pub fn da_ia(&self) -> bool {
        !(self.ajustes.is_empty() && self.config.is_empty() && self.itens.is_empty() && self.novos.is_empty())
    }

    pub fn vazia(&self) -> bool {
        !self.da_ia() && self.camada.is_empty() && self.sem_estilo.is_none()
    }

    pub fn salva(&self) {
        if self.vazia() {
            arquivos::apaga(ARQUIVO);
        } else {
            arquivos::grava(ARQUIVO, self);
        }
    }

    pub fn anota_ajuste(&mut self, chave: &str, era: Value) {
        if self.devolver {
            let era = self.ajustes.remove(chave).unwrap_or(era);
            self.novos.entry(chave.into()).or_insert(era);
        } else {
            self.ajustes.entry(chave.into()).or_insert(era);
        }
    }

    pub fn anota_config(&mut self, antes: &Config, depois: &Config) {
        let (antes, depois) = (objeto(antes), objeto(depois));
        for (k, era) in antes {
            let ficou = &depois[&k];
            if *ficou == era || k == "ia_ativa" || DO_APARELHO.contains(&k.as_str()) {
                continue;
            }
            if !LISTAS.contains(&k.as_str()) {
                self.config.entry(k).or_insert(era);
                continue;
            }
            let (era, ficou) = (itens(&era), itens(ficou));
            self.ordem.entry(k.clone()).or_insert_with(|| era.iter().map(|(n, _)| n.clone()).collect());
            let anotados = self.itens.entry(k).or_default();
            let novos = ficou.iter().filter(|(n, _)| era.iter().all(|(x, _)| x != n)).map(|(n, _)| (n, &Value::Null));
            let mexidos = era.iter().filter(|(n, v)| ficou.iter().all(|(x, y)| (x, y) != (n, v))).map(|(n, v)| (n, v));
            for (n, v) in novos.chain(mexidos) {
                anotados.entry(n.clone()).or_insert_with(|| v.clone());
            }
        }
    }

    pub fn config_de_antes(&self, atual: &Config) -> Config {
        let agora = objeto(atual);
        let mut partes: Map<String, Value> = self.config.clone().into_iter().collect();
        for (lista, anotados) in &self.itens {
            let mut l = itens(&agora[lista]);
            for (n, v) in anotados {
                let onde = l.iter().position(|(x, _)| x == n);
                match (onde, v.is_null()) {
                    (Some(i), true) => drop(l.remove(i)),
                    (Some(i), false) => l[i].1 = v.clone(),
                    (None, false) => l.push((n.clone(), v.clone())),
                    (None, true) => {}
                }
            }
            let ordem = self.ordem.get(lista).cloned().unwrap_or_default();
            l.sort_by_key(|(n, _)| ordem.iter().position(|x| x == n).unwrap_or(usize::MAX));
            partes.insert(lista.clone(), monta(&agora[lista], l));
        }
        atual.junta(Value::Object(partes)).unwrap_or_else(|_| atual.clone())
    }

    fn faltam(&self, valor: impl Fn(&str) -> Value) -> Vec<(String, Value)> {
        let mut l: Vec<_> = self.ajustes.iter().filter(|(k, v)| !v.is_null() && valor(k) != **v).map(|(k, v)| (k.clone(), v.clone())).collect();
        l.sort_by_key(|(k, _)| match k.as_str() {
            "modo" => 0,
            "eq_bandas" => 2,
            "eq" => 3,
            _ => 1,
        });
        l
    }
}

impl Motor {
    pub(super) fn base(&self, chave: &str) -> Value {
        let da_camada = self.memoria.camada.iter().find(|p| p.chave == chave).map(|p| p.antes.clone());
        da_camada.or_else(|| self.perfis.antes_de(chave)).unwrap_or_else(|| self.valor(chave))
    }

    pub(super) fn curva_da_pessoa(&self) -> Option<[i8; 9]> {
        match self.base("eq").as_u64()? {
            7 => serde_json::from_value(self.base("eq_bandas")).ok(),
            n => crate::ia::PRONTOS.get(n as usize).copied(),
        }
    }

    pub(super) fn dono_da_curva(&self) -> Option<&'static str> {
        let a = &self.estado.ajustes;
        let agora = json!(a.eq_bandas);
        let da_camada = self.memoria.camada.iter().any(|p| p.chave == "eq_bandas" && p.posto == agora);
        let da_ia = self.config.ia_ativa && (da_camada || self.memoria.curva.as_ref() == Some(&agora));
        if a.eq != 7 {
            return None;
        }
        da_ia.then_some("ia").or_else(|| da_camada.then_some("auto")).or_else(|| crate::ia::Estilo::da_curva(&agora).map(|_| "estilo"))
    }

    pub(super) fn ajusta_pela_ia(&mut self, chave: &str, v: &Value) {
        if self.estado.sincronizado {
            let juntas: &[&str] = if matches!(chave, "eq" | "eq_bandas") { &["eq", "eq_bandas"] } else { &[chave] };
            for k in juntas {
                let era = self.base(k);
                self.memoria.anota_ajuste(k, era);
            }
            self.memoria.salva();
        }
        self.usuario_mudou(chave);
        if chave == "eq_bandas" {
            self.memoria.curva = Some(v.clone());
            self.memoria.salva();
        }
        self.ajusta(chave, v);
    }

    pub(super) fn configura_pela_ia(&mut self, partes: Value) -> Result<(), String> {
        let nova = self.config.junta(partes)?;
        self.memoria.anota_config(&self.config, &nova);
        self.memoria.salva();
        let antes = self.adota(nova);
        self.daqui_configurou(&antes);
        Ok(())
    }

    pub(super) fn devolve_o_que_a_ia_mudou(&mut self) {
        if !self.memoria.da_ia() {
            return;
        }
        diario::escreve("IA: devolvendo as configurações de antes");
        for p in std::mem::take(&mut self.memoria.camada) {
            self.memoria.ajustes.entry(p.chave).or_insert(p.antes);
        }
        for (k, v) in std::mem::take(&mut self.memoria.novos) {
            self.memoria.ajustes.entry(k).or_insert(v);
        }
        self.memoria.curva = None;
        self.sintonia = Default::default();
        let nova = self.memoria.config_de_antes(&self.config);
        self.memoria.config.clear();
        self.memoria.itens.clear();
        self.memoria.ordem.clear();
        self.memoria.devolver = !self.memoria.ajustes.is_empty();
        self.memoria.tentativas = 0;
        let antes = self.adota(nova);
        self.daqui_configurou(&antes);
        self.memoria.salva();
        self.mudou = true;
    }

    pub(super) fn tique_memoria(&mut self) {
        if !self.memoria.devolver || !self.estado.sincronizado || self.envio.tem_fila() || self.envio.ocupado_por_ajuste() {
            return;
        }
        let do_perfil: Vec<_> = self.memoria.ajustes.iter().map(|(k, v)| (k.clone(), v.clone())).collect();
        for (k, v) in do_perfil {
            if self.perfis.segura(&k, &v) {
                self.memoria.ajustes.remove(&k);
            }
        }
        let faltam = self.memoria.faltam(|k| self.valor(k));
        let espera_o_ouvido = faltam.iter().any(|(k, v)| k == "modo" && !v.as_u64().is_some_and(|m| self.estado.aceita_modo(m as u8)));
        let agora: Vec<_> = faltam.into_iter().filter(|(k, _)| k != "modo" || !espera_o_ouvido).collect();
        if agora.is_empty() || self.memoria.tentativas >= TENTATIVAS {
            if espera_o_ouvido {
                return self.memoria.ajustes.retain(|k, _| k == "modo");
            }
            diario::escreve(if agora.is_empty() { "IA: tudo voltou ao que era" } else { "IA: o fone recusou parte da volta" });
            self.memoria.devolver = false;
            self.memoria.ajustes = std::mem::take(&mut self.memoria.novos);
            if self.estilo_agora().is_none() {
                self.memoria.sem_estilo = None;
            }
            self.memoria.salva();
            self.refaz_haste();
            self.mudou = true;
            return;
        }
        self.memoria.tentativas += 1;
        for (k, v) in agora {
            self.ajusta(&k, &v);
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;
    use crate::config::{EqSalvo, Perfil};

    fn mexe(m: &mut Memoria, c: &Config, partes: Value) -> Config {
        let n = c.junta(partes).unwrap();
        m.anota_config(c, &n);
        n
    }

    #[test]
    fn tudo_o_que_a_ia_mudou_volta_identico() {
        let mut c = Config::default();
        c.eq_salvos = ["A", "B", "C"].map(|n| EqSalvo { nome: n.into(), bandas: [1; 9] }).into();
        c.atalhos.insert("ruido".into(), "Ctrl+Alt+N".into());
        let (antes, mut m) = (c.clone(), Memoria::default());
        c = mexe(&mut m, &c, json!({"tema": "light", "alerta_bateria": 40}));
        c = mexe(&mut m, &c, json!({"tema": "", "atalhos": {"eq": "Ctrl+Alt+E"}}));
        c = mexe(&mut m, &c, json!({"eq_salvos": [{"nome": "C", "bandas": [2, 2, 2, 2, 2, 2, 2, 2, 2]}, {"nome": "Z", "bandas": [0, 0, 0, 0, 0, 0, 0, 0, 0]}]}));
        c = mexe(&mut m, &c, json!({"perfis": []}));
        assert_ne!(c, antes);
        assert_eq!(m.config_de_antes(&c), antes);
    }

    #[test]
    fn o_que_a_pessoa_criou_no_meio_tempo_fica() {
        let (c, mut m) = (Config::default(), Memoria::default());
        let mut n = mexe(&mut m, &c, json!({"perfis": [{"nome": "Da IA"}], "tema": "light"}));
        n.perfis.push(Perfil { nome: "Meu".into(), ..Default::default() });
        n.cor = "gelo".into();
        let volta = m.config_de_antes(&n);
        let nomes: Vec<_> = volta.perfis.iter().map(|p| p.nome.as_str()).collect();
        assert_eq!(nomes, ["Reunião", "Música", "Jogo", "Meu"]);
        assert_eq!((volta.tema.as_str(), volta.cor.as_str()), ("dark", "gelo"));
    }

    #[test]
    fn a_volta_poe_o_modo_antes_e_o_equalizador_por_ultimo() {
        let m = Memoria { ajustes: [("eq", json!(2)), ("eq_bandas", json!([0])), ("modo", json!(1)), ("sirene", json!(true)), ("nivel_anc", json!(3))].map(|(k, v)| (k.into(), v)).into(), ..Default::default() };
        let l: Vec<_> = m.faltam(|k| if k == "nivel_anc" { json!(3) } else { json!(null) }).into_iter().map(|(k, _)| k).collect();
        assert_eq!(l, ["modo", "sirene", "eq_bandas", "eq"]);
    }

    #[test]
    fn o_que_e_do_aparelho_nao_entra_e_a_tabela_da_ia_volta() {
        let (c, mut m) = (Config::default(), Memoria::default());
        mexe(&mut m, &c, json!({"ia_ativa": true, "endereco": 9}));
        assert!(m.vazia());
        let n = mexe(&mut m, &c, json!({"auto_hora": true, "auto_tabela": {"rock": [1, 1, 1, 1, 1, 1, 1, 1, 1]}}));
        assert_eq!(m.config_de_antes(&n), c);
    }
}
