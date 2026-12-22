use b4_protocolo::{Estado, Novidade, Quadro};
use serde_json::{json, Value};

pub fn conta(estado: &mut Estado, q: &Quadro) -> Option<Value> {
    let mut v = match estado.aplica(q) {
        Novidade::Nada => return None,
        Novidade::Cabeca(q) => return Some(json!({ "tipo": "cabeca", "q": q })),
        Novidade::Estado => json!({ "tipo": "estado" }),
        Novidade::StatusCompleto => json!({ "tipo": "completo" }),
        Novidade::BandasEq => json!({ "tipo": "bandas" }),
        Novidade::Confirmado(id, _) => json!({ "tipo": "confirmado", "id": id }),
        Novidade::ModoMudou => json!({ "tipo": "modo" }),
        Novidade::BuscaParou => json!({ "tipo": "busca_parou" }),
        Novidade::Encaixe(e, d) => json!({ "tipo": "encaixe", "e": e, "d": d }),
        Novidade::Autoteste(erros) => json!({ "tipo": "autoteste", "erros": erros }),
        Novidade::AcaoDoApp(esquerdo) => json!({ "tipo": "acao", "lado": if esquerdo { "e" } else { "d" } }),
        Novidade::Bixby => json!({ "tipo": "bixby" }),
        Novidade::Superaquecimento => json!({ "tipo": "quente" }),
    };
    v["estado"] = json!(estado);
    Some(v)
}
