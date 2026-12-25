use super::{Cartao, Evento, Motor};
use crate::ia::cerebro::Falha;
use crate::ia::gravacao::{self, Gravacao};
use crate::ia::transcricao;
use b4_idioma::tr;
use b4_windows::audio::{self, Fim, Gravador, TAXA_DA_GRAVACAO as TAXA};
use b4_windows::sistema;
use serde::Serialize;
use serde_json::json;
use std::sync::atomic::{AtomicBool, Ordering::Relaxed};
use std::sync::Arc;
use std::time::{SystemTime, UNIX_EPOCH};

#[derive(Debug)]
pub enum Aviso {
    Acabou(String, u64, Option<Fim>),
    Mudou,
    Transcreveu(String, bool),
    Resumiu(String, Result<String, Falha>, bool),
    Respondeu(Result<String, Falha>),
    Baixando(u8),
    Baixou(Result<(), &'static str>),
}

struct Ativa {
    id: String,
    desde: u64,
    gravador: Gravador,
    gravando: Arc<AtomicBool>,
}

#[derive(Default)]
pub struct Estado {
    ativa: Option<Ativa>,
    acabando: Vec<(String, Arc<AtomicBool>)>,
    transcrevendo: Option<(String, Arc<AtomicBool>)>,
    pensando: Option<String>,
    resumir_depois: Vec<String>,
    baixando: Option<u8>,
    nivel: u32,
}

#[derive(Debug, Clone, Serialize)]
pub struct Situacao {
    pub gravando: Option<String>,
    pub desde: u64,
    pub nivel: u32,
    pub transcrevendo: Option<String>,
    pub pensando: Option<String>,
    pub baixando: Option<u8>,
    pub pronta: bool,
}

fn agora() -> u64 {
    SystemTime::now().duration_since(UNIX_EPOCH).map_or(0, |d| d.as_secs())
}

impl Motor {
    pub(super) fn situacao_do_gravador(&self) -> Situacao {
        let g = &self.gravador;
        Situacao {
            gravando: g.ativa.as_ref().map(|a| a.id.clone()),
            desde: g.ativa.as_ref().map_or(0, |a| a.desde),
            nivel: g.nivel,
            transcrevendo: g.transcrevendo.as_ref().map(|t| t.0.clone()),
            pensando: g.pensando.clone(),
            baixando: g.baixando,
            pronta: self.config.ia_ativa && transcricao::pronta(),
        }
    }

    fn avisa_o_motor(&self) -> impl Fn(Aviso) + Send + Clone + 'static {
        let tx = self.tx.clone();
        move |a| drop(tx.send(Evento::Gravador(a)))
    }

    pub(super) fn grava(&mut self) {
        if self.gravador.ativa.is_some() {
            return self.para_de_gravar();
        }
        if !self.config.ia_ativa {
            return self.erro("gravar", tr("Ligue o modo com IA na aba Inteligência primeiro."));
        }
        let id = sistema::carimbo_local();
        let nome = audio::entradas(self.conexao.endereco.unwrap_or(0)).into_iter().find(|e| e.id == self.config.ia_gravar_mic).map(|e| e.nome).unwrap_or_default();
        let g = Gravacao { id: id.clone(), quando: agora(), microfone: nome, lingua: Some(self.config.ia_gravar_lingua.clone()).filter(|l| !l.is_empty()).unwrap_or_else(|| b4_idioma::atual().into()), ..Default::default() };
        gravacao::guarda(&g);
        crate::diario::escreve("gravador: começou");
        let (avisa, dela) = (self.avisa_o_motor(), id.clone());
        let gravador = Gravador::comeca(self.config.ia_gravar_mic.clone(), self.config.ia_gravar_computador, gravacao::wav(&id), move |n, f| avisa(Aviso::Acabou(dela, n, f)));
        let gravando = Arc::new(AtomicBool::new(true));
        self.gravador.ativa = Some(Ativa { id: id.clone(), desde: agora(), gravador, gravando: gravando.clone() });
        if self.gravador.transcrevendo.is_none() {
            self.transcreve(&id, gravando);
        }
        self.fila.poe(Cartao::Ia { titulo: tr("Gravando").into(), texto: tr("Pare na aba Inteligência, ou com o mesmo gesto ou atalho que começou.").into() });
        self.lista_mudou();
    }

