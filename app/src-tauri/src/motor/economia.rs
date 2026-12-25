use super::pilha::{Camada, Itens, Mudanca, Pilha};
use super::{Cartao, Motor};
use b4_idioma::{com, marca, tr};
use serde::{Deserialize, Serialize};
use serde_json::{json, Value};
use std::time::Instant;

const FOLGA: u8 = 10;
const FIRMEZA: f64 = 10.0;
const NOME: &str = "economia";
const SENSOR: &str = "sensor";
const ITENS: [(&str, &str, &str); 6] = [
    ("ruido", "modo", marca("Controle de ruído")),
    ("voz", "conversa", marca("Detectar minha voz")),
    ("volume", "volume_adaptativo", marca("Volume adaptativo")),
    ("espacial", "espacial", marca("Áudio 360")),
    (SENSOR, "", marca("Gestos de cabeça e postura")),
    ("sirene", "sirene", marca("Detectar sirenes")),
];

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Economizando {
    pub ativa: bool,
    pub adiada: bool,
}

#[derive(Default)]
pub struct Vigia {
    desde: Option<f64>,
    nivel: Option<u8>,
}

pub struct Escolha<'a> {
    pub ligada: bool,
    pub nivel: u8,
    pub itens: &'a [String],
}

#[derive(Debug, Clone, Serialize)]
pub struct Situacao {
    pub ativa: bool,
    pub itens: String,
}

pub fn itens_padrao() -> Vec<String> {
    ITENS.iter().filter(|i| i.0 != "sirene").map(|i| i.0.into()).collect()
}

pub fn itens_certos(l: &[String]) -> Vec<String> {
    ITENS.iter().filter(|i| l.iter().any(|x| x == i.0)).map(|i| i.0.into()).collect()
}

fn desligado(chave: &str) -> Value {
    if chave == "modo" { json!(0) } else { json!(false) }
}

impl Escolha<'_> {
    fn vai_entrar(&self, s: Economizando, menor: Option<u8>, em_chamada: bool) -> bool {
        self.ligada && !self.itens.is_empty() && !s.ativa && !s.adiada && !em_chamada && menor.is_some_and(|m| m <= self.nivel)
    }

    fn tem(&self, id: &str) -> bool {
        self.itens.iter().any(|i| i == id)
    }

    fn pedido(&self) -> Itens {
        ITENS.iter().filter(|i| !i.1.is_empty() && self.tem(i.0)).map(|i| (i.1.to_string(), desligado(i.1))).collect()
    }

    fn poupados(&self, p: &Pilha, usa_sensor: bool) -> Vec<&'static str> {
        let estava_ligado = |k: &str| p.dona(k) == Some(Camada::Economia) && p.base(k).is_some_and(|b| !b.is_null() && b != desligado(k));
        ITENS.iter().filter(|i| self.tem(i.0) && if i.0 == SENSOR { usa_sensor } else { estava_ligado(i.1) }).map(|i| i.2).collect()
    }
}

impl Vigia {
    pub fn passo(&mut self, s: Economizando, c: &Escolha, menor: Option<u8>, em_chamada: bool, t: f64) -> Economizando {
        let outro_nivel = self.nivel.replace(c.nivel).is_some_and(|n| n != c.nivel);
        let inicio = self.desde.take();
        let folgou = menor.is_some_and(|m| m > c.nivel.saturating_add(FOLGA) || outro_nivel && m > c.nivel);
        if !c.ligada || c.itens.is_empty() || folgou {
            return Economizando::default();
        }
        if !c.vai_entrar(s, menor, em_chamada) {
            return s;
        }
        if inicio.is_some_and(|i| t - i >= FIRMEZA) {
            return Economizando { ativa: true, ..s };
        }
        self.desde = inicio.or(Some(t));
        s
    }
}

