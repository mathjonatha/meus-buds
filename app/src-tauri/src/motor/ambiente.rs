use super::{Evento, Motor};
use crate::config::Config;
use b4_idioma::tr;
use b4_windows::audio::{Ambiente, Som};
use serde::{Deserialize, Serialize};
use serde_json::Value;
use std::collections::BTreeMap;
use std::path::PathBuf;
use std::sync::{Arc, LazyLock};
use std::time::{Duration, Instant, SystemTime, UNIX_EPOCH};

pub const JUNTOS: usize = 5;
const PERFIS: usize = 40;
const NOME: usize = 30;
const DESPEDIDA: Duration = Duration::from_secs(30);
const PARA: Duration = Duration::from_millis(1500);
const FORA: Duration = Duration::from_secs(20);

#[derive(Debug, Clone, Deserialize)]
struct Item {
    id: String,
    bytes: Option<u64>,
}

static GRAVADOS: LazyLock<BTreeMap<String, bool>> = LazyLock::new(|| {
    let l: Vec<Item> = serde_json::from_str(include_str!("../../../ui/sons/catalogo.json")).expect("sons/catalogo.json");
    l.into_iter().map(|i| (i.id, i.bytes.is_some())).collect()
});

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Mistura {
    pub nome: String,
    pub sons: Vec<String>,
}

pub fn misturas_prontas() -> Vec<Mistura> {
    serde_json::from_str(include_str!("../../../ui/sons/perfis.json")).expect("sons/perfis.json")
}

pub fn misturas_certas(l: &[Mistura]) -> Vec<Mistura> {
    let mut v: Vec<Mistura> = Vec::new();
    for m in l {
        let nome: String = m.nome.trim().chars().filter(|c| !c.is_control()).take(NOME).collect();
        let sons = conhecidos(&m.sons);
        if !nome.is_empty() && !sons.is_empty() && v.len() < PERFIS && v.iter().all(|x| x.nome != nome) {
            v.push(Mistura { nome, sons });
        }
    }
    v
}

pub enum Aviso {
    Prontos(u32, Vec<Arc<Som>>, bool),
    Acabou(u32, bool),
}

#[derive(Default)]
pub struct Estado {
    toca: Option<Ambiente>,
    sons: Vec<Arc<Som>>,
    ligado: bool,
    carregando: bool,
    vez: u32,
    saida: u32,
    ate: Option<(Instant, u64)>,
    descendo: bool,
    no_fone: bool,
    esperando: bool,
    fora_desde: Option<Instant>,
}

#[derive(Debug, Clone, Serialize)]
pub struct Situacao {
    pub ligado: bool,
    pub carregando: bool,
    pub esperando: bool,
    pub fim: Option<u64>,
}

pub fn conhecidos(l: &[String]) -> Vec<String> {
    let mut v: Vec<String> = Vec::new();
    for s in l.iter().filter(|s| GRAVADOS.contains_key(*s)) {
        if !v.contains(s) && v.len() < JUNTOS {
            v.push(s.clone());
        }
    }
    v
}

fn pasta() -> PathBuf {
    #[cfg(debug_assertions)]
    return PathBuf::from(env!("CARGO_MANIFEST_DIR")).join("../../web/sons");
    #[cfg(not(debug_assertions))]
    std::env::current_exe().ok().and_then(|e| Some(e.parent()?.join("sons"))).unwrap_or_default()
}

fn traz(id: &str) -> Option<Arc<Som>> {
    if *GRAVADOS.get(id)? {
        Som::do_arquivo(id, &pasta().join(format!("{id}.m4a"))).map(Arc::new)
    } else {
        Som::gerado(id).map(Arc::new)
    }
}

impl Motor {
    pub(super) fn situacao_do_ambiente(&self) -> Situacao {
        let a = &self.ambiente;
        Situacao { ligado: a.ligado, carregando: a.carregando, esperando: a.esperando, fim: a.ate.map(|t| t.1) }
    }

