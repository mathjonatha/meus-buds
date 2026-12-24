mod janela;
mod remocao;

use crate::config::Config;
use b4_windows::sistema::{limpa_rascunhos, pasta_do_app, rascunho_do_instalador};
use std::path::Path;
use std::process::Command;

pub const PEDIDO: &str = "--desinstalar";

pub fn roda(config: &Config) {
    let Ok(eu) = std::env::current_exe() else { return };
    if eu.parent().is_some_and(|p| mesma_pasta(p, &pasta_do_app())) {
        if sai_da_pasta(&eu).is_err() {
            remocao::abre_o_antigo();
        }
        return;
    }
    if janela::roda(config).is_err() {
        remocao::abre_o_antigo();
    }
    remocao::apaga_a_copia(&eu);
}

fn mesma_pasta(a: &Path, b: &Path) -> bool {
    a.as_os_str().eq_ignore_ascii_case(b.as_os_str())
}

fn sai_da_pasta(eu: &Path) -> std::io::Result<()> {
    limpa_rascunhos();
    let pasta = rascunho_do_instalador();
    std::fs::create_dir_all(pasta.join("tela"))?;
    let copia = pasta.join(remocao::COPIA);
    std::fs::copy(eu, &copia)?;
    Command::new(copia).arg(PEDIDO).current_dir(std::env::temp_dir()).spawn().map(drop)
}
