use b4_idioma::tr;
use super::Motor;
use crate::ia::janela::{self, EmUso};
use b4_windows::sistema::Frente;
use b4_protocolo::Comando;
use b4_windows::audio::{self, EstadoDoMicrofone};
use b4_windows::midia::Tocando;
use std::time::Instant;

#[derive(Default)]
pub struct Som {
    pub tocando: Option<Tocando>,
    pub microfone: Option<EstadoDoMicrofone>,
    pub buscando: bool,
    pub em_uso: EmUso,
    pub eq_reaplicado: Option<Instant>,
    microfone_em: Option<Instant>,
}

fn trocou(antes: Option<&EstadoDoMicrofone>, agora: Option<&EstadoDoMicrofone>) -> Option<bool> {
    let (a, b) = (antes?, agora?);
    (a.aparelho == b.aparelho && a.mudo != b.mudo).then_some(b.mudo)
}

impl Motor {
    pub(super) fn viu_som(&mut self, t: Option<Tocando>, frente: Option<&Frente>, jogo: bool) {
        if t != self.som.tocando {
            self.som.tocando = t;
            self.mudou = true;
        }
        if frente.is_none_or(|f| f.exe != "meus-buds.exe") {
            let em_uso = frente.map(|f| janela::le(f, jogo)).unwrap_or_default();
            self.mudou |= em_uso != self.som.em_uso;
            self.som.em_uso = em_uso;
        }
        if self.som.buscando && self.algum_no_ouvido() {
            self.para_busca();
            self.erro("busca", tr("Um fone voltou ao ouvido. O som foi interrompido."));
        }
    }

    pub(super) fn confere_microfone(&mut self) {
        self.viu_microfone(audio::microfone(), Instant::now());
        self.som.microfone_em = Some(Instant::now());
    }

    pub(super) fn viu_microfone(&mut self, agora: Option<EstadoDoMicrofone>, desde: Instant) {
        if self.som.microfone_em.is_some_and(|t| desde < t) {
            return;
        }
        if agora == self.som.microfone {
            return;
        }
        let antes = std::mem::replace(&mut self.som.microfone, agora);
        self.mudou = true;
        if let Some(mudo) = trocou(antes.as_ref(), self.som.microfone.as_ref()) {
            self.saida.sinal("microfone", serde_json::json!({ "mudo": mudo }));
            if self.config.aviso_de_microfone {
                self.saida.microfone_mudou(mudo, &self.config);
            }
        }
    }

    fn algum_no_ouvido(&self) -> bool {
        self.estado.lugar_e.no_ouvido() || self.estado.lugar_d.no_ouvido()
    }

    pub(super) fn busca(&mut self, lado: &str) {
        if !self.estado.sincronizado {
            return self.erro("busca", tr("O fone não está conectado."));
        }
        if self.algum_no_ouvido() {
            return self.erro("busca", tr("Tire os fones do ouvido antes de tocar."));
        }
        self.envia(Comando::BuscaInicia);
        self.envia(Comando::Mudo(lado == "d", lado == "e"));
        self.som.buscando = true;
        self.mudou = true;
    }

    pub(super) fn para_busca(&mut self) {
        self.envia(Comando::BuscaPara);
        self.som.buscando = false;
        self.mudou = true;
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn so_avisa_quando_o_mesmo_microfone_muda() {
        let m = |id: &str, mudo| EstadoDoMicrofone { aparelho: id.into(), mudo };
        assert_eq!(trocou(Some(&m("a", false)), Some(&m("a", true))), Some(true));
        assert_eq!(trocou(Some(&m("a", true)), Some(&m("a", false))), Some(false));
        assert_eq!(trocou(Some(&m("a", false)), Some(&m("b", true))), None, "trocou de microfone");
        assert_eq!(trocou(None, Some(&m("a", true))), None, "acabou de abrir");
    }
}
