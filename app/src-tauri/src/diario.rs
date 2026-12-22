use std::fs::{self, OpenOptions};
use std::io::Write;
use std::sync::Mutex;
use std::time::{SystemTime, UNIX_EPOCH};

const LIMITE: u64 = 512 * 1024;
static TRAVA: Mutex<()> = Mutex::new(());

pub fn escreve(linha: &str) {
    let _g = TRAVA.lock();
    let pasta = crate::arquivos::pasta();
    let arq = pasta.join("diario.log");
    let _ = fs::create_dir_all(&pasta);
    if fs::metadata(&arq).is_ok_and(|m| m.len() > LIMITE) {
        let _ = fs::rename(&arq, pasta.join("diario.antigo.log"));
    }
    let t = SystemTime::now().duration_since(UNIX_EPOCH).map_or(0, |d| d.as_secs());
    if let Ok(mut f) = OpenOptions::new().create(true).append(true).open(arq) {
        let _ = writeln!(f, "{t} {linha}");
    }
    #[cfg(debug_assertions)]
    eprintln!("{linha}");
}
