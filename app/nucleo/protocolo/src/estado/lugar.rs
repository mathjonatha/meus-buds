use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Lugar {
    #[default]
    Desconhecido,
    NoOuvido,
    Fora,
    NoEstojo,
    EstojoFechado,
}

impl Lugar {
    pub(super) fn de(b: u8) -> Self {
        match b {
            1 => Self::NoOuvido,
            2 => Self::Fora,
            3 => Self::NoEstojo,
            4 => Self::EstojoFechado,
            _ => Self::Desconhecido,
        }
    }
    pub fn no_ouvido(self) -> bool {
        self == Self::NoOuvido
    }
    pub fn no_estojo(self) -> bool {
        matches!(self, Self::NoEstojo | Self::EstojoFechado)
    }
}
