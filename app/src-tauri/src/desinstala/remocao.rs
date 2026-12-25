use crate::arquivos;
use crate::integracao::pacote::PACOTE;
use b4_windows::sistema::{pasta_do_app, remove_pacote, rascunho_do_instalador};
use std::io::{Error, Result};
use std::os::windows::process::CommandExt;
use std::path::{Path, PathBuf};
use std::process::Command;
use std::time::Duration;
use std::{fs, thread};

pub const COPIA: &str = "Meus Buds.exe";
const SEM_JANELA: u32 = 0x0800_0000;
const PASSO: Duration = Duration::from_millis(80);
const ARQUIVOS: [&str; 3] = ["meus-buds.exe", "integracao.msix", "uninstall.exe"];

fn programa() -> Result<PathBuf> {
    #[cfg(debug_assertions)]
    if let Some(p) = std::env::var_os("CARGA_DE_TESTE") {
        return Ok(p.into());
    }
    let pasta = rascunho_do_instalador();
    fs::create_dir_all(&pasta)?;
    let copia = pasta.join("remove.exe");
    fs::copy(pasta_do_app().join("uninstall.exe"), &copia)?;
    Ok(copia)
}

fn argumentos(preferencias: bool, pasta: &Path) -> String {
    format!("/S /SEMPACOTE {}_?={}", if preferencias { "/DELETEAPPDATA " } else { "" }, pasta.display())
}

fn tira_o_pacote() {
    #[cfg(debug_assertions)]
    if std::env::var_os("CARGA_DE_TESTE").is_some() {
        return;
    }
    if let Err(e) = remove_pacote(PACOTE) {
        crate::diario::escreve(&format!("o pacote de integração não saiu de primeira: {e}"));
        let ordem = format!("Get-AppxPackage {PACOTE} | Remove-AppxPackage");
        let _ = Command::new("powershell").args(["-NoProfile", "-Command", &ordem]).creation_flags(SEM_JANELA).status();
    }
}

pub fn remove(preferencias: bool, avisa: impl Fn(u8)) -> Result<()> {
    crate::ia::ligacao::desliga_todos();
    crate::ia::gancho::tira_o_antigo();
    let pasta = pasta_do_app();
    let pacote = thread::spawn(tira_o_pacote);
    let mut filho = Command::new(programa()?).raw_arg(argumentos(preferencias, &pasta)).current_dir(std::env::temp_dir()).spawn()?;
    let fim = loop {
        if let Some(s) = filho.try_wait()? {
            break s;
        }
        let foram = ARQUIVOS.iter().filter(|a| !pasta.join(a).exists()).count();
        avisa(10 + 25 * foram as u8);
        thread::sleep(PASSO);
    };
    if !fim.success() {
        return Err(Error::other(format!("terminou com {:?}", fim.code())));
    }
    let _ = pacote.join();
    if preferencias {
        let _ = fs::remove_dir_all(arquivos::pasta());
        let _ = fs::remove_dir_all(arquivos::pasta_local());
    }
    Ok(())
}

pub fn abre_o_antigo() {
    let _ = Command::new(pasta_do_app().join("uninstall.exe")).spawn();
}

pub fn apaga_a_copia(eu: &Path) {
    let Some(pasta) = eu.parent().filter(|p| eu.file_name().is_some_and(|n| n == COPIA) && p.join("tela").is_dir()) else { return };
    let ordem = format!("/D /C ping -n 4 127.0.0.1 >nul & rmdir /S /Q \"{}\" & rmdir /S /Q \"{}\"", pasta.display(), rascunho_do_instalador().display());
    let _ = Command::new("cmd").raw_arg(ordem).current_dir(std::env::temp_dir()).creation_flags(SEM_JANELA).spawn();
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn a_pasta_vai_por_ultimo_e_sem_aspas() {
        let p = Path::new(r"C:\Users\Ana Maria\AppData\Local\Meus Buds");
        assert_eq!(argumentos(false, p), r"/S /SEMPACOTE _?=C:\Users\Ana Maria\AppData\Local\Meus Buds");
        assert_eq!(argumentos(true, p), r"/S /SEMPACOTE /DELETEAPPDATA _?=C:\Users\Ana Maria\AppData\Local\Meus Buds");
    }
}
