use super::{Cartao, Evento, Motor};
use crate::config::Config;
use crate::ia::cerebro::{json_da, Cerebro, Papel};
use crate::ia::conteudo::{self, Achado};
use crate::ia::conversa::{self, Fase, Ligacao, Passo};
use crate::ia::{gancho, texto, Ordem, Sugestao, CATALOGO, ESTILOS, Estilo};
use b4_idioma::{com, tr};
use b4_windows::midia::Tecla;
use serde::{Deserialize, Serialize};
use serde_json::{json, Map, Value};
use std::collections::HashMap;
use std::sync::atomic::AtomicBool;
use std::sync::mpsc::Sender;
use std::time::{Duration, Instant};

pub type Resposta = Sender<Result<Value, String>>;
const CONFIRMA: Duration = Duration::from_secs(5);
const SUGESTOES: usize = 6;
const PRECISA_DE_MIM: [&str; 4] = ["permission_prompt", "elicitation_dialog", "elicitation_url_dialog", "agent_needs_input"];

#[derive(Debug, Clone, Default, Deserialize)]
#[serde(default)]
pub struct AvisoDeFora {
    pub evento: String,
    pub sessao: Option<String>,
    pub pasta: String,
    pub tipo: Option<String>,
}

#[derive(Debug, Clone, Serialize)]
pub struct Conversando {
    pub fase: Fase,
    pub traduz: bool,
    pub eu: String,
    pub ia: String,
}

#[derive(Debug, Clone, Serialize)]
pub struct Situacao {
    pub conteudo: Option<Achado>,
    pub som: Option<String>,
    pub foco: Option<super::foco::Marcado>,
    pub conversa: Option<Conversando>,
    pub em_uso: crate::ia::janela::EmUso,
    pub gravador: super::gravador::Situacao,
    pub sugestoes: Vec<Sugestao>,
    pub pensando: bool,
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
    ligacao: Option<(Ligacao, Conversando)>,
    vez: u32,
    retoma: bool,
    comecos: HashMap<String, Instant>,
    sugestoes: Vec<Sugestao>,
    pensando: bool,
    haste_falta: bool,
    soltar: Vec<&'static str>,
    fixou_perfil: bool,
    conferiu: bool,
}

pub(super) fn idioma_atual() -> &'static str {
    nome_do_idioma(b4_idioma::atual())
}

fn nome_do_idioma(id: &str) -> &'static str {
    CATALOGO["idiomas"][id].as_str().unwrap_or("English")
}

impl Motor {
    pub(super) fn situacao_da_ia(&self) -> Situacao {
        Situacao {
            conteudo: self.conteudo.achado.clone().filter(|_| self.config.auto_conteudo),
            som: self.sintonia.alvo.as_ref().map(|a| a.nome.clone()),
            foco: self.foco.marcado,
            em_uso: self.som.em_uso.clone(),
            gravador: self.situacao_do_gravador(),
            conversa: self.ia.ligacao.as_ref().map(|(_, c)| c.clone()),
            sugestoes: self.ia.sugestoes.clone(),
            pensando: self.ia.pensando,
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
            self.ia.haste_falta = self.config.ia_haste != "nenhuma";
            crate::diario::escreve("IA: ligada");
        }
        if era && !agora {
            crate::diario::escreve("IA: desligada");
            self.desliga_ia();
        }
        if agora && era && antes.ia_haste != self.config.ia_haste {
            self.solta_haste(&antes.ia_haste);
            self.ia.haste_falta = self.config.ia_haste != "nenhuma";
        }
        if agora && (antes.ia_cerebro != self.config.ia_cerebro || !self.config.ia_perguntar) {
            conteudo::descansa(true);
        }
        let quer = |c: &Config| c.ia_ativa && c.ia_avisos;
        if quer(antes) != quer(&self.config) {
            self.arruma_ganchos(quer(&self.config));
        }
    }

    fn arruma_ganchos(&self, sim: bool) {
        #[cfg(not(test))]
        if !gancho::liga(sim) {
            self.erro("ia_avisos", tr("Não consegui mudar a configuração do Claude Code. O arquivo dele está em um formato que não reconheço."));
        }
        #[cfg(test)]
        let _ = (gancho::liga as fn(bool) -> bool, sim);
    }

