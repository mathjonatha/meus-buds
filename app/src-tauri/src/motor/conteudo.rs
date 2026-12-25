use super::{Evento, Motor};
use crate::arquivos;
use crate::ia::categoria;
use crate::ia::conteudo::{chave, descobre, Achado};
use b4_idioma::tr;
use serde_json::{json, Value};
use std::collections::BTreeMap;
use std::time::{Duration, Instant};

const ARQUIVO: &str = "conteudo.json";
const FIRMEZA: Duration = Duration::from_secs(2);
const LIMITE: usize = 3000;

#[derive(Default)]
pub struct Conteudo {
    chave: String,
    desde: Option<Instant>,
    pediu: bool,
    pub achado: Option<Achado>,
    guardados: Option<BTreeMap<String, Achado>>,
}

impl Conteudo {
    fn guardados(&mut self) -> &mut BTreeMap<String, Achado> {
        self.guardados.get_or_insert_with(|| arquivos::le(ARQUIVO).unwrap_or_default())
    }

    fn guarda(&mut self, chave: &str, a: &Achado) {
        let g = self.guardados();
        g.insert(chave.into(), a.clone());
        while g.len() > LIMITE {
            g.pop_first();
        }
        arquivos::grava(ARQUIVO, g);
    }
}

impl Motor {
    pub(super) fn tique_conteudo(&mut self, agora: Instant) {
        if !self.config.auto_conteudo {
            self.conteudo.chave.clear();
            self.conteudo.achado = None;
            return;
        }
        let Some(t) = self.som.tocando.clone().filter(|t| t.tocando) else { return };
        let k = chave(&t);
        if k != self.conteudo.chave {
            let achado = self.conteudo.guardados().get(&k).cloned();
            self.conteudo.pediu = achado.is_some();
            if achado.is_some() {
                self.conteudo.achado = achado;
            }
            self.conteudo.chave = k;
            self.conteudo.desde = Some(agora);
            self.mudou = true;
            return;
        }
        if self.conteudo.pediu || self.conteudo.desde.is_none_or(|d| agora - d < FIRMEZA) {
            return;
        }
        self.conteudo.pediu = true;
        let ia = Some(self.config.ia_cerebro.clone()).filter(|c| self.config.ia_ativa && self.config.ia_perguntar && !c.is_empty());
        let (tx, site) = (self.tx.clone(), self.som.em_uso.site);
        std::thread::spawn(move || {
            b4_windows::inicia_com();
            let a = descobre(&t, site, ia.as_deref());
            let _ = tx.send(Evento::Conteudo(k, a));
        });
    }

    pub(super) fn reconheceu(&mut self, k: String, a: Achado) {
        crate::diario::escreve(&format!("conteúdo: {} por {}", a.categoria, a.fonte));
        if !matches!(a.fonte.as_str(), "nada" | "janela") {
            self.conteudo.guarda(&k, &a);
        }
        if k == self.conteudo.chave {
            self.conteudo.achado = Some(a);
            self.mudou = true;
        }
    }

    pub(super) fn classifica(&mut self, id: &str, genero: &str, fonte: &str) -> Result<Value, String> {
        if id != "outro" && categoria(id).is_none() {
            return Err(tr("Não conheço essa categoria.").into());
        }
        if self.conteudo.chave.is_empty() {
            return Err(tr("Nada está tocando agora.").into());
        }
        self.reconheceu(self.conteudo.chave.clone(), Achado::novo(id, genero, fonte));
        Ok(json!({ "categoria": id }))
    }
}
