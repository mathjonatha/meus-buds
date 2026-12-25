use crate::motor::{Achado, Evento};
use crate::{diario, Central};
use std::fs;
use std::path::PathBuf;
use std::time::Duration;
use tauri::{AppHandle, Manager};
use tauri_plugin_updater::{Error, Update, UpdaterExt};

const ESPERA: Duration = Duration::from_secs(20);
const DOWNLOAD: Duration = Duration::from_secs(40 * 60);
const BANDEJA: &str = "--bandeja";

fn pasta(app: &AppHandle) -> Option<PathBuf> {
    Some(app.path().app_local_data_dir().ok()?.join("atualizacao"))
}

fn conta(app: &AppHandle, a: Achado) {
    app.state::<Central>().evento(Evento::Atualizacao(a));
}

fn instalado() -> bool {
    !cfg!(debug_assertions) && std::env::current_exe().is_ok_and(|e| e.with_file_name("uninstall.exe").is_file())
}

fn tem_chave(app: &AppHandle) -> bool {
    let u = app.config().plugins.0.get("updater");
    u.and_then(|u| u.get("pubkey")).and_then(|c| c.as_str()).is_some_and(|c| !c.is_empty())
}

fn atualizador(app: &AppHandle, volta: &str) -> Result<tauri_plugin_updater::Updater, Error> {
    app.updater_builder().timeout(ESPERA).restart_after_install(false).installer_args(["/R", "/ARGS", volta]).build()
}

fn guardada(app: &AppHandle, volta: &str) -> Option<(Update, Vec<u8>)> {
    let p = pasta(app)?;
    let ficha = serde_json::from_slice(&fs::read(p.join("versao.json")).ok()?).ok()?;
    let u = atualizador(app, volta).ok()?.restore_update(ficha).ok()??;
    let bytes = fs::read(p.join("instalador.exe")).ok()?;
    u.verify(&bytes).ok()?;
    Some((u, bytes))
}

fn guarda(app: &AppHandle, u: &Update, bytes: &[u8]) -> std::io::Result<()> {
    let p = pasta(app).ok_or(std::io::ErrorKind::NotFound)?;
    fs::create_dir_all(&p)?;
    fs::write(p.join("instalador.exe"), bytes)?;
    fs::write(p.join("versao.json"), serde_json::to_vec(&u.raw_json)?)
}

fn limpa(app: &AppHandle) {
    if let Some(p) = pasta(app) {
        for f in ["instalador.exe", "versao.json"] {
            let _ = fs::remove_file(p.join(f));
        }
    }
}

pub fn restaura(app: &AppHandle) {
    let app = app.clone();
    std::thread::spawn(move || match guardada(&app, BANDEJA).filter(|_| instalado()) {
        Some((u, _)) => conta(&app, Achado::Pronta { versao: u.version }),
        None => limpa(&app),
    });
}

pub fn procura(app: &AppHandle) {
    let app = app.clone();
    tauri::async_runtime::spawn(async move {
        let a = match busca(&app).await {
            Ok(a) => a,
            Err(e @ (Error::Network(_) | Error::Reqwest(_) | Error::Io(_) | Error::ReleaseNotFound)) => Achado::SemInternet(e.to_string()),
            Err(e) => Achado::Recusada(e.to_string()),
        };
        conta(&app, a);
    });
}

async fn busca(app: &AppHandle) -> Result<Achado, Error> {
    let Some(mut u) = atualizador(app, BANDEJA)?.check().await? else {
        limpa(app);
        return Ok(Achado::EmDia);
    };
    let versao = u.version.clone();
    if !tem_chave(app) || !instalado() {
        return Ok(Achado::SemChave { versao });
    }
    if guardada(app, BANDEJA).is_some_and(|(g, _)| g.version == versao && g.signature == u.signature) {
        return Ok(Achado::Pronta { versao });
    }
    conta(app, Achado::Baixando { versao: versao.clone(), porcento: 0 });
    u.timeout = Some(DOWNLOAD);
    let (mut baixado, mut antes) = (0u64, 0);
    let bytes = u
        .download(
            |parte, total| {
                baixado += parte as u64;
                let porcento = total.filter(|t| *t > 0).map_or(0, |t| (baixado * 100 / t).min(100)) as u8;
                if porcento != antes {
                    antes = porcento;
                    conta(app, Achado::Baixando { versao: versao.clone(), porcento });
                }
            },
            || {},
        )
        .await?;
    guarda(app, &u, &bytes)?;
    diario::escreve(&format!("versão {versao} baixada e conferida"));
    Ok(Achado::Pronta { versao })
}

pub fn instala(app: &AppHandle) {
    let volta = if crate::janelas::principal::aberta(app) { "--janela" } else { BANDEJA };
    let app = app.clone();
    std::thread::spawn(move || {
        let Some((u, bytes)) = guardada(&app, volta) else {
            limpa(&app);
            return conta(&app, Achado::NaoInstalou("o arquivo guardado não confere".into()));
        };
        diario::escreve(&format!("instalando a versão {}", u.version));
        if let Err(e) = u.install(bytes) {
            conta(&app, Achado::NaoInstalou(e.to_string()));
        }
    });
}
