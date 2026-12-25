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

pub fn ultimas(n: usize) -> Vec<String> {
    let texto = fs::read(crate::arquivos::pasta().join("diario.log")).unwrap_or_default();
    let texto = String::from_utf8_lossy(&texto);
    let l: Vec<_> = texto.lines().map(sem_endereco).collect();
    l[l.len().saturating_sub(n)..].to_vec()
}

fn sem_endereco(linha: &str) -> String {
    let parte = |p: &str| if p.len() >= 12 && p.chars().all(|c| c.is_ascii_hexdigit() || c == ':') { "(oculto)".into() } else { p.to_string() };
    linha.split(' ').map(parte).collect::<Vec<_>>().join(" ")
}

#[cfg(test)]
mod testes {
    #[test]
    fn o_diario_sai_sem_o_endereco_do_fone() {
        assert_eq!(super::sem_endereco("1766600000 conectou AA:BB:CC:DD:EE:FF 001122AABBCC ok"), "1766600000 conectou (oculto) (oculto) ok");
    }
}
