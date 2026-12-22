use windows::Win32::UI::Input::KeyboardAndMouse::*;

fn codigo(t: &str) -> Option<VIRTUAL_KEY> {
    let m = t.trim().to_uppercase();
    Some(match m.as_str() {
        "CTRL" => VK_CONTROL,
        "ALT" => VK_MENU,
        "SHIFT" => VK_SHIFT,
        "WIN" | "SUPER" => VK_LWIN,
        "SPACE" | "ESPAÇO" => VK_SPACE,
        "ENTER" => VK_RETURN,
        "TAB" => VK_TAB,
        "ESC" | "ESCAPE" => VK_ESCAPE,
        "UP" => VK_UP,
        "DOWN" => VK_DOWN,
        "LEFT" => VK_LEFT,
        "RIGHT" => VK_RIGHT,
        _ => {
            if let Some(n) = m.strip_prefix('F').and_then(|n| n.parse::<u16>().ok()).filter(|n| (1..=24).contains(n)) {
                VIRTUAL_KEY(VK_F1.0 + n - 1)
            } else if m.len() == 1 && m.as_bytes()[0].is_ascii_alphanumeric() {
                VIRTUAL_KEY(u16::from(m.as_bytes()[0]))
            } else {
                return None;
            }
        }
    })
}

pub fn envia_combinacao(c: &str) -> bool {
    let Some(t) = c.split('+').map(codigo).collect::<Option<Vec<_>>>() else { return false };
    let e = |k: VIRTUAL_KEY, f| INPUT {
        r#type: INPUT_KEYBOARD,
        Anonymous: INPUT_0 { ki: KEYBDINPUT { wVk: k, dwFlags: f, ..Default::default() } },
    };
    let l: Vec<_> = t.iter().map(|&k| e(k, KEYBD_EVENT_FLAGS(0))).chain(t.iter().rev().map(|&k| e(k, KEYEVENTF_KEYUP))).collect();
    unsafe { SendInput(&l, size_of::<INPUT>() as i32) as usize == l.len() }
}

#[cfg(test)]
mod testes {
    use super::codigo;
    #[test]
    fn entende_teclas() {
        assert_eq!(codigo("ctrl").unwrap().0, 0x11);
        assert_eq!(codigo("m").unwrap().0, 0x4D);
        assert_eq!(codigo("F5").unwrap().0, 0x74);
        assert!(codigo("F99").is_none() && codigo("??").is_none());
    }
}
