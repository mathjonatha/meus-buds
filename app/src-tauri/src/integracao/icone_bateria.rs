use tauri::image::Image;

const LADO: usize = 32;
const NUMEROS: [[u8; 7]; 10] = [
    [0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110],
    [0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110],
    [0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111],
    [0b11111, 0b00010, 0b00100, 0b00010, 0b00001, 0b10001, 0b01110],
    [0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010],
    [0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110],
    [0b00110, 0b01000, 0b10000, 0b11110, 0b10001, 0b10001, 0b01110],
    [0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000],
    [0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110],
    [0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00010, 0b01100],
];

pub fn desenha(nivel: u8) -> Image<'static> {
    let mut p = vec![0u8; LADO * LADO * 4];
    let cor = if nivel <= 15 { [0xFF, 0x7A, 0x5C, 255] } else { [0xF1, 0xF3, 0xF3, 255] };
    let n: Vec<usize> = nivel.min(99).to_string().bytes().map(|b| usize::from(b - b'0')).collect();
    let largura = n.len() * 15 + (n.len() - 1) * 2;
    for (i, &d) in n.iter().enumerate() {
        let x0 = (LADO - largura) / 2 + i * 17;
        for y in 0..21 {
            for x in 0..15 {
                if NUMEROS[d][y / 3] >> (4 - x / 3) & 1 == 1 {
                    let o = ((y + 2) * LADO + x0 + x) * 4;
                    p[o..o + 4].copy_from_slice(&cor);
                }
            }
        }
    }
    for y in 27..31 {
        for x in 0..LADO {
            let o = (y * LADO + x) * 4;
            let c = if x * 100 < usize::from(nivel) * LADO { cor } else { [0x80, 0x86, 0x88, 255] };
            p[o..o + 4].copy_from_slice(&c);
        }
    }
    Image::new_owned(p, LADO as u32, LADO as u32)
}

#[cfg(test)]
mod testes {
    #[test]
    fn todos_os_niveis_cabem() {
        for n in 0..=100 {
            assert_eq!(super::desenha(n).rgba().len(), 32 * 32 * 4);
        }
    }
}
