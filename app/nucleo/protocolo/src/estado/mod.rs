mod ajuda;
mod ajustes;
mod confirmado;
mod especiais;
mod informacoes;
mod lugar;
mod novidade;
mod status;

pub use ajustes::Ajustes;
pub use informacoes::Informacoes;
pub use lugar::Lugar;
pub use novidade::Novidade;

use crate::quadro::Quadro;
use ajuda::carga;
use especiais::{bandas, cabeca};
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct Multiponto {
    pub dois_aparelhos: bool,
    pub aqui: bool,
    pub tocando: bool,
    pub em_chamada: bool,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Aparelho {
    Computador,
    Celular,
}

impl Aparelho {
    fn do_som(p: &[u8], aqui: bool, dois: bool) -> Option<Self> {
        match (aqui, p.get(5)) {
            (false, Some(1)) => Some(Self::Computador),
            (false, Some(2)) => Some(Self::Celular),
            (true, _) if dois => Some(Self::Celular),
            _ => None,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Estado {
    pub bateria_e: Option<u8>,
    pub bateria_d: Option<u8>,
    pub bateria_estojo: Option<u8>,
    pub lugar_e: Lugar,
    pub lugar_d: Lugar,
    pub carregando_e: bool,
    pub carregando_d: bool,
    pub carregando_estojo: bool,
    pub cor: Option<u16>,
    pub revisao: u8,
    pub ajustes: Ajustes,
    pub info: Informacoes,
    pub multiponto: Option<Multiponto>,
    pub outro: Option<Aparelho>,
    pub mudo_e: bool,
    pub mudo_d: bool,
    pub sincronizado: bool,
}

impl Estado {
    pub fn menor_carga(&self) -> Option<u8> {
        let lados = [(self.bateria_e, self.carregando_e, self.lugar_e), (self.bateria_d, self.carregando_d, self.lugar_d)];
        lados.iter().filter(|(_, carregando, l)| !carregando && !l.no_estojo()).filter_map(|(b, _, _)| *b).min()
    }

    pub fn desconecta(&mut self) {
        let info = std::mem::take(&mut self.info);
        let ajustes = std::mem::take(&mut self.ajustes);
        *self = Estado { info, ajustes, cor: self.cor, outro: self.outro, bateria_estojo: self.bateria_estojo, ..Default::default() };
    }

    fn lugares(&mut self, b: u8) {
        self.lugar_e = Lugar::de(b >> 4);
        self.lugar_d = Lugar::de(b & 0x0F);
    }

    fn estojo(&mut self, b: u8) {
        if self.lugar_e.no_estojo() || self.lugar_d.no_estojo() {
            self.bateria_estojo = carga(b).or(self.bateria_estojo);
        }
    }

    fn carregamento(&mut self, b: u8) {
        self.carregando_e = b & 0x10 != 0;
        self.carregando_d = b & 0x04 != 0;
        self.carregando_estojo = b & 0x01 != 0;
    }

    pub fn aplica(&mut self, q: &Quadro) -> Novidade {
        if q.fragmento {
            return Novidade::Nada;
        }
        let p = q.dados.as_slice();
        match q.id {
            0x60 if p.len() >= 7 => {
                self.bateria_e = carga(p[1]);
                self.bateria_d = carga(p[2]);
                self.lugares(p[5]);
                self.estojo(p[6]);
                if let Some(&c) = p.get(7) {
                    self.carregamento(c);
                }
                Novidade::Estado
            }
            0x61 if p.len() >= 54 => {
                self.status_completo(p);
                Novidade::StatusCompleto
            }
            0x42 if !p.is_empty() => {
                self.confirmado(p[0], &p[1..]);
                Novidade::Confirmado(p[0], p[1..].to_vec())
            }
            0x77 if !p.is_empty() && p[0] <= 3 => {
                self.ajustes.modo = p[0];
                Novidade::ModoMudou
            }
            0x69 => match bandas(p) {
                Some(b) => {
                    self.ajustes.eq_bandas = Some(b);
                    Novidade::BandasEq
                }
                None => Novidade::Nada,
            },
            0x76 if p.len() >= 5 => {
                let (dois, aqui) = (p[2] == 1, p[3] == 0);
                self.outro = Aparelho::do_som(p, aqui, dois).or(self.outro);
                self.multiponto = Some(Multiponto {
                    dois_aparelhos: dois,
                    aqui,
                    tocando: p[4] & 0b0101 != 0,
                    em_chamada: p[4] & 0b1_0010 != 0,
                });
                Novidade::Estado
            }
            0xA3 if p.len() >= 2 => {
                self.mudo_e = p[0] == 1;
                self.mudo_d = p[1] == 1;
                Novidade::Estado
            }
            0x96 if !p.is_empty() => {
                self.confirmado(0x96, p);
                Novidade::Confirmado(0x96, p.to_vec())
            }
            0x9C if !p.is_empty() => {
                self.confirmado(0x97, p);
                Novidade::Confirmado(0x97, p.to_vec())
            }
            0xA1 => Novidade::BuscaParou,
            0x9E if p.len() >= 2 => Novidade::Encaixe(p[0], p[1]),
            0xAB if p.len() >= 4 => Novidade::Autoteste(u32::from_le_bytes([p[0], p[1], p[2], p[3]]) & 0x1FF_FFFF),
            0x93 if !p.is_empty() => match p[0] {
                5 | 1 => Novidade::AcaoDoApp(true),
                6 | 0 => Novidade::AcaoDoApp(false),
                _ => Novidade::Nada,
            },
            0x9A if !p.is_empty() => Novidade::Bixby,
            0xCA => Novidade::Superaquecimento,
            0xC2 => cabeca(p).map_or(Novidade::Nada, Novidade::Cabeca),
            0x22 | 0x26 | 0x28 | 0x29 | 0x63 | 0x68 | 0x94 | 0xCD | 0xCE => {
                if self.informacao(q.id, p) {
                    Novidade::Estado
                } else {
                    Novidade::Nada
                }
            }
            _ => Novidade::Nada,
        }
    }
}
