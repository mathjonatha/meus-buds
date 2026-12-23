use b4_idioma::tr;
use super::{Cartao, Evento, Motor};
use crate::diario;
use b4_windows::audio;
use b4_windows::bluetooth::{Anuncio, Escuta};
use serde::Serialize;
use std::time::{Duration, Instant};

const SUMIU: Duration = Duration::from_secs(20);
const SUMIU_EM_USO: Duration = Duration::from_secs(90);
const ADIAMENTO: Duration = Duration::from_secs(10 * 60);

#[derive(Debug, Clone, Serialize)]
pub struct Perto {
    pub sinal: i16,
    pub em_uso: bool,
}

#[derive(Default)]
pub struct Proximidade {
    escuta: Option<Escuta>,
    pub perto: Option<Perto>,
    ouvido_em: Option<Instant>,
    oferecido: bool,
    adiado_ate: Option<Instant>,
    candidato: Option<(u16, Instant)>,
    repeticoes: u8,
    pub conectando_ate: Option<Instant>,
    ligar_som_ate: Option<Instant>,
}

impl Proximidade {
    pub fn ouvido_ha_pouco(&self, agora: Instant) -> bool {
        self.ouvido_em.is_some_and(|t| agora - t < SUMIU_EM_USO)
    }
}

impl Motor {
    pub(super) fn tique_proximidade(&mut self, agora: Instant) {
        let ouvir = self.config.proximidade && (!self.conexao.ligado || self.config.dono.is_none());
        let p = &mut self.proximidade;
        if !ouvir {
            p.escuta = None;
        } else if !p.escuta.as_ref().is_some_and(Escuta::ativa) {
            let tx = self.tx.clone();
            p.escuta = Escuta::inicia(move |a| drop(tx.send(Evento::Anuncio(a)))).ok();
        }
        if p.perto.is_some() && p.ouvido_em.is_none_or(|t| agora - t > SUMIU) {
            p.perto = None;
            self.mudou = true;
        }
        if p.conectando_ate.is_some_and(|t| agora > t) {
            p.conectando_ate = None;
            self.mudou = true;
            self.saida.cartao(&Cartao::NaoRespondeu, &self.config);
        }
    }

    pub(super) fn ouviu(&mut self, a: Anuncio) {
        if !a.e_buds4_pro() {
            return;
        }
        let agora = Instant::now();
        if self.conexao.ligado {
            return self.aprende_dono(&a, agora);
        }
        if self.config.dono.is_some_and(|d| d != a.dono) {
            return;
        }
        let silencio = self.proximidade.ouvido_em.map(|t| agora - t);
        let p = &mut self.proximidade;
        p.ouvido_em = Some(agora);
        p.candidato = Some((a.dono, agora));
        p.perto = Some(Perto { sinal: a.sinal, em_uso: a.em_uso });
        self.mudou = true;

        let chegou = silencio.is_none_or(|s| s > if a.convida { SUMIU } else { SUMIU_EM_USO });
        if chegou || (!a.convida && !self.config.avisar_no_celular) {
            p.oferecido = false;
        }
        let pode = (a.convida || (self.config.avisar_no_celular && a.em_uso))
            && !a.no_estojo_fechado
            && a.sinal >= self.config.sinal_minimo()
            && p.adiado_ate.is_none_or(|t| agora > t);
        if !pode || p.oferecido {
            return;
        }
        p.oferecido = true;
        diario::escreve(&format!("fone por perto: {} dBm, convida={} em_uso={}", a.sinal, a.convida, a.em_uso));
        if self.config.conectar_sozinho {
            self.conecta();
        } else {
            self.saida.cartao(&Cartao::Perto { sinal: a.sinal, em_uso: a.em_uso }, &self.config);
        }
    }

    fn aprende_dono(&mut self, a: &Anuncio, agora: Instant) {
        if self.config.dono.is_some() || !a.em_uso || a.dono == 0 || a.sinal < -80 {
            return;
        }
        let p = &mut self.proximidade;
        p.repeticoes = if p.candidato.is_some_and(|(d, _)| d == a.dono) { p.repeticoes + 1 } else { 1 };
        p.candidato = Some((a.dono, agora));
        if p.repeticoes >= 4 {
            self.guarda_dono(a.dono);
        }
    }

    fn guarda_dono(&mut self, d: u16) {
        diario::escreve("identificação do fone aprendida");
        self.config.dono = Some(d);
        self.config.salva();
    }

    pub(super) fn proximidade_ligou(&mut self, agora: Instant) {
        let p = &mut self.proximidade;
        p.perto = None;
        p.oferecido = true;
        if p.conectando_ate.take().is_some() && self.config.dono.is_none() {
            if let Some((d, _)) = p.candidato.filter(|(d, t)| *d != 0 && agora - *t < Duration::from_secs(20)) {
                self.guarda_dono(d);
            }
        }
    }

    pub(super) fn adia_convite(&mut self) {
        self.proximidade.adiado_ate = Some(Instant::now() + ADIAMENTO);
    }

    pub(super) fn conecta(&mut self) {
        let Some(end) = self.conexao.endereco else {
            return self.erro("conectar", tr("Pareie o Buds4 Pro nas configurações do Windows primeiro."));
        };
        let agora = Instant::now();
        self.proximidade.conectando_ate = Some(agora + Duration::from_secs(20));
        self.mudou = true;
        if self.config.troca_automatica && !self.conexao.ligado {
            self.proximidade.ligar_som_ate = Some(agora + Duration::from_secs(6));
            self.marca_antes(end, agora);
        } else {
            self.liga_som(end);
        }
    }

    pub(super) fn tique_som_do_fone(&mut self, agora: Instant) {
        let Some(limite) = self.proximidade.ligar_som_ate else { return };
        if agora < limite && !self.conexao.marcado_ha(agora, Duration::from_millis(300)) {
            return;
        }
        self.proximidade.ligar_som_ate = None;
        if let Some(end) = self.conexao.endereco {
            self.liga_som(end);
        }
    }

    fn liga_som(&mut self, end: u64) {
        let tx = self.tx.clone();
        std::thread::spawn(move || {
            b4_windows::inicia_com();
            let _ = tx.send(Evento::AudioPedido(audio::conecta(end)));
        });
    }

    pub(super) fn audio_respondeu(&mut self, ok: bool) {
        if !ok {
            self.proximidade.conectando_ate = None;
            self.mudou = true;
            self.erro("conectar", tr("O Windows não aceitou o pedido de conexão."));
        }
    }
}
