use b4_idioma::tr;
use super::{Evento, Motor};
use crate::diario;
use b4_windows::audio::{Escuta, Fim};

#[derive(Default)]
pub struct Ouvir {
    ativa: Option<Escuta>,
    vez: u32,
}

impl Ouvir {
    pub fn ativa(&self) -> bool {
        self.ativa.is_some()
    }
}

pub(super) fn explica(f: Fim) -> &'static str {
    match f {
        Fim::SemFone => tr("O som do fone saiu deste computador."),
        Fim::SemMicrofone => tr("Não encontrei o microfone escolhido."),
        Fim::SemPermissao => tr("O Windows está bloqueando o microfone. Libere em Configurações, Privacidade, Microfone."),
        Fim::Falhou(_) => tr("O microfone não pôde ser aberto agora."),
    }
}

impl Motor {
    pub(super) fn ouve_microfone(&mut self, liga: bool) {
        self.ouvir.vez += 1;
        self.ouvir.ativa = None;
        self.mudou = true;
        if !liga {
            return;
        }
        let Some(end) = self.conexao.endereco.filter(|_| self.conexao.ligado) else {
            return self.erro("escuta", tr("Conecte o fone a este computador primeiro."));
        };
        let (vez, tx) = (self.ouvir.vez, self.tx.clone());
        let fim = move |f| drop(tx.send(Evento::EscutaAcabou(vez, f)));
        diario::escreve("ouvindo pelo microfone");
        if self.estado.multiponto.is_some_and(|m| !m.aqui && !m.em_chamada) {
            self.pede_audio();
        }
        self.ouvir.ativa = Some(Escuta::comeca(self.config.escuta_microfone.clone(), end, self.config.escuta_volume.into(), fim));
    }

    pub(super) fn escuta_acabou(&mut self, vez: u32, f: Fim) {
        if vez != self.ouvir.vez {
            return;
        }
        diario::escreve(&format!("a escuta do microfone terminou: {f:?}"));
        self.ouvir.ativa = None;
        self.mudou = true;
        self.erro("escuta", explica(f));
    }

    pub(super) fn escuta_configurou(&mut self, outro_microfone: bool) {
        if outro_microfone && self.ouvir.ativa() {
            self.ouve_microfone(true);
        } else if let Some(e) = &self.ouvir.ativa {
            e.volume(self.config.escuta_volume.into());
        }
    }
}
