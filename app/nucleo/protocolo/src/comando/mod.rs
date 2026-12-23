mod diferenca;
mod por_nome;

pub use por_nome::comando_de;

use crate::estado::Ajustes;
use crate::quadro::{monta, Canal};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Confirmacao(());

impl Confirmacao {
    pub fn digitada(texto: &str) -> Option<Self> {
        ["RESTAURAR", "RESET"].contains(&texto.trim().to_uppercase().as_str()).then_some(Self(()))
    }
}

#[derive(Debug, Clone, PartialEq)]
pub enum Comando {
    Modo(u8),
    NivelAnc(u8),
    VolumeAmbiente(u8),
    Adaptativo { nivel: u8, sons_altos: bool },
    Conversa(bool),
    ConversaTempo(u8),
    Sirene(bool),
    UmFone(bool),
    VolumeAdaptativo(bool),
    PausaAuto(bool),
    Ambiente { ligado: bool, e: u8, d: u8, feixe: u8, voz: bool, reducao: u8 },
    AmbienteExtra(bool),
    Eq(u8),
    EqBandas([i8; 9]),
    LerEq,
    EqAdaptativo(bool),
    Balanco(u8),
    Toques([bool; 7]),
    AcaoSegurar(u8, u8),
    Ciclo(u8, u8),
    ConexaoContinua(bool),
    PropriaVoz(bool),
    CaminhoChamada(bool),
    ChamadaNitida(bool),
    BaixaLatencia(bool),
    FalarSemParar(bool),
    ComandosVoz(bool),
    Bixby(bool),
    BixbyIdioma(u8),
    Espacial { audio: bool, rastreio: bool },
    SensorLiga,
    SensorMantem,
    SensorDesliga,
    BuscaInicia,
    BuscaPara,
    Mudo(bool, bool),
    Encaixe(bool),
    Autoteste,
    Identifica,
    Consulta(Consulta),
    Pareamento,
    RestauraFabrica(Confirmacao),
    TrocaAutomatica,
    TrazAudio,
    TrazAudioPelosAjustes,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Consulta {
    Sku,
    Diagnostico,
    Serie,
    Estojo,
    Ciclos,
    TipoBateria,
    Multiponto,
}

impl Comando {
    pub fn canal(&self) -> Canal {
        match self {
            Self::TrocaAutomatica | Self::TrazAudio => Canal::Troca,
            _ => Canal::Ajustes,
        }
    }

    pub fn id(&self) -> u8 {
        self.corpo()[0]
    }

    pub fn confirma(&self) -> bool {
        !matches!(
            self,
            Self::LerEq | Self::Consulta(_) | Self::Identifica | Self::SensorLiga | Self::SensorMantem
                | Self::SensorDesliga | Self::Autoteste | Self::TrocaAutomatica | Self::TrazAudio | Self::TrazAudioPelosAjustes
                | Self::BuscaInicia | Self::BuscaPara | Self::Encaixe(_) | Self::Pareamento | Self::RestauraFabrica(_)
        )
    }

    pub fn silencioso(&self) -> bool {
        matches!(self, Self::AcaoSegurar(..) | Self::EqAdaptativo(_) | Self::BixbyIdioma(_))
    }

    pub fn quadro(&self) -> Vec<u8> {
        let sinais = if matches!(self, Self::TrazAudio) { 0x1000 } else { 0 };
        monta(self.canal(), sinais, &self.corpo())
    }

