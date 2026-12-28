use b4_idioma::tr;
use super::Motor;
use b4_protocolo::{comando_de, Ajustes, Comando};
use serde_json::{json, Value};
use std::collections::VecDeque;
use std::time::{Duration, Instant};

const RESPOSTA: Duration = Duration::from_secs(3);
const SILENCIO: Duration = Duration::from_millis(400);
const PASSO: Duration = Duration::from_millis(60);

struct Pendente {
    id: u8,
    chave: String,
    antes: Value,
    posto: Value,
    silencioso: bool,
    prazo: Instant,
}

#[derive(Default)]
pub struct Envio {
    fila: VecDeque<Comando>,
    pendentes: Vec<Pendente>,
    ultimo: Option<Instant>,
}

impl Envio {
    pub fn tem_fila(&self) -> bool {
        !self.fila.is_empty()
    }
    pub fn ocupado_por_ajuste(&self) -> bool {
        !self.pendentes.is_empty()
    }
    pub fn limpa(&mut self) {
        self.fila.clear();
        self.pendentes.clear();
    }
    fn poe(&mut self, c: Comando) {
        let repetivel = !matches!(c, Comando::Eq(_) | Comando::EqBandas(_) | Comando::SensorLiga | Comando::SensorDesliga);
        if repetivel && c.confirma() {
            self.fila.retain(|x| x.id() != c.id());
        }
        if c.silencioso() {
            self.fila.push_back(c.clone());
        }
        self.fila.push_back(c);
    }
}

fn campo(a: &Ajustes, chave: &str) -> Value {
    serde_json::to_value(a).ok().and_then(|v| v.get(chave).cloned()).unwrap_or(Value::Null)
}
fn com_campo(a: &Ajustes, chave: &str, valor: Value) -> Option<Ajustes> {
    let mut v = serde_json::to_value(a).ok()?;
    v.as_object_mut()?.insert(chave.into(), valor);
    serde_json::from_value(v).ok()
}

fn recusa(chave: &str, fones: usize) -> &'static str {
    match chave {
        "modo" if fones == 1 => tr("Com um fone só, este modo não liga. Coloque o outro, ou ligue “Controlar ruído com um fone só” em Som."),
        "modo" => tr("O controle de ruído só liga com os fones no ouvido."),
        _ => tr("O fone não aceitou este ajuste agora."),
    }
}

impl Motor {
    pub(super) fn envia(&mut self, c: Comando) {
        self.envio.poe(c);
    }

    pub(super) fn ajusta(&mut self, chave: &str, valor: &Value) {
        if !self.estado.sincronizado {
            return self.erro(chave, tr("O fone não está conectado."));
        }
        self.guarda_original();
        let antes = campo(&self.estado.ajustes, chave);
        match comando_de(&mut self.estado, chave, valor) {
            Err(e) => self.erro(chave, tr(e.leak())),
            Ok(cs) => {
                let ultimo = cs.last().map(|c| (c.id(), c.silencioso()));
                for c in cs {
                    self.envia(c);
                }
                if let Some((id, silencioso)) = ultimo {
                    let posto = campo(&self.estado.ajustes, chave);
                    let prazo = Instant::now() + if silencioso { SILENCIO } else { RESPOSTA };
                    let i = self.envio.pendentes.iter().position(|p| p.chave == chave);
                    let antes = i.map_or(antes, |i| self.envio.pendentes.remove(i).antes);
                    self.envio.pendentes.push(Pendente { id, chave: chave.into(), antes, posto, silencioso, prazo });
                }
                self.saida.sinal("enviando", json!({ "chave": chave }));
                self.mudou = true;
            }
        }
    }

    pub(super) fn valor(&self, chave: &str) -> Value {
        campo(&self.estado.ajustes, chave)
    }

    pub(super) fn confirmou(&mut self, id: u8) {
        if let Some(i) = self.envio.pendentes.iter().position(|p| p.id == id) {
            let p = self.envio.pendentes.remove(i);
            if self.valor(&p.chave) == p.posto {
                self.saida.sinal("confirmado", json!({ "chave": p.chave }));
            } else {
                self.erro(&p.chave, recusa(&p.chave, self.estado.no_ouvido()));
            }
        }
        self.mudou = true;
    }

    pub(super) fn tique_envio(&mut self, agora: Instant) {
        if self.envio.ultimo.is_none_or(|t| agora - t >= PASSO) {
            if let Some(c) = self.envio.fila.pop_front() {
                self.envio.ultimo = Some(agora);
                if matches!(c, Comando::TrazAudio | Comando::TrazAudioPelosAjustes) {
                    crate::diario::escreve(&format!("pedido de áudio enviado, {} na fila", self.envio.fila.len()));
                }
                if !self.conexao.escreve(c.canal(), &c.quadro()) {
                    crate::diario::escreve(&format!("não enviou {:02X}", c.id()));
                }
            }
        }
        if self.envio.tem_fila() {
            return;
        }
        while let Some(i) = self.envio.pendentes.iter().position(|p| agora >= p.prazo) {
            let p = self.envio.pendentes.remove(i);
            if p.silencioso {
                self.saida.sinal("enviado", json!({ "chave": p.chave }));
                continue;
            }
            if let Some(a) = com_campo(&self.estado.ajustes, &p.chave, p.antes) {
                self.estado.ajustes = a;
            }
            self.mudou = true;
            self.erro(&p.chave, tr("O fone não respondeu. O ajuste voltou ao que era."));
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn arrastar_manda_so_o_ultimo() {
        let mut e = Envio::default();
        for n in 0..4 {
            e.poe(Comando::NivelAnc(n));
        }
        e.poe(Comando::Modo(1));
        assert_eq!(e.fila, [Comando::NivelAnc(3), Comando::Modo(1)]);
    }

    #[test]
    fn cada_silencioso_sai_duas_vezes_na_ordem() {
        let mut e = Envio::default();
        for c in [Comando::AcaoSegurar(2, 2), Comando::Sirene(true), Comando::EqAdaptativo(true), Comando::BixbyIdioma(1)] {
            e.poe(c);
        }
        assert_eq!(e.fila.iter().map(Comando::id).collect::<Vec<_>>(), [0x92, 0x92, 0xDE, 0xDA, 0xDA, 0x99, 0x99]);
        e.poe(Comando::AcaoSegurar(3, 3));
        assert_eq!(e.fila.iter().filter(|c| c.id() == 0x92).count(), 2, "o novo troca as duas cópias do antigo");
    }

    #[test]
    fn devolve_um_campo() {
        let a = Ajustes { modo: 2, sirene: true, ..Default::default() };
        let b = com_campo(&a, "modo", json!(1)).unwrap();
        assert_eq!((b.modo, b.sirene), (1, true));
        assert_eq!(campo(&a, "modo"), json!(2));
    }
}
