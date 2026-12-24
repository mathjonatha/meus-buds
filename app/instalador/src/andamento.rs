use std::path::{Path, PathBuf};
use std::time::SystemTime;

const ARQUIVOS: [&str; 3] = ["meus-buds.exe", "integracao.msix", "uninstall.exe"];
type Ficha = Option<(u64, Option<SystemTime>)>;

pub struct Andamento {
    antes: Vec<(PathBuf, Ficha)>,
    total: u64,
    maior: u8,
}

fn ficha(p: &Path) -> Ficha {
    let m = p.metadata().ok()?;
    Some((m.len(), m.modified().ok()))
}

impl Andamento {
    pub fn novo(pasta: &Path, total: u64) -> Self {
        Self { antes: ARQUIVOS.iter().map(|a| pasta.join(a)).map(|p| (p.clone(), ficha(&p))).collect(), total: total.max(1), maior: 0 }
    }

    pub fn porcento(&mut self) -> u8 {
        let escrito: u64 = self.antes.iter().filter_map(|(p, antes)| ficha(p).filter(|f| Some(*f) != *antes)).map(|(n, _)| n).sum();
        self.maior = self.maior.max((escrito * 100 / self.total).min(99) as u8);
        self.maior
    }
}

#[cfg(test)]
mod testes {
    use super::*;
    use std::fs;

    #[test]
    fn conta_so_o_que_foi_escrito_agora_e_nunca_volta() {
        let pasta = std::env::temp_dir().join(format!("meus-buds-andamento-{}", std::process::id()));
        fs::create_dir_all(&pasta).unwrap();
        fs::write(pasta.join("meus-buds.exe"), [0; 80]).unwrap();
        let mut a = Andamento::novo(&pasta, 100);
        assert_eq!(a.porcento(), 0);
        fs::write(pasta.join("meus-buds.exe"), [0; 50]).unwrap();
        assert_eq!(a.porcento(), 50);
        fs::write(pasta.join("integracao.msix"), [0; 300]).unwrap();
        assert_eq!(a.porcento(), 99);
        fs::remove_file(pasta.join("integracao.msix")).unwrap();
        assert_eq!(a.porcento(), 99);
        fs::remove_dir_all(pasta).unwrap();
    }
}
