use super::memoria::Posta;
use super::Motor;
use crate::config::Config;
use crate::ia::{categoria, conteudo::VOZ, PRONTOS};
use b4_windows::{audio, sistema};
use serde_json::{json, Value};
use std::time::{Duration, Instant};

const FIRMEZA: Duration = Duration::from_secs(2);
const PAUSADO: Duration = Duration::from_secs(60);
const NOITE: [i8; 9] = [-3, -2, -1, 0, 0, 0, 0, -1, -2];
const BAIXINHO: [i8; 9] = [3, 2, 1, 0, 0, 0, 0, 1, 2];
const CALMA: [i8; 9] = [-1, 0, 0, 0, -1, -1, -2, -2, -2];
const RESERVA: &str = "reserva";
const ABAIXO: u8 = 25;
const ACIMA: u8 = 32;

#[derive(Debug, Clone, PartialEq)]
pub struct Alvo {
    pub nome: String,
    pub ajustes: Vec<(String, Value)>,
}

enum Reserva {
    Pronto(u8),
    Curva([i8; 9]),
}

#[derive(Default)]
pub struct Sintonia {
    pub alvo: Option<Alvo>,
    candidato: Option<(Option<Alvo>, Instant)>,
    solta: Option<String>,
    baixo: bool,
    tocou: Option<Instant>,
}

pub fn de_noite(hora: u8, inicio: u8, fim: u8) -> bool {
    if inicio <= fim {
        (inicio..fim).contains(&hora)
    } else {
        hora >= inicio || hora < fim
    }
}

pub fn soma(base: [i8; 9], mais: [i8; 9]) -> [i8; 9] {
    std::array::from_fn(|i| (base[i] + mais[i]).clamp(-10, 10))
}

fn da_curva(nome: String, curva: [i8; 9], outros: &[(&str, Value)]) -> Alvo {
    let mut ajustes: Vec<_> = outros.iter().map(|(k, v)| ((*k).to_string(), v.clone())).collect();
    ajustes.extend([("eq_bandas".to_string(), json!(curva)), ("eq".to_string(), json!(7))]);
    Alvo { nome, ajustes }
}

impl Motor {
    pub(super) fn usuario_mudou(&mut self, chave: &str) {
        self.perfis.usuario_mudou(chave);
        let juntas = matches!(chave, "eq" | "eq_bandas");
        if self.memoria.devolver {
            self.memoria.ajustes.retain(|k, _| if juntas { !matches!(k.as_str(), "eq" | "eq_bandas") } else { k != chave });
        }
        let antes = self.memoria.camada.len();
        self.memoria.camada.retain(|p| if juntas { !matches!(p.chave.as_str(), "eq" | "eq_bandas") } else { p.chave != chave });
        if self.memoria.camada.len() != antes {
            self.sintonia.solta = self.sintonia.alvo.as_ref().map(|a| a.nome.clone());
            self.memoria.salva();
        }
    }

    pub(super) fn sintonia_configurou(&mut self, antes: &Config) {
        let regras = |c: &Config| (c.auto_conteudo, c.auto_so_musica, c.auto_reserva.clone(), c.auto_volume, c.auto_hora, c.auto_hora_inicio, c.auto_hora_fim, c.auto_tabela.clone());
        if regras(antes) != regras(&self.config) {
            self.sintonia.solta = None;
        }
    }

    pub(super) fn categoria_agora(&self) -> Option<&str> {
        if !self.config.auto_conteudo {
            return None;
        }
        if self.som.em_uso.jogo {
            return Some("jogo");
        }
        let recente = self.sintonia.tocou.is_some_and(|t| t.elapsed() < PAUSADO);
        self.conteudo.achado.as_ref().filter(|_| recente).map(|a| a.categoria.as_str()).filter(|c| *c != "outro")
    }

    fn reserva(&self) -> Option<Reserva> {
        let (tipo, x) = self.config.auto_reserva.split_once(':')?;
        match tipo {
            "eq" => x.parse().ok().filter(|n| usize::from(*n) < PRONTOS.len()).map(Reserva::Pronto),
            "curva" => self.config.eq_salvos.iter().find(|c| c.nome == x).map(|c| Reserva::Curva(c.bandas)),
            _ => None,
        }
    }

