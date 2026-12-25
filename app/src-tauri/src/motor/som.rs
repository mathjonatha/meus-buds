use b4_idioma::tr;
use super::Motor;
use crate::ia::janela::{self, EmUso};
use b4_windows::sistema;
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
}

fn trocou(antes: Option<&EstadoDoMicrofone>, agora: Option<&EstadoDoMicrofone>) -> Option<bool> {
    let (a, b) = (antes?, agora?);
    (a.aparelho == b.aparelho && a.mudo != b.mudo).then_some(b.mudo)
}

impl Motor {
    pub(super) fn tique_som(&mut self) {
        let t = self.midia.as_ref().and_then(|m| m.atual());
        if t != self.som.tocando {
            self.som.tocando = t;
            self.mudou = true;
        }
        let olha = self.config.auto_conteudo && self.config.auto_janela;
        let f = olha.then(sistema::janela_da_frente).flatten();
        if f.as_ref().is_none_or(|f| f.exe != "meus-buds.exe") {
            let em_uso = f.map(|f| janela::le(&f, sistema::jogo_em_tela_cheia())).unwrap_or_default();
            self.mudou |= em_uso != self.som.em_uso;
            self.som.em_uso = em_uso;
        }
        self.confere_microfone();
        if self.som.buscando && self.algum_no_ouvido() {
            self.para_busca();
            self.erro("busca", tr("Um fone voltou ao ouvido. O som foi interrompido."));
        }
    }

    pub(super) fn confere_microfone(&mut self) {
        let agora = audio::microfone();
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
