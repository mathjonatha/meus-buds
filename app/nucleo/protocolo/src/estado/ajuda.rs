pub(super) fn texto(b: &[u8]) -> Option<String> {
    let s: String = b.iter().filter(|c| (0x20..0x7F).contains(*c)).map(|&c| c as char).collect();
    let s = s.trim().to_string();
    (!s.is_empty()).then_some(s)
}

pub(super) fn carga(b: u8) -> Option<u8> {
    (1..=100).contains(&b).then_some(b)
}
