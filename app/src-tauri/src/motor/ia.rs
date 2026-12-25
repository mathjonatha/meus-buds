use super::pilha::Camada;
use super::Motor;
use crate::config::Config;
use crate::ia::conteudo::Achado;
use crate::ia::{texto, Estilo, Ordem, ESTILOS};
use b4_idioma::tr;
use serde::Serialize;
use serde_json::{json, Map, Value};
use std::sync::mpsc::Sender;
use std::time::{Duration, Instant};

pub type Resposta = Sender<Result<Value, String>>;
const CONFIRMA: Duration = Duration::from_secs(5);

#[derive(Debug, Clone, Serialize)]
pub struct Situacao {
    pub conteudo: Option<Achado>,
    pub som: Option<String>,
    pub em_uso: crate::ia::janela::EmUso,
    pub mudou: bool,
    pub curva: Option<&'static str>,
    pub estilo: Option<&'static str>,
    pub devolvendo: bool,
}

struct Espera {
    tx: Resposta,
    pedidos: Map<String, Value>,
    ate: Instant,
}

#[derive(Default)]
pub struct Ia {
    esperas: Vec<Espera>,
    soltar: Option<(&'static str, &'static str)>,
    fixou_perfil: bool,
    conferiu: bool,
}

impl Ia {
    pub fn nova(haste: &str) -> Self {
        let soltar = match haste {
            "e" => Some(("acao_e", "segurar_e")),
            "d" => Some(("acao_d", "segurar_d")),
            _ => None,
        };
        Self { soltar, ..Default::default() }
    }
}

impl Motor {
    pub(super) fn situacao_da_ia(&self) -> Situacao {
        Situacao {
            conteudo: self.conteudo.achado.clone().filter(|_| self.config.auto_conteudo),
            som: self.sintonia.alvo.as_ref().map(|a| a.nome.clone()),
            em_uso: self.som.em_uso.clone(),
            mudou: self.memoria.da_ia(),
            curva: self.dono_da_curva(),
            estilo: self.estilo_agora(),
            devolvendo: self.memoria.devolver,
        }
    }

    pub(super) fn ia_configurou(&mut self, antes: &Config) {
        let (era, agora) = (antes.ia_ativa, self.config.ia_ativa);
        if agora && !era {
            self.memoria.devolver = false;
            crate::diario::escreve("IA: ligada");
        }
        if era && !agora {
            crate::diario::escreve("IA: desligada");
            self.desfaz_a_ia();
        }
    }

    pub(super) fn desfaz_a_ia(&mut self) {
        if std::mem::take(&mut self.ia.fixou_perfil) {
            self.perfis.fixo = false;
            self.troca_perfil(None);
        }
        self.devolve_o_que_a_ia_mudou();
    }

    fn solta_haste_antiga(&mut self, acao: &str, pref: &str) {
        if let Some(v) = self.memoria.ajustes.remove(acao) {
            self.ajusta(acao, &v);
        }
        if let Some(v) = self.memoria.config.remove(pref) {
            if let Ok(nova) = self.config.junta(json!({ pref: v })) {
                self.adota(nova);
            }
        }
        self.memoria.salva();
    }

    pub(super) fn tique_ia(&mut self) {
        if !std::mem::replace(&mut self.ia.conferiu, true) && !self.config.ia_ativa && self.memoria.da_ia() && !self.memoria.devolver {
            self.devolve_o_que_a_ia_mudou();
        }
        if self.estado.sincronizado && !self.envio.ocupado_por_ajuste() && !self.memoria.devolver {
            if let Some((acao, pref)) = self.ia.soltar.take() {
                self.solta_haste_antiga(acao, pref);
            }
        }
    }

    pub(super) fn responde_esperas(&mut self, agora: Instant) {
        if self.ia.esperas.is_empty() || (self.envio.tem_fila() || self.envio.ocupado_por_ajuste()) && self.ia.esperas.iter().all(|e| agora < e.ate) {
            return;
        }
        for e in std::mem::take(&mut self.ia.esperas) {
            let l = e.pedidos.into_iter().map(|(k, v)| {
                let ficou = self.valor(&k);
                let aceito = ficou == v;
                (k, json!({ "ficou": ficou, "aceito": aceito }))
            });
            let mut r = json!({ "ajustes": l.collect::<Map<_, _>>() });
            if let Some(m) = self.ultimo_erro.take() {
                r["motivo"] = m.into();
            }
            let _ = e.tx.send(Ok(r));
        }
    }

