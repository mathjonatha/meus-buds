use b4_protocolo::Estado;
use serde::{Deserialize, Serialize};
use serde_json::{json, Map, Value};
use std::collections::{BTreeMap, BTreeSet};

const TENTATIVAS: u8 = 4;

pub type Itens = BTreeMap<String, Value>;

#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Camada {
    Chamada,
    Economia,
    Perfil,
    Rotina,
    Automatico,
}

const ORDEM: [Camada; 5] = [Camada::Chamada, Camada::Economia, Camada::Perfil, Camada::Rotina, Camada::Automatico];

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Preso {
    pub base: Option<Value>,
    pub posto: Option<Value>,
    pub falta: bool,
    pub vezes: u8,
}

pub struct Mudanca {
    pub camada: Camada,
    pub pedido: Itens,
    pub nome: Option<String>,
}

impl Mudanca {
    pub fn nova(camada: Camada, itens: impl IntoIterator<Item = (String, Value)>, nome: Option<String>) -> Self {
        let mut pedido: Itens = itens.into_iter().collect();
        if pedido.contains_key("eq_bandas") {
            pedido.entry("eq".into()).or_insert_with(|| json!(7));
        }
        Self { camada, pedido, nome }
    }
    pub fn sai(camada: Camada) -> Self {
        Self { camada, pedido: Itens::new(), nome: None }
    }
}

pub struct Agora {
    valores: Map<String, Value>,
    estado: Estado,
}

impl Agora {
    pub fn de(e: &Estado) -> Self {
        let valores = if e.sincronizado { json!(e.ajustes).as_object().cloned().unwrap_or_default() } else { Map::new() };
        Self { valores, estado: e.clone() }
    }
    fn valor(&self, k: &str) -> Option<&Value> {
        self.valores.get(k)
    }
    fn cabe(&self, k: &str, v: &Value) -> bool {
        k != "modo" || v.as_u64().is_some_and(|m| m == 0 || self.estado.aceita_modo(m as u8))
    }
    fn da(&self, k: &str, v: &Value) -> bool {
        self.valor(k).is_some_and(|a| a == v || self.cabe(k, v))
    }
}

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Pilha {
    camadas: BTreeMap<Camada, Itens>,
    nomes: BTreeMap<Camada, String>,
    soltos: BTreeMap<Camada, BTreeSet<String>>,
    presos: BTreeMap<String, Preso>,
}

fn juntas(k: &str) -> Vec<&str> {
    if matches!(k, "eq" | "eq_bandas") { vec!["eq", "eq_bandas"] } else { vec![k] }
}

fn em_ordem(mut escreve: Itens, agora: &Agora) -> Vec<(String, Value)> {
    if escreve.contains_key("eq_bandas") && !escreve.contains_key("eq") {
        if let Some(eq) = agora.valor("eq").filter(|v| **v != json!(7)) {
            escreve.insert("eq".into(), eq.clone());
        }
    }
    let mut l: Vec<_> = escreve.into_iter().collect();
    l.sort_by_key(|(k, _)| match k.as_str() {
        "modo" => 0,
        "eq_bandas" => 2,
        "eq" => 3,
        _ => 1,
    });
    l
}

