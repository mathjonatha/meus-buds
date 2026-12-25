use super::Motor;
use crate::diario;
use b4_protocolo::{Canal, Comando, Multiponto};
use b4_windows::audio::SaidaDoFone;
use b4_windows::midia::{Midia, Tecla};
use std::time::{Duration, Instant};

const INTENCAO: Duration = Duration::from_secs(1);
const FALHA: Duration = Duration::from_millis(400);
const FIM: Duration = Duration::from_secs(2);

#[derive(Default, Debug)]
pub struct Demanda {
    inicio: Option<Instant>,
    ultimo: Option<Instant>,
    usada: bool,
}

impl Demanda {
    pub fn passo(&mut self, som: bool, certeza: impl FnOnce() -> bool, t: Instant) -> bool {
        if som {
            self.ultimo = Some(t);
            let i = *self.inicio.get_or_insert(t);
            if !self.usada && (t - i >= INTENCAO || certeza()) {
                self.usada = true;
                return true;
            }
        } else if self.ultimo.is_some_and(|u| t - u > if self.usada { FIM } else { FALHA }) {
            *self = Self::default();
        }
        false
    }
    pub fn ativa(&self) -> bool {
        self.usada
    }
}

#[derive(Default)]
pub struct Troca {
    demanda: Demanda,
    saida: Option<SaidaDoFone>,
    trazer_ao_abrir: bool,
    chamado: Chamado,
    retomar: Option<Retomada>,
}

struct Retomada {
    ate: Instant,
    chegou: Option<Instant>,
}

#[derive(Default, Debug)]
pub struct Chamado {
    desde: Option<Instant>,
    usado: bool,
}

impl Chamado {
    pub fn passo(&mut self, toca: bool, pode: bool, t: Instant) -> bool {
        if !toca {
            *self = Self::default();
            return false;
        }
        let desde = *self.desde.get_or_insert(t);
        if self.usado || !pode || t - desde < INTENCAO {
            return false;
        }
        self.usado = true;
        true
    }
    pub fn gasta(&mut self) {
        self.usado = true;
    }
}

impl Troca {
    pub fn desligou(&mut self) {
        let chamado = std::mem::take(&mut self.chamado);
        *self = Self { chamado, ..Self::default() };
    }
}

impl Motor {
    pub(super) fn tique_chamado(&mut self, agora: Instant) {
        let toca = self.som.tocando.as_ref().is_some_and(|t| t.tocando);
        let pode = self.config.troca_automatica
            && self.config.chamar_ao_tocar
            && !self.conexao.ligado
            && self.proximidade.ouvido_ha_pouco(agora)
            && self.proximidade.conectando_ate.is_none();
        if self.conexao.ligado && toca {
            self.troca.chamado.gasta();
        } else if self.troca.chamado.passo(toca, pode, agora) {
            diario::escreve("algo começou a tocar aqui: chamando o fone");
            self.conecta();
        }
    }

    pub(super) fn perdeu_o_fone(&mut self) {
        if self.config.pausar_ao_perder && self.troca.demanda.ativa() {
            let n = self.midia.as_ref().map_or(0, |m| m.pausa_tudo());
            diario::escreve(&format!("o fone saiu enquanto tocava: {n} pausados"));
        }
        self.troca.chamado.gasta();
    }

    pub(super) fn falta_a_saida(&self) -> bool {
        self.conexao.ligado && self.troca.saida.is_none()
    }

    pub(super) fn chegou_saida(&mut self, endereco: u64, s: Option<SaidaDoFone>) {
        if s.is_some() && self.conexao.ligado && self.conexao.endereco == Some(endereco) {
            self.troca.saida = s;
        }
    }

    pub(super) fn tique_troca(&mut self, agora: Instant) {
        if !self.conexao.ligado {
            return;
        }
        let t = &mut self.troca;
        let som = match t.saida.as_ref().map(SaidaDoFone::tem_som) {
            Some(Some(s)) => s,
            Some(None) => {
                t.saida = None;
                false
            }
            None => false,
        };
        let midia = self.midia.as_ref().filter(|_| self.som.tocando.is_some());
        let comecou = t.demanda.passo(som, || midia.is_some_and(Midia::toca), agora);
        if t.trazer_ao_abrir && (self.conexao.aberta(Canal::Troca) || self.conexao.aberta(Canal::Ajustes)) {
            self.troca.trazer_ao_abrir = false;
            self.pede_audio();
        }
        if comecou && self.config.troca_automatica && self.estado.multiponto.is_some_and(|m| !m.aqui && !m.em_chamada) {
            diario::escreve("som começou aqui: pedindo o áudio");
            self.troca.retomar = Some(Retomada { ate: agora + Duration::from_secs(5), chegou: None });
            self.envia(Comando::TrazAudio);
        }
        self.retoma(agora);
    }