    pub(super) fn atende_ia(&mut self, o: Ordem, tx: Resposta) {
        if !self.config.ia_ativa {
            let _ = tx.send(Err(texto("desligada").into()));
            return;
        }
        crate::diario::escreve(&format!("IA pediu: {}", format!("{o:?}").chars().take(200).collect::<String>()));
        self.ultimo_erro.take();
        let r = match o {
            Ordem::Ajustar(l) => {
                if !self.estado.sincronizado {
                    let _ = tx.send(Err(texto("sem_fone").into()));
                    return;
                }
                for (k, v) in &l {
                    self.ajusta_pela_ia(k, v);
                }
                return self.ia.esperas.push(Espera { tx, pedidos: l, ate: Instant::now() + CONFIRMA });
            }
            Ordem::Configurar(l) => {
                let chaves: Vec<_> = l.keys().cloned().collect();
                self.configura_pela_ia(l.into()).map(|()| json!({ "mudou": chaves }))
            }
            Ordem::Agir(a) => {
                self.age_pela_ia(&a);
                self.ultimo_erro.take().map_or(Ok(json!({ "feito": a })), Err)
            }
            Ordem::Classificar { categoria, genero } => self.classifica(&categoria, &genero, "ia"),
            Ordem::Desfazer => {
                self.desfaz_a_ia();
                Ok(json!({ "desfeito": true }))
            }
        };
        let _ = tx.send(r);
    }

    fn age_pela_ia(&mut self, a: &str) {
        let nome = a.split(':').next().unwrap_or("");
        if nome == "perfil" {
            self.ia.fixou_perfil |= !self.perfis.fixo;
            return self.age(a);
        }
        let chaves: Vec<String> = json!(self.estado.ajustes).as_object().map(|o| o.keys().cloned().collect()).unwrap_or_default();
        let antes: Vec<_> = chaves.into_iter().map(|k| (self.valor(&k), self.base(&k), k)).collect();
        self.age(a);
        if nome == "estilo" && self.estilo_agora().is_some() {
            self.memoria.curva = Some(self.valor("eq_bandas"));
        }
        for (era, base, k) in antes {
            if self.valor(&k) != era {
                self.memoria.anota_ajuste(&k, base);
            }
        }
        self.memoria.salva();
    }

    pub(super) fn estilo_agora(&self) -> Option<&'static str> {
        (self.base("eq") == json!(7)).then(|| Estilo::da_curva(&self.base("eq_bandas"))).flatten().map(|e| e.id.as_str())
    }

    pub(super) fn imita(&mut self, id: &str) {
        if !self.estado.sincronizado {
            return self.erro("estilo", tr("O fone não está conectado."));
        }
        let agora = self.estilo_agora();
        if id.is_empty() {
            return if agora.is_some() { self.para_de_imitar() };
        }
        let Some(e) = ESTILOS.iter().find(|e| e.id == id) else { return };
        if agora.is_none() {
            self.memoria.sem_estilo = Some((self.base("eq"), self.base("eq_bandas")));
        }
        self.memoria.salva();
        let curva = json!(e.curva);
        self.usuario_mudou("eq_bandas", &curva);
        self.ajusta("eq_bandas", &curva);
    }

    fn para_de_imitar(&mut self) {
        let original = |k: &str| self.memoria.ajustes.get(k).cloned().unwrap_or(Value::Null);
        let (eq, bandas) = self.memoria.sem_estilo.take().unwrap_or_else(|| (original("eq"), original("eq_bandas")));
        let eq = if eq.is_null() { json!(0) } else { eq };
        self.memoria.curva = None;
        let tem = |k: &str| self.memoria.pilha.dona(k) == Some(Camada::Automatico);
        if tem("eq") && (tem("eq_bandas") || eq != json!(7)) {
            self.memoria.pilha.segura("eq", &eq);
            if !bandas.is_null() {
                self.memoria.pilha.segura("eq_bandas", &bandas);
            }
            self.mudou = true;
            return self.memoria.salva();
        }
        self.usuario_mudou("eq", &eq);
        if !bandas.is_null() {
            self.ajusta("eq_bandas", &bandas);
        }
        self.ajusta("eq", &eq);
        self.memoria.salva();
    }
}