impl Pilha {
    fn donas(&self, k: &str) -> Vec<Camada> {
        ORDEM.into_iter().filter(|c| self.camadas.get(c).is_some_and(|l| l.contains_key(k))).collect()
    }
    fn solta(&self, c: Camada, k: &str) -> bool {
        self.soltos.get(&c).is_some_and(|l| l.contains(k))
    }
    pub fn dona(&self, k: &str) -> Option<Camada> {
        self.donas(k).into_iter().find(|c| !self.solta(*c, k))
    }
    fn certo(&self, k: &str) -> Option<Value> {
        self.camadas[&self.dona(k)?].get(k).cloned()
    }
    pub fn tem(&self, c: Camada) -> bool {
        self.camadas.contains_key(&c)
    }
    pub fn vale(&self, c: Camada, k: &str, v: &Value) -> bool {
        self.dona(k) == Some(c) && self.camadas[&c].get(k) == Some(v)
    }
    pub fn vazia(&self) -> bool {
        self.camadas.is_empty() && self.presos.is_empty()
    }
    pub fn pede(&self, c: Camada, pedido: &Itens) -> bool {
        self.camadas.get(&c).map_or(pedido.is_empty(), |l| l == pedido)
    }
    pub fn falta(&self) -> bool {
        self.presos.values().any(|p| p.falta)
    }
    pub fn base(&self, k: &str) -> Option<Value> {
        let p = self.presos.get(k)?;
        p.base.clone().or_else(|| p.posto.as_ref().map(|_| Value::Null))
    }
    pub fn nome_solto(&self, c: Camada) -> Option<&str> {
        self.soltos.get(&c).filter(|l| !l.is_empty()).and_then(|_| self.nomes.get(&c)).map(String::as_str)
    }
    pub fn prende(&mut self, c: Camada) {
        self.soltos.remove(&c);
    }

    pub fn segura(&mut self, k: &str, v: &Value) -> bool {
        let vale = self.dona(k).is_some() || self.donas(k).is_empty();
        self.presos.get_mut(k).filter(|_| vale).map(|p| p.base = Some(v.clone())).is_some()
    }

    pub fn mao(&mut self, k: &str, v: &Value) {
        for j in juntas(k) {
            let donas = self.donas(j);
            if donas.is_empty() {
                self.presos.remove(j);
                continue;
            }
            let v = if j == k { Some(v.clone()) } else { (j == "eq").then(|| json!(7)) };
            if let (Some(p), Some(v)) = (self.presos.get_mut(j), v) {
                *p = Preso { base: Some(v.clone()), posto: Some(v), ..Default::default() };
            }
            for c in donas {
                self.soltos.entry(c).or_default().insert(j.into());
            }
        }
    }

    pub fn poe(&mut self, agora: &Agora, mudancas: Vec<Mudanca>) -> Vec<(String, Value)> {
        let mut tocados: BTreeSet<String> = self.presos.keys().filter(|k| self.donas(k).is_empty()).cloned().collect();
        for m in &mudancas {
            tocados.extend(self.camadas.get(&m.camada).into_iter().flat_map(|l| l.keys().cloned()));
            tocados.extend(m.pedido.keys().cloned());
        }
        for k in &tocados {
            self.percebe(k, agora);
        }
        let antes = self.clone();
        let na_chamada = antes.soltos.get(&Camada::Chamada).cloned().unwrap_or_default();
        let mexidas: Vec<_> = mudancas.iter().map(|m| m.camada).collect();
        for m in mudancas {
            let c = m.camada;
            if m.pedido.is_empty() {
                self.tira(c);
                continue;
            }
            if m.nome.is_none() || m.nome.as_ref() != self.nomes.get(&c) {
                let daqui: BTreeSet<_> = m.pedido.keys().filter(|k| c != Camada::Chamada && na_chamada.contains(*k)).cloned().collect();
                self.soltos.remove(&c);
                if !daqui.is_empty() {
                    self.soltos.insert(c, daqui);
                }
            }
            match m.nome {
                Some(n) => self.nomes.insert(c, n),
                None => self.nomes.remove(&c),
            };
            self.camadas.insert(c, m.pedido);
        }
        let mut escreve = Itens::new();
        for k in &tocados {
            self.acerta(k, &antes, &mexidas, agora, &mut escreve);
        }
        em_ordem(escreve, agora)
    }

    fn tira(&mut self, c: Camada) {
        self.camadas.remove(&c);
        self.nomes.remove(&c);
        self.soltos.remove(&c);
    }

