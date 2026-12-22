use super::{ambiente, toques, Comando};
use crate::estado::Ajustes;

impl Ajustes {
    pub fn assume_silenciosos(&mut self, alvo: &Ajustes) {
        self.acao_e = alvo.acao_e;
        self.acao_d = alvo.acao_d;
        self.eq_adaptativo = alvo.eq_adaptativo;
        self.bixby_idioma = alvo.bixby_idioma;
    }

    pub fn comandos_desde(&self, atual: &Ajustes) -> Vec<Comando> {
        let mut c = Vec::new();
        macro_rules! se {
            ($($campo:ident => $cmd:ident),* $(,)?) => { $( if self.$campo != atual.$campo { c.push(Comando::$cmd(self.$campo)); } )* };
        }
        se!(
            nivel_anc => NivelAnc, volume_ambiente => VolumeAmbiente, conversa_tempo => ConversaTempo,
            conversa => Conversa, sirene => Sirene, um_fone => UmFone, volume_adaptativo => VolumeAdaptativo,
            pausa_auto => PausaAuto, amb_extra => AmbienteExtra, eq_adaptativo => EqAdaptativo, balanco => Balanco,
            conexao_continua => ConexaoContinua, propria_voz => PropriaVoz, caminho_chamada => CaminhoChamada,
            chamada_nitida => ChamadaNitida, baixa_latencia => BaixaLatencia, falar_sem_parar => FalarSemParar,
            comandos_voz => ComandosVoz, bixby => Bixby, bixby_idioma => BixbyIdioma,
        );
        if (self.nivel_adaptativo, self.sons_altos) != (atual.nivel_adaptativo, atual.sons_altos) {
            if let Some(nivel) = self.nivel_adaptativo {
                c.push(Comando::Adaptativo { nivel, sons_altos: self.sons_altos });
            }
        }
        if ambiente(self) != ambiente(atual) {
            c.push(ambiente(self));
        }
        if toques(self) != toques(atual) {
            c.push(toques(self));
        }
        if (self.acao_e, self.acao_d) != (atual.acao_e, atual.acao_d) && self.acao_e > 0 && self.acao_d > 0 {
            c.push(Comando::AcaoSegurar(self.acao_e, self.acao_d));
        }
        if (self.ciclo_e, self.ciclo_d) != (atual.ciclo_e, atual.ciclo_d) {
            c.push(Comando::Ciclo(self.ciclo_e, self.ciclo_d));
        }
        if (self.espacial, self.rastreio) != (atual.espacial, atual.rastreio) {
            c.push(Comando::Espacial { audio: self.espacial, rastreio: self.rastreio });
        }
        if self.modo != atual.modo {
            c.push(Comando::Modo(self.modo));
        }
        let bandas = self.eq_bandas.filter(|_| self.eq_bandas != atual.eq_bandas || (self.eq == 7 && self.modo != atual.modo));
        if let Some(b) = bandas {
            c.push(Comando::EqBandas(b));
        }
        if self.eq != atual.eq || bandas.is_some() {
            c.push(Comando::Eq(self.eq));
        }
        c
    }
}
