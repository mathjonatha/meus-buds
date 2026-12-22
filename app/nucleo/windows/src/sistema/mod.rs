mod administrador;
mod atalhos_barra;
mod aviso;
mod codec;
mod cor;
mod pacote;
mod programas;
mod sessao;
mod teclado;

pub use atalhos_barra::{define_lista_de_atalhos, ItemDeAtalho};
pub use aviso::{mostra_aviso, registra_app, Aviso};
pub use codec::{define_sbc, sbc_forcado};
pub use cor::{cor_do_windows, windows_claro};
pub use pacote::{instala_pacote, modo_de_desenvolvedor, pacote_instalado};
pub use programas::{abre, em_primeiro_plano, programas_abertos, Programa};
pub use sessao::{bloqueia_tela, nao_incomodar};
pub use teclado::envia_combinacao;