    pub fn do_aparelho(&mut self, agora: &Agora, pedido: Vec<(String, Value)>) -> Vec<(String, Value)> {
        let mut escreve = Itens::new();
        for (k, v) in pedido {
            self.percebe(&k, agora);
            let donas = self.donas(&k);
            if donas.iter().any(|c| *c != Camada::Automatico && self.solta(*c, &k)) {
                continue;
            }
            let segura = self.dona(&k).is_some();
            if let Some(p) = self.presos.get_mut(&k) {
                if segura && p.posto.is_some() || !agora.da(&k, &v) {
                    p.base = Some(v);
                    continue;
                }
                if donas.is_empty() {
                    self.presos.remove(&k);
                } else if !segura {
                    *p = Preso { base: Some(v.clone()), posto: Some(v.clone()), ..Default::default() };
                }
            }
            if agora.da(&k, &v) && agora.valor(&k) != Some(&v) {
                escreve.insert(k, v);
            }
        }
        em_ordem(escreve, agora)
    }

    pub fn passa(&mut self, agora: &Agora) -> Vec<(String, Value)> {
        let mut escreve = Itens::new();
        let faltam: Vec<_> = self.presos.iter().filter(|(_, p)| p.falta).map(|(k, p)| (k.clone(), p.clone())).collect();
        for (k, p) in faltam {
            if self.donas(&k).is_empty() {
                self.devolve(&k, p, true, agora, &mut escreve);
            } else {
                let alvo = self.certo(&k).or_else(|| p.base.clone());
                self.aplica(&k, p, alvo, agora, &mut escreve);
            }
        }
        em_ordem(escreve, agora)
    }

    pub fn ficou(&mut self, anterior: &Self, escritos: &[(String, Value)], depois: &Agora) {
        for (k, v) in escritos {
            let lido = depois.valor(k);
            if lido == Some(v) {
                continue;
            }
            let de_novo = lido.is_none() || !depois.cabe(k, v);
            let era = anterior.presos.get(k);
            let firme = self.donas(k).iter().any(|c| *c != Camada::Chamada);
            match (self.presos.get_mut(k), era) {
                (None, Some(era)) if de_novo || lido == era.posto.as_ref() && era.vezes < TENTATIVAS => {
                    self.presos.insert(k.clone(), Preso { falta: true, vezes: era.vezes.saturating_add(1), ..era.clone() });
                }
                (None, _) => {}
                (Some(p), era) if de_novo && firme => {
                    p.posto = lido.cloned().or_else(|| era.and_then(|e| e.posto.clone())).or_else(|| p.posto.take());
                    p.falta = true;
                }
                (Some(p), _) if lido.is_some() => p.posto = lido.cloned(),
                _ => {}
            }
        }
    }

    pub fn desligou(&mut self) {
        let firmes: Vec<_> = self.presos.keys().filter(|k| self.donas(k).iter().any(|c| *c != Camada::Automatico)).cloned().collect();
        for k in firmes {
            self.presos.entry(k).or_default().falta = true;
        }
    }

    pub fn recomeca(&mut self, sem: &[Camada]) {
        sem.iter().for_each(|c| self.tira(*c));
        let faltam: Vec<_> = self.presos.keys().filter(|k| self.donas(k) != [Camada::Automatico]).cloned().collect();
        for k in faltam {
            self.presos.entry(k).or_default().falta = true;
        }
    }

    pub fn esquece(&mut self, c: Camada) {
        let so_dela: Vec<_> = self.presos.keys().filter(|k| self.donas(k) == [c]).cloned().collect();
        so_dela.iter().for_each(|k| drop(self.presos.remove(k)));
        self.tira(c);
    }

    pub fn adota(&mut self, c: Camada) {
        for k in self.camadas.get(&c).map(|l| l.keys().cloned().collect::<Vec<_>>()).unwrap_or_default() {
            if self.dona(&k) == Some(c) {
                if let Some(p) = self.presos.get_mut(&k).filter(|p| p.posto.is_some()) {
                    p.base.clone_from(&p.posto);
                }
            }
        }
    }

