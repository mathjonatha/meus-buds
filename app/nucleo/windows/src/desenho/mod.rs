mod barras;
mod folha;

pub use barras::{alturas, barras, mistura};
pub use folha::{medida, Folha, LETRA, SIMBOLOS};

use windows::Win32::Graphics::Direct2D::Common::{D2D1_COLOR_F, D2D_RECT_F};

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct Cor(pub f32, pub f32, pub f32, pub f32);

impl Cor {
    pub fn de(hex: &str) -> Self {
        let n = u32::from_str_radix(hex.trim_start_matches('#'), 16).unwrap_or(0x888888);
        let c = |d: u32| (n >> d & 0xFF) as f32 / 255.0;
        Self(c(16), c(8), c(0), 1.0)
    }
    pub(crate) fn d2d(self) -> D2D1_COLOR_F {
        D2D1_COLOR_F { r: self.0, g: self.1, b: self.2, a: self.3 }
    }
}

pub fn area(x: f32, y: f32, l: f32, a: f32) -> D2D_RECT_F {
    D2D_RECT_F { left: x, top: y, right: x + l, bottom: y + a }
}
