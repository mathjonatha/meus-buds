use std::io::Write;
use std::path::PathBuf;
use std::sync::LazyLock;
use std::time::Instant;

static INICIO: LazyLock<Instant> = LazyLock::new(Instant::now);

fn arquivo() -> PathBuf {
    PathBuf::from(std::env::var_os("APPDATA").unwrap_or_default()).join("MeusBuds").join("instalador.log")
}

pub fn comeca(args: &[String]) {
    LazyLock::force(&INICIO);
    let agora = std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH).map_or(0, |d| d.as_secs());
    let _ = std::fs::write(arquivo(), format!("{agora} versão {} {}\n", env!("CARGO_PKG_VERSION"), args.join(" ")));
}

pub fn anota(texto: &str) {
    if let Ok(mut f) = std::fs::OpenOptions::new().append(true).open(arquivo()) {
        let _ = writeln!(f, "{:>6} ms {texto}", INICIO.elapsed().as_millis());
    }
}
