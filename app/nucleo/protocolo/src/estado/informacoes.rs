use super::{ajuda::texto, Estado};
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
pub struct Informacoes {
    pub firmware_e: Option<String>,
    pub firmware_d: Option<String>,
    pub hardware: Option<String>,
    pub serie_e: Option<String>,
    pub serie_d: Option<String>,
    pub estojo_versao: Option<String>,
    pub estojo_serie: Option<String>,
    pub sku_e: Option<String>,
    pub sku_d: Option<String>,
    pub bateria_tipo_e: Option<String>,
    pub bateria_tipo_d: Option<String>,
    pub temperatura_e: Option<f32>,
    pub temperatura_d: Option<f32>,
    pub tensao_e: Option<f32>,
    pub tensao_d: Option<f32>,
    pub ciclos_e: Option<u32>,
    pub ciclos_d: Option<u32>,
    pub idioma_voz: Option<u8>,
    pub versao_voz: Option<String>,
}

impl Estado {
    pub(super) fn informacao(&mut self, id: u8, p: &[u8]) -> bool {
        let i = &mut self.info;
        let i16le = |o: usize| p.get(o..o + 2).map(|b| i16::from_le_bytes([b[0], b[1]]));
        match id {
            0x22 if p.len() >= 28 => {
                i.sku_e = texto(&p[..14]);
                i.sku_d = texto(&p[14..28]);
            }
            0x29 if p.len() >= 22 => {
                i.serie_e = texto(&p[..11]);
                i.serie_d = texto(&p[11..22]);
            }
            0x68 if p.len() >= 40 => {
                i.firmware_e = texto(&p[..20]);
                i.firmware_d = texto(&p[20..40]);
            }
            0x94 if p.len() >= 4 => {
                i.bateria_tipo_e = texto(&p[..2]);
                i.bateria_tipo_d = texto(&p[2..4]);
            }
            0xCD if p.len() >= 27 => {
                i.estojo_versao = texto(&p[..13]);
                i.estojo_serie = texto(&p[13..27]);
            }
            0xCE if p.len() >= 16 => {
                let n = |b: &[u8]| (i64::from_be_bytes(b.try_into().unwrap()) / 10_000).try_into().ok();
                i.ciclos_e = n(&p[..8]);
                i.ciclos_d = n(&p[p.len() - 8..]);
            }
            0x26 if p.len() >= 22 + 49 => {
                i.hardware = Some(format!("rev{:X}.{:X}", p[1] >> 4, p[1] & 15));
                let t = |o: usize| i16le(20 + o).map(|v| f32::from(v) * 0.1).filter(|v| (-20.0..80.0).contains(v));
                let v = |o: usize| i16le(20 + o).map(|v| f32::from(v) * 0.01).filter(|v| (2.0..5.5).contains(v));
                i.temperatura_e = t(35);
                i.temperatura_d = t(37);
                i.tensao_e = v(41);
                i.tensao_d = v(47);
                if i.firmware_e.is_none() {
                    i.firmware_e = texto(&p[2..22]);
                }
            }
            _ => return false,
        }
        true
    }
}