impl Motor {
    fn escolha_da_economia(&self) -> Escolha<'_> {
        Escolha { ligada: self.config.economia_ligada, nivel: self.config.economia_nivel, itens: &self.config.economia_itens }
    }

    fn em_chamada(&self) -> bool {
        self.estado.multiponto.is_some_and(|m| m.em_chamada)
    }

    pub(super) fn economia_vai_entrar(&self) -> bool {
        self.escolha_da_economia().vai_entrar(self.memoria.economia, self.estado.menor_carga(), self.em_chamada())
    }

    pub(super) fn poupa_sensor(&self) -> bool {
        self.memoria.economia.ativa && self.escolha_da_economia().tem(SENSOR)
    }

    fn economizados(&self) -> String {
        let l = self.escolha_da_economia().poupados(&self.memoria.pilha, self.config.gestos_cabeca || self.config.postura);
        l.into_iter().map(tr).collect::<Vec<_>>().join(", ")
    }

    pub(super) fn frase_da_economia(&self) -> Option<String> {
        self.memoria.economia.ativa.then(|| match self.economizados() {
            l if l.is_empty() => tr("Economia ligada").into(),
            l => com(tr("Economia ligada. Desligado: {0}"), &[&l]),
        })
    }

    pub(super) fn situacao_da_economia(&self) -> Situacao {
        let ativa = self.memoria.economia.ativa;
        Situacao { ativa, itens: if ativa { self.economizados() } else { String::new() } }
    }

    pub(super) fn tique_economia(&mut self, agora: Instant) {
        if !self.estado.sincronizado {
            return;
        }
        let (antes, menor, em_chamada) = (self.memoria.economia, self.estado.menor_carga(), self.em_chamada());
        let t = agora.duration_since(self.inicio).as_secs_f64();
        let mut vigia = std::mem::take(&mut self.vigia);
        let novo = vigia.passo(antes, &self.escolha_da_economia(), menor, em_chamada, t);
        self.vigia = vigia;
        self.economiza(novo);
        if novo.ativa && !antes.ativa {
            self.avisa_bateria();
        } else {
            self.confere_bateria();
        }
    }

    pub(super) fn economia_configurou(&mut self, antes: &crate::config::Config) {
        if self.memoria.economia.ativa && antes.economia_itens != self.config.economia_itens {
            self.economiza(self.memoria.economia);
        }
    }

    pub(super) fn adia_economia(&mut self) {
        if self.memoria.economia.ativa {
            self.economiza(Economizando { ativa: false, adiada: true });
        }
    }

    fn economiza(&mut self, novo: Economizando) {
        let antes = std::mem::replace(&mut self.memoria.economia, novo);
        if antes.ativa != novo.ativa {
            crate::diario::escreve(if novo.ativa { "economia ligada" } else { "economia desligada" });
        }
        let pedido = if novo.ativa { self.escolha_da_economia().pedido() } else { Itens::new() };
        if !self.memoria.pilha.pede(Camada::Economia, &pedido) {
            let nome = (!pedido.is_empty()).then(|| NOME.into());
            self.empilha(vec![Mudanca::nova(Camada::Economia, pedido, nome)]);
        }
        if antes != novo {
            self.memoria.salva();
            self.mudou = true;
        }
    }

    pub(super) fn avisa_bateria(&mut self) {
        self.regras.avisou_bateria = true;
        let e = &self.estado;
        let c = Cartao::Bateria { e: e.bateria_e, d: e.bateria_d, estojo: e.bateria_estojo, economia: self.frase_da_economia() };
        self.saida.cartao(&c, &self.config);
        self.fila.ocupa(&c, Instant::now());
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn casos_iguais_aos_do_celular() {
        let casos: Vec<Value> = serde_json::from_str(include_str!("../../../nucleo/casos/economia.json")).unwrap();
        let padrao = itens_padrao();
        for c in casos {
            let (mut v, mut s) = (Vigia::default(), Economizando::default());
            for p in c["passos"].as_array().unwrap() {
                let sim = |k: &str, padrao: bool| p[k].as_bool().unwrap_or(padrao);
                if sim("adia", false) {
                    s = Economizando { ativa: false, adiada: true };
                }
                let itens: &[String] = if p["itens"].is_null() { &padrao } else { &[] };
                let e = Escolha { ligada: sim("ligada", true), nivel: p["nivel"].as_u64().unwrap_or(20) as u8, itens };
                s = v.passo(s, &e, p["menor"].as_u64().map(|m| m as u8), sim("chamada", false), p["t"].as_f64().unwrap());
                assert_eq!(s.ativa, sim("ativa", false), "{} {p}", c["nome"]);
            }
        }
    }

    #[test]
    fn itens_desconhecidos_saem_e_a_ordem_e_uma_so() {
        assert_eq!(itens_certos(&["sirene", "x", "ruido", "ruido"].map(String::from)), ["ruido", "sirene"]);
        assert_eq!(itens_padrao(), ["ruido", "voz", "volume", "espacial", "sensor"]);
    }
}