    fn desliga_ia(&mut self) {
        self.encerra_conversa();
        self.desliga_gravador();
        self.foco.marcado = None;
        self.ia.sugestoes.clear();
        self.ia.haste_falta = false;
        conteudo::descansa(true);
        self.desfaz_a_ia();
    }

    pub(super) fn desfaz_a_ia(&mut self) {
        if std::mem::take(&mut self.ia.fixou_perfil) {
            self.perfis.fixo = false;
            self.troca_perfil(None);
        }
        self.devolve_o_que_a_ia_mudou();
        if !self.memoria.devolver {
            self.refaz_haste();
        }
    }

    fn lado(haste: &str) -> Option<(&'static str, u8, &'static str)> {
        match haste {
            "e" => Some(("acao_e", 5, "segurar_e")),
            "d" => Some(("acao_d", 6, "segurar_d")),
            _ => None,
        }
    }

    fn solta_haste(&mut self, haste: &str) {
        let Some((acao, _, pref)) = Self::lado(haste) else { return };
        if self.estado.sincronizado {
            self.solta_acao(acao);
        } else {
            self.ia.soltar.push(acao);
        }
        if let Some(v) = self.memoria.config.remove(pref) {
            if let Ok(nova) = self.config.junta(json!({ pref: v })) {
                self.adota(nova);
            }
        }
        self.memoria.salva();
    }

    fn solta_acao(&mut self, acao: &str) {
        if let Some(v) = self.memoria.ajustes.remove(acao) {
            self.ajusta(acao, &v);
            self.memoria.salva();
        }
    }

    pub(super) fn refaz_haste(&mut self) {
        self.ia.haste_falta = self.config.ia_ativa && self.config.ia_haste != "nenhuma";
    }

    fn prende_haste(&mut self) {
        let Some((acao, n, pref)) = Self::lado(&self.config.ia_haste.clone()) else { return };
        for (k, v) in [("toque_segurar", json!(true)), (acao, json!(n))] {
            if self.valor(k) != v {
                self.ajusta_pela_ia(k, &v);
            }
        }
        if let Err(e) = self.configura_pela_ia(json!({ pref: "conversar" })) {
            self.erro("ia_haste", &e);
        }
    }

    pub(super) fn tique_ia(&mut self) {
        if !std::mem::replace(&mut self.ia.conferiu, true) && !self.config.ia_ativa && self.memoria.da_ia() && !self.memoria.devolver {
            self.devolve_o_que_a_ia_mudou();
        }
        let livre = self.estado.sincronizado && !self.envio.ocupado_por_ajuste() && !self.memoria.devolver;
        if livre && !self.ia.soltar.is_empty() {
            let atual = Self::lado(&self.config.ia_haste).map(|l| l.0);
            for a in std::mem::take(&mut self.ia.soltar).into_iter().filter(|a| Some(*a) != atual) {
                self.solta_acao(a);
            }
        }
        if self.ia.haste_falta && livre {
            self.ia.haste_falta = false;
            self.prende_haste();
        }
        conteudo::descansa(false);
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
            Ordem::Falar(t) => {
                if self.diz(t) {
                    Ok(json!({ "falando": true }))
                } else {
                    Err(tr("Não falei: o fone está em chamada ou com outro aparelho.").into())
                }
            }
            Ordem::Sugerir(s) => {
                self.ia.sugestoes.retain(|x| x.texto != s.texto);
                self.ia.sugestoes.push(s);
                let sobra = self.ia.sugestoes.len().saturating_sub(SUGESTOES);
                self.ia.sugestoes.drain(..sobra);
                self.mudou = true;
                Ok(json!({ "guardada": true }))
            }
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
        if nome == "foco" {
            return;
        }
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
        self.usuario_mudou("eq_bandas");
        self.ajusta("eq_bandas", &json!(e.curva));
    }

