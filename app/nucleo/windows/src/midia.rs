use serde::Serialize;
use windows::core::Result;
use windows::Media::MediaPlaybackType as Tipo;
use windows::Media::Control::{
    GlobalSystemMediaTransportControlsSessionManager as Gerente,
    GlobalSystemMediaTransportControlsSessionPlaybackStatus as Situacao,
};

#[derive(Debug, Clone, PartialEq, Eq, Default, Serialize)]
pub struct Tocando {
    pub titulo: String,
    pub artista: String,
    pub tocando: bool,
    pub album: String,
    pub generos: Vec<String>,
    pub video: bool,
    pub programa: String,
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
                album: p.AlbumTitle().map(|t| t.to_string()).unwrap_or_default(),
                generos: p.Genres().map(|l| l.into_iter().map(|g| g.to_string()).collect()).unwrap_or_default(),
                video: p.PlaybackType().and_then(|t| t.Value()).is_ok_and(|t| t == Tipo::Video),
                programa: s.SourceAppUserModelId().map(|t| t.to_string()).unwrap_or_default(),
            })
        };
        f().ok().filter(|t| !t.titulo.is_empty())
    }

    pub fn toca(&self) -> bool {
        let f = || self.0.GetCurrentSession()?.GetPlaybackInfo()?.PlaybackStatus();
        f().is_ok_and(|s| s == Situacao::Playing)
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
