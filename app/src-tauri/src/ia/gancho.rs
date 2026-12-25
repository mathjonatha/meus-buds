use super::ligacao::{casa, grava_json, le_json};
use super::ponte::AVISAR;
use serde_json::{json, Value};
use std::path::PathBuf;

const EVENTOS: [&str; 3] = ["UserPromptSubmit", "Stop", "Notification"];

fn onde() -> PathBuf {
    std::env::var_os("CLAUDE_CONFIG_DIR").map_or_else(|| casa().join(".claude"), PathBuf::from).join("settings.json")
}

fn nosso(g: &Value) -> bool {
    g["hooks"].as_array().is_some_and(|l| l.iter().any(|h| h["command"].as_str().is_some_and(|c| c.contains("meus-buds.exe")) && h["args"] == json!([AVISAR])))
}

fn arruma(mut v: Value, comando: Option<&str>) -> Option<Value> {
    let raiz = v.as_object_mut()?;
    let tinha = raiz.contains_key("hooks");
    let ganchos = raiz.entry("hooks").or_insert_with(|| json!({})).as_object_mut()?;
    for e in EVENTOS {
        let mut l = match ganchos.get(e) {
            None => Vec::new(),
            Some(x) => x.as_array()?.clone(),
        };
        l.retain(|g| !nosso(g));
        if let Some(c) = comando {
            l.push(json!({ "hooks": [{ "type": "command", "command": c, "args": [AVISAR], "timeout": 5 }] }));
        }
        if l.is_empty() {
            ganchos.shift_remove(e);
        } else {
            ganchos.insert(e.into(), l.into());
        }
    }
    if ganchos.is_empty() && !tinha || ganchos.is_empty() && comando.is_none() {
        raiz.shift_remove("hooks");
    }
    Some(v)
}

pub fn liga(sim: bool) -> bool {
    let p = onde();
    if !p.parent().is_some_and(|d| d.is_dir()) {
        return !sim;
    }
    let exe = std::env::current_exe().map(|e| e.display().to_string()).unwrap_or_default();
    let Ok(v) = le_json(&p) else { return false };
    match arruma(v.clone(), sim.then_some(exe.as_str())) {
        Some(n) if n == v => true,
        Some(n) => grava_json(&p, &n),
        None => false,
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn soma_uma_vez_e_sai_sem_deixar_rastro() {
        let c = r"C:\Meus Buds\meus-buds.exe";
        let dela = json!({"model": "x", "hooks": {"Stop": [{"hooks": [{"type": "command", "command": "som.sh"}]}]}, "z": 1});
        for antes in [dela, json!({"b": 1, "a": 2}), json!({})] {
            let com = arruma(arruma(antes.clone(), Some(c)).unwrap(), Some(c)).unwrap();
            for e in EVENTOS {
                assert_eq!(com["hooks"][e].as_array().unwrap().iter().filter(|g| nosso(g)).count(), 1, "{e}");
            }
            assert_eq!(arruma(com, None).unwrap().to_string(), antes.to_string());
        }
        assert!(arruma(json!({"hooks": {"Stop": "estranho"}}), Some(c)).is_none());
    }
}
