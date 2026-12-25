use b4_idioma::tr;
use super::Motor;
use b4_protocolo::{aprende_eixo, Comando, DetectorCabeca, Eixos, GestoCabeca, Quaternio};
use serde_json::json;
use std::time::{Duration, Instant};

const MANTER: Duration = Duration::from_secs(2);
const AULA: Duration = Duration::from_secs(6);
const CURVADO: Duration = Duration::from_secs(3 * 60);

struct Ensino {
    sim: bool,
    fim: Option<Instant>,
    desiste: Instant,
    leituras: Vec<Quaternio>,
}

#[derive(Default)]
pub struct Cabeca {
    ensino: Option<Ensino>,
    detector: DetectorCabeca,
    inicio: Option<Instant>,
    rastreio_antes: bool,
    mantido: Option<Instant>,
    curvado_desde: Option<Instant>,
    pub testando_ate: Option<Instant>,
    testes: u32,
    gravacao: Vec<(f32, [f32; 4])>,
}

impl Cabeca {
    pub fn desligou(&mut self) {
        *self = Self::default();
    }
}

impl Motor {
    pub(super) fn tique_cabeca(&mut self, agora: Instant) {
        self.confere_ensino(agora);
        let testa = self.cabeca.testando_ate.is_some_and(|t| agora < t);
        if !testa && !self.cabeca.gravacao.is_empty() {
            let g = std::mem::take(&mut self.cabeca.gravacao);
            self.cabeca.testes += 1;
            crate::arquivos::grava(&format!("cabeca-{}.json", self.cabeca.testes % 6), &g);
            crate::diario::escreve(&format!("teste de gestos {}: {} leituras", self.cabeca.testes % 6, g.len()));
        }
        let usando = self.estado.lugar_e.no_ouvido() || self.estado.lugar_d.no_ouvido();
        let quer = self.estado.sincronizado && usando && (testa || self.cabeca.ensino.is_some() || !self.poupa_sensor() && (self.config.gestos_cabeca || self.config.postura));
        match (quer, self.cabeca.inicio) {
            (true, None) => {
                self.cabeca.detector = DetectorCabeca::novo(self.eixos());
                self.cabeca.rastreio_antes = self.estado.ajustes.rastreio;
                self.cabeca.inicio = Some(agora);
                self.cabeca.mantido = Some(agora);
                self.envia(Comando::Espacial { audio: self.estado.ajustes.espacial, rastreio: true });
                self.envia(Comando::SensorLiga);
            }
            (true, Some(_)) if self.cabeca.mantido.is_none_or(|t| agora - t >= MANTER) => {
                self.cabeca.mantido = Some(agora);
                self.envia(Comando::SensorMantem);
            }
            (false, Some(_)) => {
                self.cabeca.inicio = None;
                self.cabeca.curvado_desde = None;
                self.envia(Comando::SensorDesliga);
                self.envia(Comando::Espacial { audio: self.estado.ajustes.espacial, rastreio: self.cabeca.rastreio_antes });
            }
            _ => {}
        }
    }

    pub(super) fn moveu(&mut self, q: [f32; 4]) {
        let Some(i) = self.cabeca.inicio else { return };
        if let Some(e) = &mut self.cabeca.ensino {
            e.fim.get_or_insert_with(|| Instant::now() + AULA);
            e.leituras.push(q);
            return;
        }
        let t = i.elapsed().as_secs_f64();
        let gesto = self.cabeca.detector.passo(q, t);
        if self.cabeca.testando_ate.is_some_and(|t| Instant::now() < t) {
            self.cabeca.gravacao.push((t as f32, q));
        }
        if let Some(g) = gesto {
            let sim = g == GestoCabeca::Sim;
            crate::diario::escreve(if sim { "cabeça: sim" } else { "cabeça: não" });
            self.saida.sinal("gesto", json!({ "sim": sim }));
            let testa = self.cabeca.testando_ate.is_some_and(|t| Instant::now() < t);
            if self.config.gestos_cabeca && !testa {
                let a = if sim { &self.config.gesto_sim } else { &self.config.gesto_nao }.clone();
                self.age(&a);
            }
        }
        if self.config.postura {
            self.confere_postura();
        }
    }

    fn eixos(&self) -> Eixos {
        let p = Eixos::default();
        Eixos { sim: self.config.eixo_sim.unwrap_or(p.sim), nao: self.config.eixo_nao.unwrap_or(p.nao) }
    }

    pub(super) fn ensina(&mut self, sim: bool) {
        if !self.estado.lugar_e.no_ouvido() && !self.estado.lugar_d.no_ouvido() {
            return self.erro("ensinar", tr("Coloque os fones no ouvido primeiro."));
        }
        let desiste = Instant::now() + Duration::from_secs(12);
        self.cabeca.ensino = Some(Ensino { sim, fim: None, desiste, leituras: Vec::new() });
    }

    fn confere_ensino(&mut self, agora: Instant) {
        if self.cabeca.ensino.as_ref().is_none_or(|e| agora < e.fim.unwrap_or(e.desiste)) {
            return;
        }
        let Some(e) = self.cabeca.ensino.take() else { return };
        let eixo = aprende_eixo(&e.leituras);
        crate::diario::escreve(&format!("ensino de {}: {} leituras, eixo {eixo:.2?}", if e.sim { "sim" } else { "não" }, e.leituras.len()));
        if let Some(x) = eixo {
            *if e.sim { &mut self.config.eixo_sim } else { &mut self.config.eixo_nao } = Some(x);
            self.config.salva();
            self.cabeca.detector.eixos = self.eixos();
        }
        self.saida.sinal("ensinou", json!({ "sim": e.sim, "ok": eixo.is_some() }));
        self.mudou = true;
    }

    fn confere_postura(&mut self) {
        let agora = Instant::now();
        if self.cabeca.detector.inclinacao().is_none_or(|g| g < f32::from(self.config.postura_graus)) {
            self.cabeca.curvado_desde = None;
            return;
        }
        let desde = *self.cabeca.curvado_desde.get_or_insert(agora);
        if agora - desde >= CURVADO {
            self.cabeca.curvado_desde = Some(agora);
            self.saida.cartao(&super::Cartao::Postura, &self.config);
        }
    }

    pub(super) fn centraliza_cabeca(&mut self) {
        self.cabeca.detector.centraliza();
        self.cabeca.curvado_desde = None;
    }
}