    fn para_de_imitar(&mut self) {
        let original = |k: &str| self.memoria.ajustes.get(k).cloned().unwrap_or(Value::Null);
        let (eq, bandas) = self.memoria.sem_estilo.take().unwrap_or_else(|| (original("eq"), original("eq_bandas")));
        let eq = if eq.is_null() { json!(0) } else { eq };
        self.memoria.curva = None;
        let tem = |k: &str| self.memoria.camada.iter().any(|p| p.chave == k);
        if tem("eq") && (tem("eq_bandas") || eq != json!(7)) {
            for p in &mut self.memoria.camada {
                match p.chave.as_str() {
                    "eq" => p.antes = eq.clone(),
                    "eq_bandas" if !bandas.is_null() => p.antes = bandas.clone(),
                    _ => {}
                }
            }
            self.mudou = true;
            return self.memoria.salva();
        }
        self.usuario_mudou("eq");
        if !bandas.is_null() {
            self.ajusta("eq_bandas", &bandas);
        }
        self.ajusta("eq", &eq);
        self.memoria.salva();
    }

    pub(super) fn diz(&self, texto: String) -> bool {
        self.fala(texto, self.config.ia_avisos_falados)
    }

    pub(super) fn fala(&self, texto: String, falado: bool) -> bool {
        let m = self.estado.multiponto;
        let ocupado = m.is_some_and(|m| m.em_chamada || !m.aqui) || self.ia.ligacao.is_some();
        if ocupado || !self.estado.sincronizado {
            return false;
        }
        #[cfg(not(test))]
        conversa::avisa(texto, falado, b4_idioma::atual(), self.config.ia_voz.clone(), self.conexao.endereco);
        #[cfg(test)]
        let _ = (texto, falado);
        true
    }

    pub(super) fn de_fora(&mut self, a: AvisoDeFora) {
        if !self.config.ia_ativa || !self.config.ia_avisos {
            return;
        }
        let sessao = a.sessao.unwrap_or_default();
        let onde = if a.pasta.is_empty() { "Claude Code".to_string() } else { a.pasta };
        let (titulo, texto) = match a.evento.as_str() {
            "UserPromptSubmit" => {
                self.ia.comecos.insert(sessao, Instant::now());
                return;
            }
            "Stop" => {
                let curta = self.ia.comecos.remove(&sessao).is_some_and(|t| t.elapsed() < Duration::from_secs(self.config.ia_avisos_minimo.into()));
                if curta {
                    return;
                }
                (tr("O Claude terminou"), com(tr("Terminei a tarefa em {0}."), &[&onde]))
            }
            "Notification" if a.tipo.as_deref().is_none_or(|t| PRECISA_DE_MIM.contains(&t)) => (tr("O Claude precisa de você"), com(tr("Preciso de uma resposta sua em {0}."), &[&onde])),
            _ => return,
        };
        self.fila.poe(Cartao::Ia { titulo: titulo.into(), texto: texto.clone() });
        self.diz(texto);
    }