    fn alvo_do_momento(&self) -> Option<Alvo> {
        let aqui = self.estado.multiponto.is_none_or(|m| m.aqui);
        if self.perfis.ativo.is_some() || !aqui {
            return None;
        }
        if self.foco.marcado.is_some() {
            let modo: Option<(&str, Value)> = self.estado.aceita_modo(1).then(|| ("modo", json!(1)));
            return Some(da_curva("foco".into(), CALMA, modo.as_slice()));
        }
        let c = self.categoria_agora().filter(|c| !self.config.auto_so_musica || !matches!(*c, "filme" | "jogo" | VOZ));
        let reserva = if self.config.auto_conteudo && c.is_none() { self.reserva() } else { None };
        let noite = self.config.auto_hora && de_noite(sistema::hora_local(), self.config.auto_hora_inicio, self.config.auto_hora_fim);
        let baixo = !noite && self.sintonia.baixo && self.config.auto_volume;
        if c.is_none() && !noite && !baixo {
            return reserva.map(|r| match r {
                Reserva::Pronto(n) => Alvo { nome: RESERVA.into(), ajustes: vec![("eq".into(), json!(n))] },
                Reserva::Curva(b) => da_curva(RESERVA.into(), b, &[]),
            });
        }
        let mut curva = match (c, reserva) {
            (Some(c), _) => self.config.auto_tabela.get(c).copied().or_else(|| categoria(c).map(|x| x.curva))?,
            (None, Some(Reserva::Curva(b))) => b,
            (None, Some(Reserva::Pronto(n))) => PRONTOS[usize::from(n)],
            (None, None) => self.curva_da_pessoa()?,
        };
        if noite {
            curva = soma(curva, NOITE);
        } else if baixo && c != Some(VOZ) {
            curva = soma(curva, BAIXINHO);
        }
        let nome = [c.or((self.config.auto_conteudo && !self.config.auto_reserva.is_empty()).then_some(RESERVA)), noite.then_some("noite"), baixo.then_some("baixo")].into_iter().flatten().collect::<Vec<_>>().join("+");
        let rapido: &[(&str, Value)] = if matches!(c, Some("filme" | "jogo")) { &[("baixa_latencia", Value::Bool(true))] } else { &[] };
        Some(da_curva(nome, curva, rapido))
    }

    pub(super) fn tique_sintonia(&mut self, agora: Instant) {
        if self.som.tocando.as_ref().is_some_and(|t| t.tocando) {
            self.sintonia.tocou = Some(agora);
        }
        let c = &self.config;
        let ligado = c.auto_conteudo || c.auto_hora || c.auto_volume || self.foco.marcado.is_some();
        if !ligado && self.memoria.camada.is_empty() {
            return;
        }
        if !self.estado.sincronizado || self.memoria.devolver || self.estado.multiponto.is_some_and(|m| m.em_chamada) {
            return;
        }
        if self.config.auto_volume {
            if let Some(v) = self.conexao.endereco.and_then(audio::volume_do_fone) {
                self.sintonia.baixo = v < if self.sintonia.baixo { ACIMA } else { ABAIXO };
            }
        }
        let alvo = self.alvo_do_momento();
        let nome = alvo.as_ref().map(|a| a.nome.as_str());
        if self.sintonia.solta.is_some() {
            if self.sintonia.solta.as_deref() == nome {
                return;
            }
            self.sintonia.solta = None;
        }
        if alvo == self.sintonia.alvo && (alvo.is_some() || self.memoria.camada.is_empty()) {
            self.sintonia.candidato = None;
            return;
        }
        match &self.sintonia.candidato {
            Some((c, t)) if *c == alvo => {
                if agora - *t >= FIRMEZA {
                    self.passa_para(alvo);
                }
            }
            _ => self.sintonia.candidato = Some((alvo, agora)),
        }
    }

    pub(super) fn tira_sintonia(&mut self) {
        self.passa_para(None);
    }

    fn passa_para(&mut self, alvo: Option<Alvo>) {
        self.sintonia.candidato = None;
        if alvo.is_none() && self.memoria.camada.is_empty() {
            self.sintonia.alvo = None;
            return;
        }
        crate::diario::escreve(&format!("som do momento: {}", alvo.as_ref().map_or("nenhum", |a| &a.nome)));
        let novos = alvo.as_ref().map(|a| a.ajustes.clone()).unwrap_or_default();
        let velhas = std::mem::take(&mut self.memoria.camada);
        for p in velhas.iter().filter(|p| novos.iter().all(|(k, _)| *k != p.chave)) {
            if !p.antes.is_null() && self.valor(&p.chave) == p.posto && p.antes != p.posto {
                self.ajusta(&p.chave, &p.antes);
            }
        }
        let postas: Vec<_> = novos
            .into_iter()
            .map(|(chave, posto)| {
                let antes = velhas.iter().find(|p| p.chave == chave).map_or_else(|| self.valor(&chave), |p| p.antes.clone());
                Posta { chave, antes, posto }
            })
            .collect();
        for p in &postas {
            if self.valor(&p.chave) != p.posto {
                self.ajusta(&p.chave, &p.posto);
            }
        }
        self.memoria.camada = postas;
        self.memoria.salva();
        self.sintonia.alvo = alvo;
        self.mudou = true;
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn a_noite_atravessa_a_meia_noite() {
        assert!([22, 23, 0, 6].iter().all(|h| de_noite(*h, 22, 7)));
        assert!(![7, 12, 21].iter().any(|h| de_noite(*h, 22, 7)));
        assert!(de_noite(1, 0, 6) && !de_noite(6, 0, 6) && !de_noite(5, 8, 8));
    }

    #[test]
    fn a_soma_nao_passa_do_limite_do_fone() {
        assert_eq!(soma([10; 9], BAIXINHO), [10; 9]);
        assert_eq!(soma([-9; 9], NOITE)[0], -10);
    }
}
