use b4_idioma::tr;
use super::Motor;
use crate::diario;
use b4_protocolo::{Comando, Consulta, Novidade, Quadro};
use serde_json::json;
use std::time::{Duration, Instant};

impl Motor {
    pub(super) fn recebe(&mut self, q: &Quadro) {
        let antes = self.estado.clone();
        let primeira = !self.estado.sincronizado;
        let n = self.estado.aplica(q);
        match n {
            Novidade::Nada => return,
            Novidade::StatusCompleto if primeira => self.primeira_sincronia(),
            Novidade::StatusCompleto | Novidade::Estado => {}
            Novidade::BandasEq => self.guarda_original(),
            Novidade::Confirmado(id, _) => {
                self.confirmou(id);
                if id == 0x78 && self.estado.ajustes.modo != antes.ajustes.modo {
                    self.reaplica_bandas();
                }
            }
            Novidade::ModoMudou => self.reaplica_bandas(),
            Novidade::BuscaParou => self.som.buscando = false,
            Novidade::Encaixe(e, d) => {
                self.envia(Comando::Encaixe(false));
                self.saida.sinal("encaixe", json!({ "e": e, "d": d }));
            }
            Novidade::Autoteste(erros) => self.saida.sinal("autoteste", json!({ "erros": erros })),
            Novidade::AcaoDoApp(esquerdo) => {
                diario::escreve(&format!("apertar e segurar: {:02X?}", q.dados));
                let a = if esquerdo { &self.config.segurar_e } else { &self.config.segurar_d }.clone();
                self.age(&a);
            }
            Novidade::Bixby => {
                diario::escreve("comando de voz: Bixby");
                let a = self.config.bixby_acao.clone();
                self.age(&a);
            }
            Novidade::Cabeca(v) => return self.moveu(v),
            Novidade::Superaquecimento => {
                diario::escreve("o fone avisou superaquecimento");
                self.saida.sinal("aviso", json!({ "texto": tr("O fone está quente. Tire-o do ouvido por alguns minutos.") }));
            }
        }
        if antes.lugar_e != self.estado.lugar_e || antes.lugar_d != self.estado.lugar_d {
            let e = &self.estado;
            diario::escreve(&format!("posição: {:?} / {:?}, estojo {:?}", e.lugar_e, e.lugar_d, e.bateria_estojo));
            self.lugar_mudou(&antes);
        }
        if (antes.bateria_e, antes.bateria_d) != (self.estado.bateria_e, self.estado.bateria_d) {
            self.confere_bateria();
        }
        self.confere_estojo();
        self.confere_carga();
        self.tique_fila(Instant::now());
        if antes.ajustes.modo != self.estado.ajustes.modo {
            diario::escreve(&format!("modo de ruído: {}", self.estado.ajustes.modo));
        }
        if antes.multiponto != self.estado.multiponto {
            diario::escreve(&format!("áudio: {:?}", self.estado.multiponto));
            self.foco_mudou(antes.multiponto);
        }
        self.mudou = true;
    }

    fn primeira_sincronia(&mut self) {
        self.envia(Comando::Identifica);
        self.envia(Comando::LerEq);
        for c in [Consulta::Multiponto, Consulta::Diagnostico, Consulta::Estojo, Consulta::Serie, Consulta::Ciclos] {
            self.envia(Comando::Consulta(c));
        }
        self.som.eq_reaplicado = Some(Instant::now());
        self.mostra_conectado();
    }

    fn reaplica_bandas(&mut self) {
        let recente = self.som.eq_reaplicado.is_some_and(|t| t.elapsed() < Duration::from_millis(700));
        if let (7, Some(b), false) = (self.estado.ajustes.eq, self.estado.ajustes.eq_bandas, recente) {
            self.som.eq_reaplicado = Some(Instant::now());
            self.envia(Comando::EqBandas(b));
            self.envia(Comando::Eq(7));
        }
    }
}
