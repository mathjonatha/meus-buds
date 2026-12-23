mod memoria;
mod nomes;
mod novidades;

use b4_protocolo::{aprende_eixo, comando_de, Ajustes, Canal, Comando, Daqui, DetectorCabeca, Eixos, Estado, GestoCabeca, Leitor, Quaternio};
use serde::de::DeserializeOwned;
use serde_json::{json, Value};

pub struct Nucleo {
    leitor: Leitor,
    estado: Estado,
    detector: DetectorCabeca,
    daqui: Daqui,
}

impl Default for Nucleo {
    fn default() -> Self {
        Self { leitor: Leitor::novo(Canal::Ajustes), estado: Estado::default(), detector: DetectorCabeca::default(), daqui: Daqui::default() }
    }
}

fn pega<T: DeserializeOwned>(p: &Value, nome: &str) -> Result<T, String> {
    serde_json::from_value(p[nome].clone()).map_err(|_| format!("faltou {nome}"))
}

fn ficha(c: &Comando) -> Value {
    json!({ "id": c.id(), "confirma": c.confirma(), "silencioso": c.silencioso(), "quadro": c.quadro() })
}

impl Nucleo {
    pub fn atende(&mut self, p: &Value) -> Result<Value, String> {
        let f: String = pega(p, "f")?;
        Ok(match f.as_str() {
            "recebe" => {
                let bytes: Vec<u8> = pega(p, "bytes")?;
                let quadros = self.leitor.alimenta(&bytes);
                Value::Array(quadros.iter().filter_map(|q| novidades::conta(&mut self.estado, q)).collect())
            }
            "ajusta" => {
                let chave: String = pega(p, "chave")?;
                let mut novo = self.estado.clone();
                let cs = comando_de(&mut novo, &chave, &p["valor"])?;
                self.estado = novo;
                json!({ "estado": self.estado, "comandos": cs.iter().map(ficha).collect::<Vec<_>>() })
            }
            "comando" => ficha(&nomes::comando(&pega::<String>(p, "nome")?, &p["dados"])?),
            "repoe" => {
                let mut v = serde_json::to_value(&self.estado.ajustes).map_err(|e| e.to_string())?;
                v[pega::<String>(p, "chave")?] = p["valor"].clone();
                self.estado.ajustes = serde_json::from_value(v).map_err(|e| e.to_string())?;
                json!(self.estado)
            }
            "desfaz" => {
                let mut alvo: Ajustes = pega(p, "original")?;
                alvo.modo = self.estado.ajustes.modo;
                let cs = alvo.comandos_desde(&self.estado.ajustes);
                self.estado.ajustes.assume_silenciosos(&alvo);
                json!({ "estado": self.estado, "comandos": cs.iter().map(ficha).collect::<Vec<_>>() })
            }
            "caiu" => {
                self.leitor = Leitor::novo(Canal::Ajustes);
                self.estado.desconecta();
                self.daqui.desligou();
                json!(self.estado)
            }
            "estado" => json!(self.estado),
            "aceita_modo" => json!(self.estado.aceita_modo(pega(p, "modo")?)),
            "som_chegou" => json!(self.daqui.passo(&self.estado, pega(p, "t")?)),
            "cabeca_inicia" => {
                let padrao = Eixos::default();
                let (sim, nao) = (pega(p, "sim").unwrap_or(padrao.sim), pega(p, "nao").unwrap_or(padrao.nao));
                self.detector = DetectorCabeca::novo(Eixos { sim, nao });
                Value::Null
            }
            "cabeca_passo" => {
                let gesto = self.detector.passo(pega(p, "q")?, pega(p, "t")?);
                json!({ "sim": gesto.map(|g| g == GestoCabeca::Sim), "inclinacao": self.detector.inclinacao() })
            }
            "cabeca_centraliza" => {
                self.detector.centraliza();
                Value::Null
            }
            "cabeca_aprende" => json!(aprende_eixo(&pega::<Vec<Quaternio>>(p, "leituras")?)),
            _ => return Err(format!("pedido desconhecido: {f}")),
        })
    }
}

#[cfg(test)]
mod testes;
