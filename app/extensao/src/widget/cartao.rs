use b4_idioma::{marca, tr};
use crate::estado::Estado;
use serde_json::{json, Value};

const MODOS: [(u8, &str); 4] = [(0, marca("Desligado")), (1, "ANC"), (2, marca("Ambiente")), (3, marca("Adaptativo"))];
const NAO_PEQUENO: &str = "${$host.widgetSize != \"small\"}";
const GRANDE: &str = "${$host.widgetSize == \"large\"}";

fn texto(t: &str, tamanho: &str, sutil: bool) -> Value {
    json!({ "type": "TextBlock", "text": t, "size": tamanho, "isSubtle": sutil, "horizontalAlignment": "Center", "spacing": "None", "wrap": false })
}

fn bateria(nome: &str, b: Option<u8>) -> Value {
    let numero = b.map_or("–".into(), |b| format!("{b}%"));
    let mut n = texto(&numero, "ExtraLarge", false);
    n["weight"] = json!("Lighter");
    n["color"] = json!(if b.is_some_and(|b| b <= 15) { "Attention" } else { "Default" });
    json!({ "type": "Column", "width": "stretch", "items": [n, texto(nome, "Small", true)] })
}

fn botao(nome: &str, acao: &str, ativo: bool) -> Value {
    let mut t = texto(nome, "Small", false);
    t["weight"] = json!(if ativo { "Bolder" } else { "Default" });
    json!({
        "type": "Column", "width": "stretch", "verticalContentAlignment": "Center", "minHeight": "36px",
        "style": if ativo { "accent" } else { "emphasis" }, "items": [t],
        "selectAction": { "type": "Action.Execute", "verb": acao, "title": nome },
    })
}

fn colunas(l: Vec<Value>, quando: Option<&str>) -> Value {
    let mut v = json!({ "type": "ColumnSet", "spacing": "Small", "columns": l });
    if let Some(q) = quando {
        v["$when"] = json!(q);
    }
    v
}

fn folha(corpo: Vec<Value>) -> String {
    json!({
        "type": "AdaptiveCard", "$schema": "http://adaptivecards.io/schemas/adaptive-card.json", "version": "1.5",
        "verticalContentAlignment": "Center", "body": corpo,
    })
    .to_string()
}

pub fn monta(e: &Estado) -> String {
    if !e.widget {
        return folha(vec![texto(tr("Cartão desligado"), "Medium", false), texto(tr("Ligue em Ajustes, no Meus Buds"), "Small", true)]);
    }
    if !e.conectado {
        return folha(vec![
            texto(tr("Fones desconectados"), "Medium", false),
            texto(tr("Tire-os do estojo perto do computador"), "Small", true),
            colunas(vec![botao(tr("Conectar"), "conectar", true), botao(tr("Abrir app"), "janela", false)], None),
        ]);
    }
    let onde = if e.aqui { tr("Som neste computador") } else { tr("Som em outro aparelho") };
    let mut detalhe = texto(&format!("{}. {}", e.nome_do_modo(), e.nivel), "Small", true);
    detalhe["spacing"] = json!("Medium");
    let mut corpo = vec![
        colunas(vec![bateria(tr("Esquerdo"), e.bateria_e), bateria(tr("Estojo"), e.bateria_estojo), bateria(tr("Direito"), e.bateria_d)], None),
        detalhe,
        colunas(MODOS[..2].iter().map(|(m, n)| botao(tr(n), &format!("modo:{m}"), *m == e.modo)).collect(), Some(NAO_PEQUENO)),
        colunas(MODOS[2..].iter().map(|(m, n)| botao(tr(n), &format!("modo:{m}"), *m == e.modo)).collect(), Some(NAO_PEQUENO)),
    ];
    let mut som = texto(e.tocando.as_deref().unwrap_or(onde), "Default", false);
    (som["$when"], som["spacing"]) = (json!(GRANDE), json!("Large"));
    corpo.push(som);
    corpo.push(colunas(
        vec![botao(tr("Anterior"), "anterior", false), botao(tr("Tocar ou pausar"), "tocar", false), botao(tr("Próxima"), "proxima", false)],
        Some(GRANDE),
    ));
    let fim = if e.aqui { (tr("Silenciar microfone"), "microfone") } else { (tr("Trazer para cá"), "trazer") };
    corpo.push(colunas(vec![botao(fim.0, fim.1, false), botao(tr("Abrir app"), "janela", false)], Some(GRANDE)));
    folha(corpo)
}

#[cfg(test)]
mod testes {
    use super::*;

    fn verbos(v: &Value, l: &mut Vec<String>) {
        match v {
            Value::Object(o) => {
                if let Some(Value::String(s)) = o.get("verb") {
                    l.push(s.clone());
                }
                o.values().for_each(|x| verbos(x, l));
            }
            Value::Array(a) => a.iter().for_each(|x| verbos(x, l)),
            _ => {}
        }
    }

    #[test]
    fn cada_situacao_tem_os_botoes_certos() {
        let le = |e: &Estado| {
            let mut l = vec![];
            verbos(&serde_json::from_str(&monta(e)).unwrap(), &mut l);
            l
        };
        let ligado = Estado { conectado: true, aqui: false, bateria_e: Some(9), ..Default::default() };
        assert_eq!(le(&ligado), ["modo:0", "modo:1", "modo:2", "modo:3", "anterior", "tocar", "proxima", "trazer", "janela"]);
        assert!(monta(&ligado).contains("Attention"));
        assert_eq!(le(&Estado::default()), ["conectar", "janela"]);
        assert!(le(&Estado { widget: false, ..ligado }).is_empty());
    }
}
