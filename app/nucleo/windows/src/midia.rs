use serde::Serialize;
use windows::core::Result;
use windows::Media::Control::{
    GlobalSystemMediaTransportControlsSessionManager as Gerente,
    GlobalSystemMediaTransportControlsSessionPlaybackStatus as Situacao,
};

#[derive(Debug, Clone, PartialEq, Eq, Default, Serialize)]
pub struct Tocando {
    pub titulo: String,
    pub artista: String,
    pub tocando: bool,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Tecla {
    TocarPausar,
    Tocar,
    Proxima,
    Anterior,
}

pub struct Midia(Gerente);

impl Midia {
    pub fn abre() -> Option<Self> {
        Gerente::RequestAsync().ok()?.get().ok().map(Self)
    }

    pub fn atual(&self) -> Option<Tocando> {
        let f = || -> Result<Tocando> {
            let s = self.0.GetCurrentSession()?;
            let p = s.TryGetMediaPropertiesAsync()?.get()?;
            Ok(Tocando {
                titulo: p.Title()?.to_string(),
                artista: p.Artist()?.to_string(),
                tocando: s.GetPlaybackInfo()?.PlaybackStatus()? == Situacao::Playing,
            })
        };
        f().ok().filter(|t| !t.titulo.is_empty())
    }

    pub fn tecla(&self, t: Tecla) -> bool {
        let f = || -> Result<bool> {
            let s = self.0.GetCurrentSession()?;
            match t {
                Tecla::TocarPausar => s.TryTogglePlayPauseAsync(),
                Tecla::Tocar => s.TryPlayAsync(),
                Tecla::Proxima => s.TrySkipNextAsync(),
                Tecla::Anterior => s.TrySkipPreviousAsync(),
            }?
            .get()
        };
        f().unwrap_or(false)
    }

    pub fn pausa_tudo(&self) -> usize {
        let Ok(l) = self.0.GetSessions() else { return 0 };
        l.into_iter()
            .filter(|s| s.GetPlaybackInfo().and_then(|i| i.PlaybackStatus()).is_ok_and(|e| e == Situacao::Playing))
            .filter(|s| s.TryPauseAsync().and_then(|a| a.get()).unwrap_or(false))
            .count()
    }
}