    pub(super) fn ambiente(&mut self, pedido: &str) {
        match pedido {
            "sim" => self.liga_ambiente(),
            "nao" => self.desliga_ambiente(PARA),
            _ if self.ambiente.ligado => self.desliga_ambiente(PARA),
            _ => self.liga_ambiente(),
        }
    }

    pub(super) fn toca_mistura(&mut self, nome: &str) {
        let Some(m) = self.config.ambiente_perfis.iter().find(|m| m.nome == nome).cloned() else {
            return self.erro("ambiente", tr("Não encontrei esse perfil de som."));
        };
        let nova = Config { ambiente_sons: m.sons, ..self.config.clone() };
        self.adota(nova);
        if !self.ambiente.ligado {
            self.liga_ambiente();
        }
    }

    fn liga_ambiente(&mut self) {
        if self.config.ambiente_sons.is_empty() {
            return self.erro("ambiente", tr("Escolha um som primeiro."));
        }
        self.ambiente.ligado = true;
        self.ambiente.esperando = false;
        self.ambiente.fora_desde = None;
        self.marca_o_fim();
        self.carrega_sons();
        crate::diario::escreve(&format!("som de ambiente: {}", self.config.ambiente_sons.join(", ")));
    }

    fn marca_o_fim(&mut self) {
        let dura = Duration::from_secs(u64::from(self.config.ambiente_minutos) * 60);
        let fim = (SystemTime::now() + dura).duration_since(UNIX_EPOCH).map_or(0, |t| t.as_secs());
        self.ambiente.ate = (!dura.is_zero()).then(|| (Instant::now() + dura, fim));
        if std::mem::take(&mut self.ambiente.descendo) {
            if let Some(t) = &self.ambiente.toca {
                t.continua();
            }
        }
        self.mudou = true;
    }

    fn carrega_sons(&mut self) {
        self.ambiente.vez += 1;
        self.ambiente.carregando = true;
        self.mudou = true;
        let (vez, tx, quer, tem) = (self.ambiente.vez, self.tx.clone(), self.config.ambiente_sons.clone(), self.ambiente.sons.clone());
        std::thread::spawn(move || {
            b4_windows::inicia_com();
            let l: Vec<_> = quer.iter().filter_map(|id| tem.iter().find(|s| s.id == *id).cloned().or_else(|| traz(id))).collect();
            let faltou = l.len() < quer.len();
            let _ = tx.send(Evento::Ambiente(Aviso::Prontos(vez, l, faltou)));
        });
    }

    fn toca_ambiente(&mut self) {
        let endereco = self.conexao.endereco.filter(|_| self.conexao.ligado);
        self.solta_saida();
        let (saida, tx) = (self.ambiente.saida, self.tx.clone());
        self.ambiente.no_fone = endereco.is_some();
        let fim = move |caiu| drop(tx.send(Evento::Ambiente(Aviso::Acabou(saida, caiu))));
        #[cfg(not(test))]
        {
            self.ambiente.toca = Some(Ambiente::comeca(self.ambiente.sons.clone(), self.config.ambiente_volume, endereco, fim));
        }
        #[cfg(test)]
        drop(fim);
    }

    fn solta_saida(&mut self) {
        self.ambiente.toca = None;
        self.ambiente.saida += 1;
    }

    fn desliga_ambiente(&mut self, tempo: Duration) {
        let a = &mut self.ambiente;
        a.vez += 1;
        if let Some(t) = a.toca.take() {
            t.acaba_em(tempo);
            std::thread::spawn(move || {
                std::thread::sleep(tempo + Duration::from_secs(1));
                drop(t);
            });
        }
        *a = Estado { vez: a.vez, saida: a.saida + 1, ..Default::default() };
        self.mudou = true;
    }

    pub(super) fn ambiente_configurou(&mut self, antes: &Config) {
        if !self.ambiente.ligado {
            return;
        }
        if self.config.ambiente_sons.is_empty() {
            return self.desliga_ambiente(PARA);
        }
        if antes.ambiente_minutos != self.config.ambiente_minutos {
            self.marca_o_fim();
        }
        if let Some(t) = &self.ambiente.toca {
            t.volume(self.config.ambiente_volume);
        }
        if antes.ambiente_sons != self.config.ambiente_sons {
            self.carrega_sons();
        }
    }