    fn retoma(&mut self, agora: Instant) {
        let Some(r) = &mut self.troca.retomar else { return };
        if agora > r.ate {
            self.troca.retomar = None;
            return;
        }
        if !self.estado.multiponto.is_some_and(|m| m.aqui) {
            return;
        }
        if agora - *r.chegou.get_or_insert(agora) < Duration::from_millis(500) {
            return;
        }
        self.troca.retomar = None;
        if let Some(m) = self.midia.as_ref().filter(|m| self.som.tocando.is_some() && !m.toca()) {
            diario::escreve("o fone pausou a música na troca: retomando");
            m.tecla(Tecla::Tocar);
        }
    }

    pub(super) fn foco_mudou(&mut self, antes: Option<Multiponto>) {
        let perdeu = antes.is_some_and(|m| m.aqui) && self.estado.multiponto.is_some_and(|m| !m.aqui);
        if perdeu {
            self.ouve_microfone(false);
        }
        if perdeu && self.config.pausar_ao_perder && self.troca.demanda.ativa() {
            let n = self.midia.as_ref().map_or(0, |m| m.pausa_tudo());
            diario::escreve(&format!("o áudio foi para outro aparelho: {n} pausados"));
        }
    }

    pub(super) fn traz_audio(&mut self) {
        if !self.conexao.ligado {
            return self.conecta();
        }
        if self.conexao.aberta(Canal::Troca) || self.conexao.aberta(Canal::Ajustes) {
            self.pede_audio();
        } else {
            self.troca.trazer_ao_abrir = true;
            self.tenta_agora();
        }
    }

    pub(super) fn pede_audio(&mut self) {
        let pela_troca = self.conexao.aberta(Canal::Troca);
        self.envia(if pela_troca { Comando::TrazAudio } else { Comando::TrazAudioPelosAjustes });
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn um_pedido_por_reproducao() {
        let t0 = Instant::now();
        let ms = |n| t0 + Duration::from_millis(n);
        let mut d = Demanda::default();
        assert!(!d.passo(true, || false, ms(0)));
        assert!(!d.passo(false, || false, ms(300)), "falha curta não zera");
        assert!(!d.passo(true, || false, ms(800)));
        assert!(d.passo(true, || false, ms(1000)));
        assert!(!d.passo(true, || false, ms(5000)), "não insiste");
        d.passo(false, || false, ms(7100));
        assert!(!d.ativa());
    }

    #[test]
    fn play_de_verdade_pede_na_hora() {
        let mut d = Demanda::default();
        assert!(d.passo(true, || true, Instant::now()));
        assert!(!d.passo(true, || true, Instant::now()), "um pedido só");
    }

    #[test]
    fn chama_uma_vez_por_play() {
        let t0 = Instant::now();
        let s = |n| t0 + Duration::from_secs(n);
        let mut c = Chamado::default();
        assert!(!c.passo(true, true, s(0)));
        assert!(c.passo(true, true, s(1)));
        assert!(!c.passo(true, true, s(9)), "não insiste");
        c.passo(false, true, s(10));
        c.passo(true, true, s(11));
        assert!(c.passo(true, true, s(12)), "novo play");
        c.passo(false, true, s(13));
        c.gasta();
        assert!(!c.passo(true, true, s(15)), "já tocava quando o fone saiu");
    }

    #[test]
    fn espera_o_fone_aparecer() {
        let t0 = Instant::now();
        let mut c = Chamado::default();
        c.passo(true, false, t0);
        assert!(!c.passo(true, false, t0 + Duration::from_secs(5)));
        assert!(c.passo(true, true, t0 + Duration::from_secs(6)));
    }

    #[test]
    fn notificacao_curta_nao_conta() {
        let t0 = Instant::now();
        let mut d = Demanda::default();
        d.passo(true, || false, t0);
        d.passo(false, || false, t0 + Duration::from_millis(600));
        assert!(!d.passo(true, || false, t0 + Duration::from_millis(1200)));
    }
}
