use super::ferramentas::{chama, FERRAMENTAS};
use super::{texto, Ordem};
use crate::motor::Visao;
use serde_json::{json, Value};

const VERSOES: [&str; 4] = ["2025-11-25", "2025-06-18", "2025-03-26", "2024-11-05"];

pub trait Acesso: Send + Sync {
    fn visao(&self) -> Option<Visao>;
    fn ordena(&self, o: Ordem) -> Result<Value, String>;
}

pub fn falha(id: &Value, codigo: i32, mensagem: &str) -> Value {
    json!({ "jsonrpc": "2.0", "id": id, "error": { "code": codigo, "message": mensagem } })
}

pub fn responde(linha: &str, a: &dyn Acesso) -> String {
    let r = match serde_json::from_str::<Value>(linha) {
        Err(_) => Some(falha(&Value::Null, -32700, "Parse error")),
        Ok(Value::Array(l)) => Some(l.iter().filter_map(|m| um(m, a)).collect::<Value>()).filter(|v| v.as_array().is_some_and(|l| !l.is_empty())),
        Ok(m) => um(&m, a),
    };
    r.map(|v| v.to_string()).unwrap_or_default()
}

fn um(m: &Value, a: &dyn Acesso) -> Option<Value> {
    let id = m.get("id")?;
    let Some(metodo) = m["method"].as_str() else {
        return (m.get("result").is_none() && m.get("error").is_none()).then(|| falha(id, -32600, "Invalid Request"));
    };
    let p = &m["params"];
    let r = match metodo {
        "initialize" => {
            let pedida = p["protocolVersion"].as_str().unwrap_or_default();
            json!({
                "protocolVersion": VERSOES.iter().find(|v| **v == pedida).unwrap_or(&VERSOES[0]),
                "capabilities": { "tools": {} },
                "serverInfo": { "name": "meus-buds", "title": crate::NOME, "version": crate::VERSAO },
                "instructions": texto("instrucoes"),
            })
        }
        "ping" => json!({}),
        "tools/list" => json!({ "tools": *FERRAMENTAS }),
        "tools/call" => {
            let nome = p["name"].as_str().unwrap_or_default();
            match chama(nome, &p["arguments"], a) {
                None => return Some(falha(id, -32602, &format!("Unknown tool: {nome}"))),
                Some(Ok(v)) => json!({ "content": [{ "type": "text", "text": v.to_string() }] }),
                Some(Err(e)) => json!({ "content": [{ "type": "text", "text": e }], "isError": true }),
            }
        }
        _ => return Some(falha(id, -32601, "Method not found")),
    };
    Some(json!({ "jsonrpc": "2.0", "id": id, "result": r }))
}