    pub(super) fn do_ambiente(&mut self, a: Aviso) {
        match a {
            Aviso::Prontos(vez, l, faltou) if vez == self.ambiente.vez && self.ambiente.ligado => {
                self.ambiente.carregando = false;
                self.mudou = true;
                if faltou {
                    self.erro("ambiente", tr("Não encontrei este som. Reinstale o app."));
                }
                if l.is_empty() {
                    return self.desliga_ambiente(PARA);
                }
                self.ambiente.sons.clone_from(&l);
                match &self.ambiente.toca {
                    Some(t) => t.troca(l),
                    None if !self.ambiente.esperando => self.toca_ambiente(),
                    None => {}
                }
            }
            Aviso::Acabou(saida, true) if self.ambiente.ligado && saida == self.ambiente.saida => {
                self.solta_saida();
                if self.ambiente.no_fone {
                    crate::diario::escreve("som de ambiente: esperando o fone voltar");
                    self.ambiente.esperando = true;
                    self.mudou = true;
                } else {
                    self.desliga_ambiente(PARA);
                }
            }
            _ => {}
        }
    }

    pub(super) fn tique_ambiente(&mut self, agora: Instant) {
        if !self.ambiente.ligado {
            return;
        }
        if let Some((ate, _)) = self.ambiente.ate {
            if agora >= ate {
                return self.desliga_ambiente(PARA);
            }
            if !self.ambiente.descendo && ate - agora <= DESPEDIDA {
                self.ambiente.descendo = true;
                if let Some(t) = &self.ambiente.toca {
                    t.acaba_em(ate - agora);
                }
            }
        }
        if !self.ambiente.no_fone || self.ambiente.carregando {
            return;
        }
        let e = &self.estado;
        let ocupado = e.sincronizado && (e.no_ouvido() == 0 || e.multiponto.is_some_and(|m| m.em_chamada));
        let na_chamada = e.multiponto.is_some_and(|m| m.em_chamada);
        if ocupado {
            let desde = *self.ambiente.fora_desde.get_or_insert(agora);
            if self.ambiente.toca.is_some() && (na_chamada || agora - desde >= FORA) {
                self.solta_saida();
                self.ambiente.esperando = true;
                self.mudou = true;
            }
            return;
        }
        self.ambiente.fora_desde = None;
        if self.ambiente.esperando && self.conexao.ligado && !self.ambiente.descendo {
            self.ambiente.esperando = false;
            self.toca_ambiente();
            self.mudou = true;
        }
    }
}

pub fn valida(v: &Value) -> bool {
    serde_json::from_value::<Vec<String>>(v.clone()).is_ok_and(|l| conhecidos(&l).len() == l.len())
}

#[cfg(test)]
mod testes {
    use super::super::testes::motor;
    use super::*;

    fn ligado(minutos: u16) -> Motor {
        let mut m = motor(Config { ambiente_sons: vec!["marrom".into()], ambiente_minutos: minutos, ..Config::default() });
        m.ambiente("sim");
        let vez = m.ambiente.vez;
        let s = Arc::new(Som::gerado("marrom").unwrap());
        m.do_ambiente(Aviso::Prontos(vez, vec![s], false));
        m
    }

    #[test]
    fn sem_tempo_nao_para_e_com_tempo_para_na_hora() {
        let mut m = ligado(0);
        m.tique_ambiente(Instant::now() + Duration::from_secs(86_400));
        assert!(m.situacao_do_ambiente().ligado && m.situacao_do_ambiente().fim.is_none());
        let mut m = ligado(30);
        m.tique_ambiente(Instant::now() + Duration::from_secs(29 * 60 + 45));
        assert!(m.ambiente.descendo && m.situacao_do_ambiente().ligado);
        m.tique_ambiente(Instant::now() + Duration::from_secs(30 * 60 + 1));
        assert!(!m.situacao_do_ambiente().ligado);
    }

