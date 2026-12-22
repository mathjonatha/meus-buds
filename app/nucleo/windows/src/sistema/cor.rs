use windows::UI::ViewManagement::{UIColorType, UISettings};

pub fn cor_do_windows(tema_escuro: bool) -> Option<String> {
    let t = if tema_escuro { UIColorType::AccentLight2 } else { UIColorType::AccentDark1 };
    let c = UISettings::new().ok()?.GetColorValue(t).ok()?;
    Some(format!("#{:02x}{:02x}{:02x}", c.R, c.G, c.B))
}

pub fn windows_claro() -> bool {
    UISettings::new()
        .and_then(|u| u.GetColorValue(UIColorType::Background))
        .is_ok_and(|c| u32::from(c.R) + u32::from(c.G) + u32::from(c.B) > 384)
}
