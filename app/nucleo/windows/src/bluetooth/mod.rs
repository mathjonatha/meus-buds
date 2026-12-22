mod anuncio;
mod dispositivo;
mod porta;
mod radio;
mod rfcomm;

pub use anuncio::{Anuncio, Escuta};
pub use dispositivo::{conectado, procura_fone, Fone};
pub use radio::{bluetooth_ligado, liga_bluetooth};
pub use porta::porta;
pub use rfcomm::{Chegada, Ligacao, CANAL_OCUPADO};