    #[test]
    fn erro_atrasado_da_saida_antiga_nao_derruba_a_nova() {
        let mut m = ligado(0);
        let antiga = m.ambiente.saida;
        m.ambiente("nao");
        m.ambiente("sim");
        m.do_ambiente(Aviso::Prontos(m.ambiente.vez, vec![Arc::new(Som::gerado("marrom").unwrap())], false));
        m.ambiente.no_fone = true;
        m.do_ambiente(Aviso::Acabou(antiga, true));
        assert!(m.ambiente.ligado && !m.ambiente.esperando);
        let atual = m.ambiente.saida;
        m.configura(serde_json::json!({"ambiente_sons": ["marrom", "rosa"]}));
        m.do_ambiente(Aviso::Acabou(atual, true));
        assert!(m.ambiente.ligado && m.ambiente.esperando, "trocar a mistura não esconde a queda da saída em uso");
    }

    #[test]
    fn mudar_o_tempo_tocando_recomeca_a_contagem() {
        let mut m = ligado(10);
        m.tique_ambiente(Instant::now() + Duration::from_secs(9 * 60 + 40));
        assert!(m.ambiente.descendo);
        m.configura(serde_json::json!({"ambiente_minutos": 60}));
        assert!(!m.ambiente.descendo);
        m.tique_ambiente(Instant::now() + Duration::from_secs(11 * 60));
        assert!(m.situacao_do_ambiente().ligado);
    }

    #[test]
    fn so_som_conhecido_ate_cinco_e_sem_repetir() {
        let l = |v: &[&str]| conhecidos(&v.iter().map(|s| (*s).to_string()).collect::<Vec<_>>());
        assert_eq!(l(&["mar", "../x", "mar", "vento", "trem", "gato", "rio", "sapos"]), ["mar", "vento", "trem", "gato", "rio"]);
        let mut m = motor(Config::default());
        m.config.ambiente_sons.clear();
        m.ambiente("");
        assert!(!m.situacao_do_ambiente().ligado);
        assert!(GRAVADOS.len() > 55);
        for (id, gravado) in GRAVADOS.iter() {
            assert!(if *gravado { pasta().join(format!("{id}.m4a")).is_file() } else { Som::gerado(id).is_some() }, "{id}");
        }
    }

    #[test]
    fn perfil_de_som_toca_e_troca_sem_parar() {
        let mut m = motor(Config::default());
        let prontas = misturas_prontas();
        assert_eq!(misturas_certas(&prontas), prontas, "todo perfil pronto usa sons que existem");
        m.toca_mistura(&prontas[0].nome);
        assert!(m.situacao_do_ambiente().ligado);
        assert_eq!(m.config.ambiente_sons, prontas[0].sons);
        m.toca_mistura(&prontas[1].nome);
        assert!(m.situacao_do_ambiente().ligado);
        assert_eq!(m.config.ambiente_sons, prontas[1].sons);
        m.toca_mistura("não existe");
        assert_eq!(m.config.ambiente_sons, prontas[1].sons);
    }

    #[test]
    fn perfil_torto_nao_entra() {
        let p = |n: &str, s: &[&str]| Mistura { nome: n.into(), sons: s.iter().map(|x| (*x).into()).collect() };
        let l = misturas_certas(&[p(" Sono ", &["mar"]), p("Sono", &["rio"]), p("", &["mar"]), p("Vazio", &["inventado"]), p(&"a".repeat(50), &["mar", "x"])]);
        assert_eq!(l, [p("Sono", &["mar"]), p(&"a".repeat(30), &["mar"])]);
    }

    #[test]
    fn som_que_chega_tarde_nao_liga_o_que_foi_desligado() {
        let mut m = motor(Config { ambiente_sons: vec!["mar".into()], ..Config::default() });
        m.ambiente("sim");
        let vez = m.ambiente.vez;
        m.ambiente("nao");
        m.do_ambiente(Aviso::Prontos(vez, vec![Arc::new(Som::gerado("rosa").unwrap())], false));
        assert!(!m.situacao_do_ambiente().ligado && m.ambiente.sons.is_empty());
    }
}