    pub(super) fn para_de_gravar(&mut self) {
        let Some(a) = self.gravador.ativa.take() else { return };
        drop(a.gravador);
        self.gravador.acabando.push((a.id, a.gravando));
        self.gravador.nivel = 0;
        self.mudou = true;
    }

    fn lista_mudou(&mut self) {
        self.saida.sinal("gravacoes", json!(null));
        self.mudou = true;
    }

    fn transcreve(&mut self, id: &str, gravando: Arc<AtomicBool>) {
        if !transcricao::pronta() {
            return;
        }
        let para = Arc::new(AtomicBool::new(false));
        self.gravador.transcrevendo = Some((id.into(), para.clone()));
        let (avisa, id) = (self.avisa_o_motor(), id.to_string());
        std::thread::spawn(move || {
            let ok = gravacao::acompanha(&id, &gravando, &para, &|| avisa(Aviso::Mudou));
            avisa(Aviso::Transcreveu(id, ok));
        });
    }

    pub(super) fn tique_gravador(&mut self) {
        if let Some(a) = &self.gravador.ativa {
            self.gravador.nivel = a.gravador.nivel();
            self.mudou = true;
        }
    }

    pub(super) fn pede_transcricao(&mut self, id: &str) {
        if self.gravador.transcrevendo.is_some() {
            return self.erro("transcrever", tr("Espere a outra gravação terminar."));
        }
        if !transcricao::pronta() {
            return self.erro("transcrever", tr("Instale a transcrição primeiro."));
        }
        if gravacao::abre(id).is_some() {
            self.transcreve(id, Arc::new(AtomicBool::new(false)));
            self.mudou = true;
        }
    }

    fn pode_pensar(&mut self, id: &str) -> bool {
        if self.config.ia_cerebro.is_empty() || !self.config.ia_ativa {
            self.erro("gravacao", tr("Escolha quem responde na aba Inteligência, em Conexão."));
            return false;
        }
        if gravacao::abre(id).is_none_or(|g| g.falas.is_empty()) {
            self.erro("gravacao", tr("Esta gravação ainda não tem texto."));
            return false;
        }
        self.gravador.pensando.is_none()
    }

    fn resume_o_que_falta(&mut self) {
        if self.gravador.pensando.is_none() && self.config.ia_ativa {
            if let Some(id) = self.gravador.resumir_depois.pop() {
                self.resume_gravacao(&id);
            }
        }
    }

    pub(super) fn resume_gravacao(&mut self, id: &str) {
        if !self.pode_pensar(id) {
            return;
        }
        self.gravador.pensando = Some(id.into());
        self.mudou = true;
        let (avisa, id, tipo, idioma) = (self.avisa_o_motor(), id.to_string(), self.config.ia_cerebro.clone(), super::ia::idioma_atual());
        std::thread::spawn(move || {
            b4_windows::inicia_com();
            let r = gravacao::resume(&id, &tipo, idioma);
            avisa(Aviso::Resumiu(id, r, true));
        });
    }

    pub(super) fn pergunta_a_gravacao(&mut self, arg: &str) {
        let Some((id, fala)) = arg.split_once(':').filter(|(_, f)| !f.trim().is_empty()) else { return };
        if !self.pode_pensar(id) {
            return;
        }
        self.gravador.pensando = Some(id.into());
        self.mudou = true;
        let (avisa, id, fala, tipo, idioma) = (self.avisa_o_motor(), id.to_string(), fala.trim().chars().take(600).collect::<String>(), self.config.ia_cerebro.clone(), super::ia::idioma_atual());
        std::thread::spawn(move || {
            b4_windows::inicia_com();
            avisa(Aviso::Respondeu(gravacao::responde(&id, &tipo, &fala, idioma)));
        });
    }

    pub(super) fn ouve_resumo(&mut self, id: &str) {
        if let Some(g) = gravacao::abre(id).filter(|g| !g.resumo.is_empty()) {
            self.fala(g.resumo, true);
        }
    }