    pub(super) fn conversa(&mut self, traduz: bool) {
        if let Some((l, c)) = &self.ia.ligacao {
            if c.fase == Fase::Falando && c.traduz == traduz {
                return l.cala();
            }
            return self.encerra_conversa();
        }
        if !self.config.ia_ativa {
            return self.erro("conversa", tr("Ligue o modo com IA na aba Inteligência primeiro."));
        }
        if self.config.ia_cerebro.is_empty() {
            return self.erro("conversa", tr("Escolha quem responde na aba Inteligência, em Conexão."));
        }
        if self.estado.multiponto.is_some_and(|m| m.em_chamada) {
            return self.erro("conversa", tr("Há uma chamada em andamento no fone."));
        }
        let meu = b4_idioma::atual();
        let de: &'static str = match self.config.ia_traduz_de.as_str() {
            "pt" => "pt",
            "es" => "es",
            _ => "en",
        };
        let papel = if traduz { Papel::Traduz { de: nome_do_idioma(de), para: nome_do_idioma(meu) } } else { Papel::Conversa };
        if traduz && de == meu {
            return self.erro("conversa", tr("Escolha no tradutor um idioma diferente do seu."));
        }
        self.ia.retoma = !traduz && self.midia.as_ref().is_some_and(|m| m.pausa_tudo() > 0);
        self.ia.vez += 1;
        let (vez, tx) = (self.ia.vez, self.tx.clone());
        let p = conversa::Pedido {
            cerebro: self.config.ia_cerebro.clone(),
            papel,
            ouve: if traduz { de } else { meu }.into(),
            fala: meu.into(),
            voz: self.config.ia_voz.clone(),
            endereco: self.conexao.endereco.filter(|_| self.conexao.ligado),
        };
        crate::diario::escreve(if traduz { "IA: tradutor começou" } else { "IA: conversa começou" });
        let l = Ligacao::comeca(p, move |x| drop(tx.send(Evento::Conversa(vez, x))));
        self.ia.ligacao = Some((l, Conversando { fase: Fase::Chamando, traduz, eu: String::new(), ia: String::new() }));
        self.mudou = true;
    }

    fn encerra_conversa(&mut self) {
        if self.ia.ligacao.take().is_none() {
            return;
        }
        crate::diario::escreve("IA: conversa encerrada");
        self.ia.vez += 1;
        if std::mem::take(&mut self.ia.retoma) {
            let _ = self.midia.as_ref().map(|m| m.tecla(Tecla::Tocar));
        }
        self.mudou = true;
    }

    pub(super) fn conversa_andou(&mut self, vez: u32, p: Passo) {
        if vez != self.ia.vez {
            return;
        }
        self.mudou = true;
        match (p, &mut self.ia.ligacao) {
            (Passo::Fase(f), Some((_, c))) => c.fase = f,
            (Passo::Disse { eu: true, texto }, Some((_, c))) => c.eu = texto,
            (Passo::Disse { eu: false, texto }, Some((_, c))) => c.ia = texto,
            (Passo::Fim(motivo), _) => {
                self.encerra_conversa();
                if let Some(m) = motivo {
                    self.erro("conversa", m);
                }
            }
            _ => {}
        }
    }

    pub(super) fn pede_sugestoes(&mut self) {
        if self.ia.pensando {
            return;
        }
        if self.config.ia_cerebro.is_empty() || !self.config.ia_ativa {
            return self.erro("sugestoes", tr("Escolha quem responde na aba Inteligência, em Conexão."));
        }
        self.ia.pensando = true;
        self.mudou = true;
        let (v, tx, tipo) = (self.visao(), self.tx.clone(), self.config.ia_cerebro.clone());
        std::thread::spawn(move || {
            b4_windows::inicia_com();
            let papel = Papel::Sugere { idioma: nome_do_idioma(b4_idioma::atual()) };
            let r = Cerebro::novo(&tipo, papel).and_then(|mut c| c.pergunta(&crate::ia::para_sugerir(&v), &AtomicBool::new(false)));
            let l = r.ok().and_then(|r| json_da(&r)).map(|j| {
                let l = j["sugestoes"].as_array().cloned().unwrap_or_default();
                l.iter().take(3).filter_map(|s| crate::ia::sugestao(&v, s).ok()).collect()
            });
            let _ = tx.send(Evento::Sugestoes(l));
        });
    }

    pub(super) fn chegaram_sugestoes(&mut self, l: Option<Vec<Sugestao>>) {
        self.ia.pensando = false;
        self.mudou = true;
        match l {
            None => self.erro("sugestoes", tr("A IA não respondeu. Confira se você está na sua conta e se ainda há limite de uso.")),
            Some(l) if l.is_empty() => self.saida.sinal("aviso", json!({ "texto": tr("Ainda não há dados suficientes para sugerir algo.") })),
            Some(l) if self.config.ia_ativa => self.ia.sugestoes = l,
            Some(_) => {}
        }
    }

    pub(super) fn decide_sugestao(&mut self, arg: &str) {
        let (n, r) = arg.split_once(':').unwrap_or((arg, ""));
        let Some(i) = n.parse::<usize>().ok().filter(|i| *i < self.ia.sugestoes.len()) else { return };
        let s = self.ia.sugestoes.remove(i);
        self.mudou = true;
        if r != "sim" || !self.config.ia_ativa {
            return;
        }
        for (k, v) in &s.ajustes {
            self.ajusta_pela_ia(k, v);
        }
        if !s.preferencias.is_empty() {
            if let Err(e) = self.configura_pela_ia(s.preferencias.into()) {
                self.erro("sugestoes", &e);
            }
        }
    }
}