    fn corpo(&self) -> Vec<u8> {
        let b = u8::from;
        match *self {
            Self::Modo(v) => vec![0x78, v.min(3)],
            Self::NivelAnc(v) => vec![0x83, v.min(4)],
            Self::VolumeAmbiente(v) => vec![0x84, v.min(4)],
            Self::Adaptativo { nivel, sons_altos } => vec![0x49, nivel, b(sons_altos), 0],
            Self::Conversa(v) => vec![0x7A, b(v)],
            Self::ConversaTempo(v) => vec![0x7B, v.min(2)],
            Self::Sirene(v) => vec![0xDE, b(v)],
            Self::UmFone(v) => vec![0x6F, b(v)],
            Self::VolumeAdaptativo(v) => vec![0xD9, b(v)],
            Self::PausaAuto(v) => vec![0x6C, b(v)],
            Self::Ambiente { ligado, e, d, feixe, voz, reducao } => {
                vec![0x82, b(ligado), e.min(4), d.min(4), feixe, b(voz), reducao.min(14)]
            }
            Self::AmbienteExtra(v) => vec![0x96, b(v)],
            Self::Eq(v) => vec![0x86, if v == 7 { 7 } else { v.min(5) }],
            Self::EqBandas(g) => {
                let mut c = vec![0x89, 9];
                c.extend(g.iter().map(|v| v.clamp(&-10, &10).to_le_bytes()[0]));
                c
            }
            Self::LerEq => vec![0x69],
            Self::EqAdaptativo(v) => vec![0xDA, b(v)],
            Self::Balanco(v) => vec![0x8F, v.min(32)],
            Self::Toques([um, dois, tres, segurar, dois_ch, seg_ch, desliza]) => {
                vec![0x90, 1, b(um), b(dois), b(tres), b(segurar), b(dois_ch), b(seg_ch), b(desliza), 1, 1]
            }
            Self::AcaoSegurar(e, d) => vec![0x92, e.clamp(1, 6), d.clamp(1, 6)],
            Self::Ciclo(e, d) => vec![0x79, e & 0x0F, d & 0x0F],
            Self::ConexaoContinua(v) => vec![0xAF, b(!v)],
            Self::PropriaVoz(v) => vec![0x8B, b(v)],
            Self::CaminhoChamada(v) => vec![0x6E, b(!v)],
            Self::ChamadaNitida(v) => vec![0x48, b(v)],
            Self::BaixaLatencia(v) => vec![0x85, b(v)],
            Self::FalarSemParar(v) => vec![0x7D, b(v)],
            Self::ComandosVoz(v) => vec![0x64, 1, b(v)],
            Self::Bixby(v) => vec![0x97, b(v)],
            Self::BixbyIdioma(v) => vec![0x99, v.min(9)],
            Self::Espacial { audio, rastreio } => vec![0x7C, b(audio), b(rastreio)],
            Self::SensorLiga => vec![0xC3, 0],
            Self::SensorMantem => vec![0xC3, 4],
            Self::SensorDesliga => vec![0xC3, 1],
            Self::BuscaInicia => vec![0xA0],
            Self::BuscaPara => vec![0xA1],
            Self::Mudo(e, d) => vec![0xA2, b(e), b(d)],
            Self::Encaixe(v) => vec![0x9D, b(v)],
            Self::Autoteste => vec![0xAB],
            Self::Identifica => vec![0x88, 1, 1, 34],
            Self::Consulta(c) => vec![match c {
                Consulta::Sku => 0x22,
                Consulta::Diagnostico => 0x26,
                Consulta::Serie => 0x29,
                Consulta::Estojo => 0xCD,
                Consulta::Ciclos => 0xCE,
                Consulta::TipoBateria => 0x94,
                Consulta::Multiponto => 0x76,
            }],
            Self::Pareamento => vec![0x72],
            Self::RestauraFabrica(_) => vec![0x50],
            Self::TrocaAutomatica => vec![0x01, 0x43, 0x04, 0x03, 0x04, 0x00, 0x00, 0x0B, 0x02],
            Self::TrazAudio => vec![0x01, 0x71, 0x01],
            Self::TrazAudioPelosAjustes => vec![0x71, 0x01],
        }
    }
}

fn ambiente(a: &Ajustes) -> Comando {
    Comando::Ambiente { ligado: a.amb_ligado, e: a.amb_e, d: a.amb_d, feixe: a.amb_feixe, voz: a.amb_voz, reducao: a.amb_reducao }
}
fn toques(a: &Ajustes) -> Comando {
    Comando::Toques([a.toque_um, a.toque_dois, a.toque_tres, a.toque_segurar, a.toque_dois_chamada, a.toque_segurar_chamada, a.toque_deslizar])
}
