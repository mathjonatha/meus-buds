use super::Cor;
use crate::largo;
use windows::core::{w, Result, PCWSTR};
use windows::Win32::Foundation::{ERROR_NOT_ENOUGH_MEMORY, RECT};
use windows::Win32::Graphics::Direct2D::Common::{D2D1_ALPHA_MODE_PREMULTIPLIED, D2D1_PIXEL_FORMAT, D2D_RECT_F};
use windows::Win32::Graphics::Direct2D::{
    D2D1CreateFactory, ID2D1DCRenderTarget, ID2D1Factory, ID2D1SolidColorBrush, D2D1_DRAW_TEXT_OPTIONS_NONE, D2D1_FACTORY_TYPE_SINGLE_THREADED,
    D2D1_FEATURE_LEVEL_DEFAULT, D2D1_RENDER_TARGET_PROPERTIES, D2D1_RENDER_TARGET_TYPE_SOFTWARE, D2D1_RENDER_TARGET_USAGE_NONE, D2D1_ROUNDED_RECT,
    D2D1_TEXT_ANTIALIAS_MODE_GRAYSCALE,
};
use windows::Win32::Graphics::DirectWrite::{
    DWriteCreateFactory, IDWriteFactory, IDWriteTextLayout, DWRITE_FACTORY_TYPE_SHARED, DWRITE_FONT_STRETCH_NORMAL, DWRITE_FONT_STYLE_NORMAL,
    DWRITE_FONT_WEIGHT, DWRITE_TEXT_METRICS,
};
use windows::Win32::Graphics::Dxgi::Common::DXGI_FORMAT_B8G8R8A8_UNORM;
use windows::Win32::Graphics::Gdi::{
    CreateCompatibleDC, CreateDIBSection, DeleteDC, DeleteObject, SelectObject, BITMAPINFO, BITMAPINFOHEADER, DIB_RGB_COLORS, HBITMAP, HDC, HGDIOBJ,
};

pub const LETRA: PCWSTR = w!("Segoe UI Variable Text");
pub const SIMBOLOS: PCWSTR = w!("Segoe Fluent Icons");

pub struct Folha {
    pub dc: HDC,
    pub largura: i32,
    pub altura: i32,
    mapa: HBITMAP,
    antigo: HGDIOBJ,
    bits: *mut u32,
    alvo: ID2D1DCRenderTarget,
    escrita: IDWriteFactory,
}

impl Folha {
    pub fn nova(largura: i32, altura: i32) -> Result<Self> {
        unsafe {
            let dc = CreateCompatibleDC(None);
            let info = BITMAPINFO {
                bmiHeader: BITMAPINFOHEADER {
                    biSize: size_of::<BITMAPINFOHEADER>() as u32,
                    biWidth: largura,
                    biHeight: -altura,
                    biPlanes: 1,
                    biBitCount: 32,
                    ..Default::default()
                },
                ..Default::default()
            };
            let mut bits = std::ptr::null_mut();
            let mapa = CreateDIBSection(Some(dc), &info, DIB_RGB_COLORS, &mut bits, None, 0)?;
            if bits.is_null() {
                return Err(ERROR_NOT_ENOUGH_MEMORY.into());
            }
            let antigo = SelectObject(dc, mapa.into());
            let fabrica: ID2D1Factory = D2D1CreateFactory(D2D1_FACTORY_TYPE_SINGLE_THREADED, None)?;
            let alvo = fabrica.CreateDCRenderTarget(&D2D1_RENDER_TARGET_PROPERTIES {
                r#type: D2D1_RENDER_TARGET_TYPE_SOFTWARE,
                pixelFormat: D2D1_PIXEL_FORMAT { format: DXGI_FORMAT_B8G8R8A8_UNORM, alphaMode: D2D1_ALPHA_MODE_PREMULTIPLIED },
                dpiX: 96.0,
                dpiY: 96.0,
                usage: D2D1_RENDER_TARGET_USAGE_NONE,
                minLevel: D2D1_FEATURE_LEVEL_DEFAULT,
            })?;
            alvo.SetTextAntialiasMode(D2D1_TEXT_ANTIALIAS_MODE_GRAYSCALE);
            let escrita = DWriteCreateFactory(DWRITE_FACTORY_TYPE_SHARED)?;
            Ok(Self { dc, largura, altura, mapa, antigo, bits: bits.cast(), alvo, escrita })
        }
    }

    pub fn pinta(&self, faz: impl FnOnce(&Self)) -> Result<()> {
        unsafe {
            self.alvo.BindDC(self.dc, &RECT { left: 0, top: 0, right: self.largura, bottom: self.altura })?;
            self.alvo.BeginDraw();
            self.alvo.Clear(None);
            faz(self);
            self.alvo.EndDraw(None, None)
        }
    }

    fn pincel(&self, c: Cor) -> Option<ID2D1SolidColorBrush> {
        unsafe { self.alvo.CreateSolidColorBrush(&c.d2d(), None).ok() }
    }

    pub fn cheia(&self, r: D2D_RECT_F, raio: f32, c: Cor) {
        if let Some(p) = self.pincel(c) {
            unsafe { self.alvo.FillRoundedRectangle(&D2D1_ROUNDED_RECT { rect: r, radiusX: raio, radiusY: raio }, &p) }
        }
    }

    pub fn borda(&self, r: D2D_RECT_F, raio: f32, traco: f32, c: Cor) {
        if let Some(p) = self.pincel(c) {
            unsafe { self.alvo.DrawRoundedRectangle(&D2D1_ROUNDED_RECT { rect: r, radiusX: raio, radiusY: raio }, &p, traco, None) }
        }
    }

    pub fn texto(&self, t: &str, fonte: PCWSTR, tamanho: f32, peso: i32) -> Result<IDWriteTextLayout> {
        unsafe {
            let f = self.escrita.CreateTextFormat(
                fonte, None, DWRITE_FONT_WEIGHT(peso), DWRITE_FONT_STYLE_NORMAL, DWRITE_FONT_STRETCH_NORMAL, tamanho, w!("pt-BR"),
            )?;
            let l = largo(t);
            self.escrita.CreateTextLayout(&l[..l.len() - 1], &f, 2000.0, 200.0)
        }
    }

    pub fn escreve(&self, t: &IDWriteTextLayout, x: f32, y: f32, c: Cor) {
        if let Some(p) = self.pincel(c) {
            unsafe { self.alvo.DrawTextLayout(windows_numerics::Vector2 { X: x, Y: y }, t, &p, D2D1_DRAW_TEXT_OPTIONS_NONE) }
        }
    }

    pub fn pixels(&self) -> &[u32] {
        unsafe { std::slice::from_raw_parts(self.bits, (self.largura * self.altura) as usize) }
    }
}

pub fn medida(t: &IDWriteTextLayout) -> (f32, f32) {
    let mut m = DWRITE_TEXT_METRICS::default();
    unsafe {
        let _ = t.GetMetrics(&mut m);
    }
    (m.widthIncludingTrailingWhitespace, m.height)
}

impl Drop for Folha {
    fn drop(&mut self) {
        unsafe {
            SelectObject(self.dc, self.antigo);
            let _ = DeleteObject(self.mapa.into());
            let _ = DeleteDC(self.dc);
        }
    }
}
