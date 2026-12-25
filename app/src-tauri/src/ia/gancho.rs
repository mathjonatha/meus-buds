use super::ligacao::{casa, grava_json, le_json};
use super::ponte::AVISAR;
use serde_json::{json, Value};
use std::path::PathBuf;

fn onde() -> PathBuf {
    std::env::var_os("CLAUDE_CONFIG_DIR").map_or_else(|| casa().join(".claude"), PathBuf::from).join("settings.json")
}

fn nosso(g: &Value) -> bool {
    g["hooks"].as_array().is_some_and(|l| l.iter().any(|h| h["command"].as_str().is_some_and(|c| c.contains("meus-buds.exe")) && h["args"] == json!([AVISAR])))
}

fn sem_o_nosso(mut v: Value) -> Value {
    let Some(ganchos) = v["hooks"].as_object_mut() else { return v };
    for l in ganchos.values_mut().filter_map(Value::as_array_mut) {
        l.retain(|g| !nosso(g));
    }
    ganchos.retain(|_, l| l.as_array().is_none_or(|l| !l.is_empty()));
    if ganchos.is_empty() {
        v.as_object_mut().map(|o| o.shift_remove("hooks"));
    }
    v
}

pub fn tira_o_antigo() {
    let p = onde();
    let Ok(v) = le_json(&p) else { return };
    let tem = v["hooks"].as_object().is_some_and(|o| o.values().filter_map(Value::as_array).flatten().any(nosso));
    if tem {
        grava_json(&p, &sem_o_nosso(v));
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn sai_sem_mexer_no_que_e_da_pessoa() {
        let nosso = json!({"hooks": [{"type": "command", "command": r"C:\Meus Buds\meus-buds.exe", "args": [AVISAR], "timeout": 5}]});
        let dela = json!({"hooks": [{"type": "command", "command": "som.sh"}]});
        let com = json!({"model": "x", "hooks": {"Stop": [dela, nosso], "Notification": [nosso]}, "z": 1});
        assert_eq!(sem_o_nosso(com).to_string(), json!({"model": "x", "hooks": {"Stop": [dela]}, "z": 1}).to_string());
        assert_eq!(sem_o_nosso(json!({"a": 1, "hooks": {"Stop": [nosso]}})), json!({"a": 1}));
        assert_eq!(sem_o_nosso(json!({"hooks": "estranho"})), json!({"hooks": "estranho"}));
    }
}
