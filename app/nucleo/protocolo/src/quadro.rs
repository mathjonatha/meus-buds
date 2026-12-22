#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub enum Canal {
    Ajustes,
    Troca,
}

impl Canal {
    pub const fn uuid(self) -> u128 {
        match self {
            Canal::Ajustes => 0x2e73a4ad_332d_41fc_90e2_16bef06523f2,
            Canal::Troca => 0xf8620674_a1ed_41ab_a8b9_de9ad655729d,
        }
    }
    const fn marcas(self) -> (u8, u8) {
        match self {
            Canal::Ajustes => (0xFD, 0xDD),
            Canal::Troca => (0xFC, 0xCC),
        }
    }
}

const TAMANHO: usize = 0x3FF;
const FRAGMENTO: u16 = 0x2000;

pub fn crc16(dados: &[u8]) -> u16 {
    dados.iter().fold(0, |crc, &b| {
        (0..8).fold(crc ^ (u16::from(b) << 8), |c, _| if c & 0x8000 != 0 { (c << 1) ^ 0x1021 } else { c << 1 })
    })
}

pub fn monta(canal: Canal, sinais: u16, corpo: &[u8]) -> Vec<u8> {
    let (ini, fim) = canal.marcas();
    let tam = corpo.len() + 2;
    assert!(tam <= TAMANHO, "corpo grande demais");
    let mut q = Vec::with_capacity(tam + 4);
    q.push(ini);
    q.extend_from_slice(&(tam as u16 | sinais).to_le_bytes());
    q.extend_from_slice(corpo);
    q.extend_from_slice(&crc16(corpo).to_le_bytes());
    q.push(fim);
    q
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Quadro {
    pub id: u8,
    pub dados: Vec<u8>,
    pub fragmento: bool,
}

#[derive(Debug)]
pub struct Leitor {
    canal: Canal,
    buf: Vec<u8>,
}

impl Leitor {
    pub fn novo(canal: Canal) -> Self {
        Self { canal, buf: Vec::with_capacity(1024) }
    }

    pub fn alimenta(&mut self, bytes: &[u8]) -> Vec<Quadro> {
        self.buf.extend_from_slice(bytes);
        let mut saida = Vec::new();
        loop {
            match self.no_inicio(0) {
                Tentativa::Inteiro(q, total) => {
                    saida.push(q);
                    self.buf.drain(..total);
                }
                Tentativa::Invalido => match self.proximo_inicio(1) {
                    Some(n) => drop(self.buf.drain(..n)),
                    None => {
                        self.buf.clear();
                        break;
                    }
                },
                Tentativa::Incompleto => match self.inteiro_adiante() {
                    Some(n) => drop(self.buf.drain(..n)),
                    None => break,
                },
            }
        }
        saida
    }

    fn proximo_inicio(&self, de: usize) -> Option<usize> {
        let ini = self.canal.marcas().0;
        self.buf.iter().skip(de).position(|&b| b == ini).map(|p| p + de)
    }

    fn inteiro_adiante(&self) -> Option<usize> {
        let mut de = 1;
        while let Some(p) = self.proximo_inicio(de) {
            if matches!(self.no_inicio(p), Tentativa::Inteiro(..)) {
                return Some(p);
            }
            de = p + 1;
        }
        None
    }

    fn no_inicio(&self, pos: usize) -> Tentativa {
        let (ini, fim) = self.canal.marcas();
        let b = &self.buf[pos.min(self.buf.len())..];
        match b {
            [] => return Tentativa::Incompleto,
            [i, ..] if *i != ini => return Tentativa::Invalido,
            [_] | [_, _] => return Tentativa::Incompleto,
            _ => {}
        }
        let cab = u16::from_le_bytes([b[1], b[2]]);
        let tam = usize::from(cab) & TAMANHO;
        if tam < 3 {
            return Tentativa::Invalido;
        }
        let total = tam + 4;
        if b.len() < total {
            return Tentativa::Incompleto;
        }
        let corpo = &b[3..tam + 1];
        let crc = u16::from_le_bytes([b[tam + 1], b[tam + 2]]);
        if b[total - 1] != fim || crc16(corpo) != crc {
            return Tentativa::Invalido;
        }
        let q = Quadro { id: corpo[0], dados: corpo[1..].to_vec(), fragmento: cab & FRAGMENTO != 0 };
        Tentativa::Inteiro(q, total)
    }
}

enum Tentativa {
    Inteiro(Quadro, usize),
    Incompleto,
    Invalido,
}