    pub(super) fn apaga_gravacao(&mut self, id: &str) {
        if self.gravador.ativa.as_ref().is_some_and(|a| a.id == id) {
            return;
        }
        if let Some((_, para)) = self.gravador.transcrevendo.as_ref().filter(|t| t.0 == id) {
            para.store(true, Relaxed);
        }
        gravacao::apaga(id);
        self.lista_mudou();
    }

    pub(super) fn baixa_transcricao(&mut self) {
        if self.gravador.baixando.is_some() || transcricao::pronta() {
            return;
        }
        self.gravador.baixando = Some(0);
        self.mudou = true;
        let avisa = self.avisa_o_motor();
        std::thread::spawn(move || {
            let progresso = avisa.clone();
            avisa(Aviso::Baixou(transcricao::baixa(move |n| progresso(Aviso::Baixando(n)))));
        });
    }

    pub(super) fn tira_transcricao(&mut self) {
        if self.gravador.transcrevendo.is_none() {
            transcricao::remove();
            self.mudou = true;
        }
    }

    pub(super) fn desliga_gravador(&mut self) {
        self.para_de_gravar();
        if let Some((_, para)) = &self.gravador.transcrevendo {
            para.store(true, Relaxed);
        }
    }

    pub(super) fn do_gravador(&mut self, a: Aviso) {
        self.mudou = true;
        match a {
            Aviso::Mudou => self.lista_mudou(),
            Aviso::Baixando(n) => self.gravador.baixando = Some(n),
            Aviso::Baixou(r) => {
                self.gravador.baixando = None;
                match r {
                    Ok(()) => self.saida.sinal("aviso", json!({ "texto": tr("Transcrição instalada") })),
                    Err(e) => self.erro("transcrever", e),
                }
            }
            Aviso::Acabou(id, n, fim) => {
                gravacao::muda_a(&id, |g| g.segundos = n / u64::from(TAXA));
                if self.gravador.ativa.as_ref().is_some_and(|a| a.id == id) {
                    self.para_de_gravar();
                }
                self.gravador.acabando.retain(|(x, g)| {
                    if *x == id {
                        g.store(false, Relaxed);
                    }
                    *x != id
                });
                if let Some(f) = fim {
                    self.erro("gravar", super::escuta::explica(f));
                    if n == 0 {
                        gravacao::apaga(&id);
                    }
                }
                crate::diario::escreve(&format!("gravador: {} s", n / u64::from(TAXA)));
                self.lista_mudou();
            }
            Aviso::Transcreveu(id, ok) => {
                let parou = self.gravador.transcrevendo.as_ref().is_some_and(|(_, p)| p.load(Relaxed));
                if !ok && !parou && transcricao::pronta() && gravacao::abre(&id).is_some() {
                    self.erro("transcrever", tr("A transcrição parou no meio. O áudio está guardado: toque em Transcrever para continuar."));
                }
                self.gravador.transcrevendo = None;
                self.lista_mudou();
                let tem_texto = gravacao::abre(&id).is_some_and(|g| !g.falas.is_empty() && g.resumo.is_empty());
                if ok && tem_texto && self.config.ia_gravar_resumo && !self.config.ia_cerebro.is_empty() {
                    self.gravador.resumir_depois.push(id.clone());
                    self.resume_o_que_falta();
                }
                let proxima = self.gravador.ativa.as_ref().filter(|a| a.id != id).map(|a| (a.id.clone(), a.gravando.clone()));
                if let Some((id, g)) = proxima {
                    self.transcreve(&id, g);
                }
            }
            Aviso::Resumiu(_, r, falar) => {
                self.gravador.pensando = None;
                self.lista_mudou();
                match r {
                    Ok(t) if falar => drop(self.fala(t, true)),
                    Ok(_) => {}
                    Err(_) => self.erro("gravacao", tr("A IA não respondeu. Confira se você está na sua conta e se ainda há limite de uso.")),
                }
                self.resume_o_que_falta();
            }
            Aviso::Respondeu(r) => {
                self.gravador.pensando = None;
                self.lista_mudou();
                match r {
                    Ok(t) => drop(self.fala(t, true)),
                    Err(_) => self.erro("gravacao", tr("A IA não respondeu. Confira se você está na sua conta e se ainda há limite de uso.")),
                }
                self.resume_o_que_falta();
            }
        }
    }
}