    pub fn entrega(&mut self, c: Camada) -> Vec<(String, Value)> {
        let minhas: Vec<_> = self.presos.iter().filter(|(k, _)| self.dona(k) == Some(c)).filter_map(|(k, p)| Some((k.clone(), p.base.clone()?))).collect();
        self.esquece(c);
        minhas
    }

    pub fn das_antigas(postas: impl IntoIterator<Item = (String, Value, Value)>) -> Self {
        let mut p = Self::default();
        for (k, antes, posto) in postas {
            p.camadas.entry(Camada::Automatico).or_default().insert(k.clone(), posto.clone());
            p.presos.insert(k, Preso { base: Some(antes).filter(|v| !v.is_null()), posto: Some(posto), ..Default::default() });
        }
        p
    }

    fn percebe(&mut self, k: &str, agora: &Agora) {
        let mudou = |s: &Self, k: &str| {
            let (Some(p), Some(atual)) = (s.presos.get(k), agora.valor(k)) else { return false };
            !p.falta && p.posto.as_ref().is_some_and(|x| x != atual && agora.cabe(k, x))
        };
        let grupo = juntas(k);
        if !grupo.iter().any(|j| mudou(self, j)) {
            return;
        }
        for j in grupo {
            let trocou = mudou(self, j);
            if let (true, Some(p), Some(atual)) = (trocou, self.presos.get_mut(j), agora.valor(j)) {
                p.base = Some(atual.clone());
                p.posto = Some(atual.clone());
            }
            for c in self.donas(j) {
                self.soltos.entry(c).or_default().insert(j.into());
            }
        }
    }

    fn aplica(&mut self, k: &str, p: Preso, alvo: Option<Value>, agora: &Agora, escreve: &mut Itens) {
        let novo = match (alvo, agora.valor(k)) {
            (Some(alvo), Some(atual)) if agora.da(k, &alvo) => {
                if *atual != alvo {
                    escreve.insert(k.into(), alvo.clone());
                }
                Preso { base: if p.posto.is_none() { Some(atual.clone()).filter(|v| !v.is_null()) } else { p.base }, posto: Some(alvo), ..Default::default() }
            }
            _ => Preso { falta: true, ..p },
        };
        self.presos.insert(k.into(), novo);
    }

    fn acerta(&mut self, k: &str, antes: &Self, mexidas: &[Camada], agora: &Agora, escreve: &mut Itens) {
        let p = self.presos.get(k).cloned();
        let donas = self.donas(k);
        if donas.is_empty() {
            let Some(p) = p else { return };
            let eram = antes.donas(k);
            if eram.iter().any(|c| antes.solta(*c, k)) {
                self.presos.remove(k);
            } else {
                self.devolve(k, p, eram != [Camada::Chamada], agora, escreve);
            }
            return;
        }
        let Some(dona) = self.dona(k) else {
            if let Some(p) = p {
                let base = p.base.clone();
                self.aplica(k, p, base, agora, escreve);
            }
            return;
        };
        let certo = self.certo(k);
        if dona == Camada::Chamada && mexidas.contains(&dona) {
            let v = certo.as_ref().unwrap_or(&Value::Null);
            if agora.da(k, v) && (p.is_some() || agora.valor(k) != Some(v)) {
                self.aplica(k, p.unwrap_or_default(), certo, agora, escreve);
            }
        } else if mexidas.iter().any(|c| *c <= dona) {
            self.aplica(k, p.unwrap_or_default(), certo, agora, escreve);
        } else if p.is_none() && donas != [Camada::Chamada] {
            let atual = agora.valor(k).cloned();
            self.presos.insert(k.into(), Preso { base: atual.clone().filter(|v| !v.is_null()), falta: atual.is_none(), posto: atual, ..Default::default() });
        }
    }

