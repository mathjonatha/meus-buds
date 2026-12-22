pub(super) fn bandas(p: &[u8]) -> Option<[i8; 9]> {
    let (&n, &b) = (p.first()?, p.get(1)?);
    if n < 1 || b != 9 {
        return None;
    }
    let ini = 2 + (usize::from(n) - 1) * 9;
    let f = p.get(ini..ini + 9)?;
    let mut r = [0i8; 9];
    for (d, s) in r.iter_mut().zip(f) {
        *d = *s as i8;
        if !(-10..=10).contains(d) {
            return None;
        }
    }
    Some(r)
}

pub(super) fn cabeca(p: &[u8]) -> Option<[f32; 4]> {
    if p.first() != Some(&32) || p.len() < 9 {
        return None;
    }
    let mut q = [0f32; 4];
    for (i, v) in q.iter_mut().enumerate() {
        *v = f32::from(i16::from_le_bytes([p[1 + i * 2], p[2 + i * 2]])) / 10_000.0;
    }
    let n = q.iter().map(|v| v * v).sum::<f32>().sqrt();
    (0.8..1.2).contains(&n).then(|| q.map(|v| v / n))
}