    fn devolve(&mut self, k: &str, p: Preso, espera: bool, agora: &Agora, escreve: &mut Itens) {
        self.presos.remove(k);
        let (Some(posto), Some(base)) = (&p.posto, &p.base) else { return };
        let atual = agora.valor(k);
        if atual == Some(posto) && agora.da(k, base) {
            if atual != Some(base) {
                escreve.insert(k.into(), base.clone());
            }
        } else if espera && (atual.is_none() || atual == Some(posto) || !agora.cabe(k, posto)) {
            self.presos.insert(k.into(), Preso { falta: true, ..p });
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;
    use b4_protocolo::{comando_de, Ajustes, Lugar};

    struct Ensaio {
        estado: Estado,
        pilha: Pilha,
        recusado: Option<String>,
    }

    fn itens(v: &Value) -> Vec<(String, Value)> {
        v.as_object().unwrap().iter().map(|(k, v)| (k.clone(), v.clone())).collect()
    }

    fn poe(e: &mut Estado, k: &str, v: &Value) {
        let mut a = json!(e.ajustes);
        a[k] = v.clone();
        e.ajustes = serde_json::from_value(a).unwrap();
    }

    impl Ensaio {
        fn novo(inicio: &Value) -> Self {
            let mut estado = Estado { sincronizado: true, lugar_e: Lugar::NoOuvido, lugar_d: Lugar::NoOuvido, ..Default::default() };
            itens(inicio).iter().for_each(|(k, v)| poe(&mut estado, k, v));
            Self { estado, pilha: Pilha::default(), recusado: None }
        }

        fn faz(&mut self, f: impl FnOnce(&mut Pilha, &Agora) -> Vec<(String, Value)>) {
            let antes = self.pilha.clone();
            let l = f(&mut self.pilha, &Agora::de(&self.estado));
            for (k, v) in l.iter().filter(|(k, _)| Some(k) != self.recusado.as_ref()) {
                comando_de(&mut self.estado, k, v).unwrap();
            }
            self.pilha.ficou(&antes, &l, &Agora::de(&self.estado));
        }

        fn passo(&mut self, p: &Map<String, Value>) {
            let (o, v) = p.iter().find(|(k, _)| *k != "mesma").unwrap();
            match o.as_str() {
                "aparelho" => self.faz(|p, a| p.do_aparelho(a, itens(v))),
                "mao" => itens(v).iter().for_each(|(k, v)| poe(&mut self.estado, k, v)),
                "recusa" => self.recusado = v.as_str().map(Into::into),
                "aceita" => self.recusado = None,
                "desconecta" => {
                    self.estado.sincronizado = false;
                    self.pilha.desligou();
                }
                "conecta" => {
                    self.estado.sincronizado = true;
                    self.faz(Pilha::passa);
                }
                "ouvido" => {
                    let l = |n| if v.as_u64().unwrap() > n { Lugar::NoOuvido } else { Lugar::Fora };
                    (self.estado.lugar_e, self.estado.lugar_d) = (l(0), l(1));
                    self.faz(Pilha::passa);
                }
                "passa" => self.faz(Pilha::passa),
                "reabre" => {
                    self.pilha = serde_json::from_value(json!(self.pilha)).unwrap();
                    self.pilha.recomeca(&[Camada::Chamada]);
                    self.faz(Pilha::passa);
                }
                "vale" => {
                    let a = json!(self.estado.ajustes);
                    itens(v).iter().for_each(|(k, v)| assert_eq!(a[k], *v, "{k}"));
                }
                "limpa" => assert_eq!(self.pilha, Pilha::default()),
                nome => {
                    let c = serde_json::from_value(json!(nome)).unwrap();
                    let nome = (c == Camada::Economia).then(|| "a".to_string());
                    self.faz(|p, a| p.poe(a, vec![Mudanca::nova(c, itens(v), nome)]));
                }
            }
        }
    }

    #[test]
    fn casos_iguais_aos_do_celular() {
        let casos: Vec<Value> = serde_json::from_str(include_str!("../../../nucleo/casos/camadas.json")).unwrap();
        assert!(casos.len() > 15);
        for c in casos {
            println!("{}", c["nome"]);
            let mut e = Ensaio::novo(&c["inicio"]);
            for p in c["passos"].as_array().unwrap() {
                println!("  {p}");
                e.passo(p.as_object().unwrap());
            }
        }
    }

    #[test]
    fn a_curva_e_o_pronto_andam_juntos() {
        let mut e = Ensaio::novo(&json!({"eq": 2, "eq_bandas": [1, 0, 0, 0, 0, 0, 0, 0, 0]}));
        let fone = e.estado.ajustes.clone();
        let curva = |n: i8| vec![("eq_bandas".to_string(), json!(vec![n; 9]))];
        e.faz(|p, a| p.poe(a, vec![Mudanca::nova(Camada::Automatico, curva(3), Some("a".into()))]));
        assert_eq!((e.estado.ajustes.eq, e.estado.ajustes.eq_bandas), (7, Some([3; 9])));
        e.faz(|p, a| p.poe(a, vec![Mudanca::nova(Camada::Rotina, [("eq".to_string(), json!(4))], None)]));
        e.faz(|p, a| p.poe(a, vec![Mudanca::nova(Camada::Automatico, curva(5), Some("b".into()))]));
        assert_eq!(e.estado.ajustes.eq, 4, "a curva que muda por baixo não derruba o pronto da rotina");
        e.faz(|p, a| p.poe(a, vec![Mudanca::sai(Camada::Rotina)]));
        assert_eq!((e.estado.ajustes.eq, e.estado.ajustes.eq_bandas), (7, Some([5; 9])));
        poe(&mut e.estado, "eq", &json!(1));
        e.faz(|p, a| p.poe(a, vec![Mudanca::sai(Camada::Automatico)]));
        assert_eq!(e.estado.ajustes.eq, 1, "mudou no celular: fica");
        let mut e = Ensaio::novo(&json!({"eq": 2, "eq_bandas": [1, 0, 0, 0, 0, 0, 0, 0, 0]}));
        e.faz(|p, a| p.poe(a, vec![Mudanca::nova(Camada::Perfil, curva(3), None)]));
        e.faz(|p, a| p.poe(a, vec![Mudanca::sai(Camada::Perfil)]));
        assert_eq!(e.estado.ajustes, fone);
        assert_eq!(e.pilha, Pilha::default());
    }

    #[test]
    fn a_mao_pelo_app_vale_na_hora() {
        let mut e = Ensaio::novo(&json!({"modo": 1, "conversa": true}));
        e.faz(|p, a| p.poe(a, vec![Mudanca::nova(Camada::Economia, itens(&json!({"modo": 0, "conversa": false})), None)]));
        e.pilha.mao("modo", &json!(0));
        e.faz(|p, a| p.poe(a, vec![Mudanca::sai(Camada::Economia)]));
        assert_eq!((e.estado.ajustes.modo, e.estado.ajustes.conversa), (0, true), "escolheu desligar: não volta a ligar");
    }

    #[test]
    fn sem_curva_conhecida_nao_ha_o_que_devolver() {
        let mut e = Ensaio::novo(&json!({"eq": 2}));
        e.faz(|p, a| p.poe(a, vec![Mudanca::nova(Camada::Automatico, [("eq_bandas".to_string(), json!(vec![1; 9]))], None)]));
        e.faz(|p, a| p.poe(a, vec![Mudanca::sai(Camada::Automatico)]));
        assert_eq!(e.estado.ajustes, Ajustes { eq: 2, eq_bandas: Some([1; 9]), ..Default::default() });
    }
}
