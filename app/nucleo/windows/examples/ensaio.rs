use b4_protocolo::{comando_de, Ajustes, Canal, Comando, Consulta, Estado, Leitor, Novidade, Quadro};
use b4_windows::bluetooth::{self as bt, Chegada, Ligacao};
use serde_json::{json, Value};
use std::sync::mpsc::{channel, Receiver};
use std::time::{Duration, Instant};

struct Sessao {
    ligacao: Ligacao,
    rx: Receiver<Chegada>,
    leitor: Leitor,
    est: Estado,
}

impl Sessao {
    fn abre(end: u64) -> Result<Self, i32> {
        let (tx, rx) = channel();
        let ligacao = Ligacao::abre(end, Canal::Ajustes, None, move |c| drop(tx.send(c)))?;
        let mut s = Self { ligacao, rx, leitor: Leitor::novo(Canal::Ajustes), est: Estado::default() };
        s.ouve(3000, |s, _, _| s.est.sincronizado);
        s.manda(&Comando::LerEq);
        s.ouve(2000, |_, _, n| *n == Novidade::BandasEq);
        Ok(s)
    }
    fn manda(&self, c: &Comando) {
        assert!(self.ligacao.envia(&c.quadro()), "o canal caiu");
    }
    fn ouve(&mut self, ms: u64, mut basta: impl FnMut(&Self, &Quadro, &Novidade) -> bool) -> bool {
        let fim = Instant::now() + Duration::from_millis(ms);
        while let Ok(Chegada::Dados(d)) = self.rx.recv_timeout(fim.saturating_duration_since(Instant::now())) {
            for q in self.leitor.alimenta(&d) {
                let n = self.est.aplica(&q);
                if basta(self, &q, &n) {
                    return true;
                }
            }
        }
        false
    }
    fn muda(&mut self, chave: &str, v: &Value) -> String {
        let mut previsto = self.est.clone();
        let cs = match comando_de(&mut previsto, chave, v) {
            Ok(c) => c,
            Err(e) => return format!("não enviado: {e}"),
        };
        let id = cs.last().unwrap().id();
        for c in &cs {
            self.manda(c);
            std::thread::sleep(Duration::from_millis(60));
        }
        let mut eco = String::new();
        let ok = self.ouve(1500, |_, q, n| match n {
            Novidade::Confirmado(i, d) if *i == id => {
                eco = d.iter().map(|b| format!("{b:02X}")).collect();
                true
            }
            _ => q.id == 0,
        });
        if ok { format!("confirmou {eco}") } else { "SEM RESPOSTA".into() }
    }
}

fn campo(a: &Ajustes, k: &str) -> Value {
    serde_json::to_value(a).unwrap()[k].clone()
}

fn outro(k: &str, v: &Value) -> Vec<Value> {
    match (k, v) {
        ("modo", _) => vec![json!(1), json!(2), json!(3), json!(0)],
        ("eq", _) => vec![json!(4)],
        ("eq_bandas", _) => vec![json!([3, 2, 1, 0, 0, 0, 1, 2, 3])],
        ("balanco", _) => vec![json!(14)],
        ("amb_e" | "amb_d", _) => vec![json!(2)],
        ("amb_reducao", _) => vec![json!(5)],
        ("ciclo_e" | "ciclo_d", _) => vec![json!(11)],
        ("acao_e", _) => vec![json!(5)],
        ("acao_d", _) => vec![json!(6)],
        ("bixby_idioma", _) => vec![json!(7)],
        ("conversa_tempo", _) => vec![json!(1)],
        (_, Value::Bool(b)) => vec![json!(!b)],
        _ => vec![json!(2)],
    }
}

const CHAVES: &[&str] = &[
    "modo", "nivel_anc", "volume_ambiente", "nivel_adaptativo", "sons_altos", "conversa", "conversa_tempo", "sirene", "um_fone",
    "volume_adaptativo", "pausa_auto", "amb_ligado", "amb_e", "amb_d", "amb_voz", "amb_reducao", "amb_extra", "eq", "eq_bandas",
    "eq_adaptativo", "balanco", "toque_um", "toque_dois", "toque_tres", "toque_segurar", "toque_deslizar", "toque_dois_chamada",
    "toque_segurar_chamada", "acao_e", "acao_d", "ciclo_e", "ciclo_d", "conexao_continua", "propria_voz", "caminho_chamada",
    "chamada_nitida", "baixa_latencia", "falar_sem_parar", "comandos_voz", "bixby", "bixby_idioma", "espacial",
];

fn restaura(end: u64, arquivo: &str) {
    let original: Ajustes = serde_json::from_slice(&std::fs::read(arquivo).unwrap()).unwrap();
    for volta in 0..2 {
        let mut s = Sessao::abre(end).unwrap_or_else(|e| panic!("não abriu: {e}"));
        let cs = original.comandos_desde(&s.est.ajustes);
        println!("volta {volta}: {} diferenças {cs:?}", cs.len());
        for c in cs {
            s.manda(&c);
            s.ouve(400, |_, _, _| false);
        }
        drop(s);
        std::thread::sleep(Duration::from_secs(2));
    }
}

fn silenciosos(end: u64) {
    let abre = || {
        std::thread::sleep(Duration::from_secs(2));
        Sessao::abre(end).unwrap_or_else(|e| panic!("não abriu: {e}"))
    };
    let mut s = abre();
    let original = s.est.ajustes.clone();
    for k in ["amb_extra", "eq_adaptativo", "acao_e", "acao_d", "bixby", "bixby_idioma", "balanco", "toque_tres"] {
        let antes = campo(&original, k);
        let v = outro(k, &antes).remove(0);
        for c in comando_de(&mut s.est.clone(), k, &v).unwrap() {
            s.manda(&c);
        }
        let mut vistos = Vec::new();
        s.ouve(1200, |_, q, _| {
            vistos.push(format!("{:02X}:{}", q.id, q.dados.iter().take(12).map(|b| format!("{b:02X}")).collect::<String>()));
            false
        });
        drop(s);
        s = abre();
        println!("{k:14} {antes} -> {v}: ficou {}   chegou {vistos:?}", campo(&s.est.ajustes, k));
        for c in comando_de(&mut s.est.clone(), k, &antes).unwrap() {
            s.manda(&c);
        }
        s.ouve(600, |_, _, _| false);
    }
    drop(s);
    println!("{}", if abre().est.ajustes == original { "TUDO VOLTOU AO ORIGINAL" } else { "FICOU DIFERENTE" });
}

fn main() {
    b4_windows::inicia_com();
    let f = bt::procura_fone(None).filter(|f| f.conectado).expect("fone não conectado");
    let args: Vec<_> = std::env::args().collect();
    if args.get(1).is_some_and(|a| a == "restaura") {
        return restaura(f.endereco, &args[2]);
    }
    if args.iter().any(|a| a == "silenciosos") {
        return silenciosos(f.endereco);
    }
    let mut s = Sessao::abre(f.endereco).unwrap_or_else(|e| panic!("não abriu: {e}"));
    assert!(s.est.sincronizado, "sem status completo");
    let original = s.est.ajustes.clone();
    println!("posição: {:?} {:?}  bateria: {:?} {:?} estojo {:?}", s.est.lugar_e, s.est.lugar_d, s.est.bateria_e, s.est.bateria_d, s.est.bateria_estojo);

    for k in CHAVES {
        let antes = campo(&original, k);
        for v in outro(k, &antes) {
            let r = s.muda(k, &v);
            let mut status = false;
            s.ouve(500, |_, _, n| {
                status |= *n == Novidade::StatusCompleto;
                false
            });
            println!("{k:22} {antes} -> {v}: {r}; ficou {}{}", campo(&s.est.ajustes, k), if status { " (status)" } else { "" });
        }
        for c in original.comandos_desde(&s.est.ajustes) {
            s.manda(&c);
            let id = c.id();
            s.ouve(800, |_, _, n| matches!(n, Novidade::Confirmado(i, _) if *i == id));
        }
        let volta = s.muda(k, &antes);
        if !volta.starts_with("confirmou") {
            println!("{:22} volta: {volta}", "");
        }
    }
    for c in [Consulta::Sku, Consulta::Diagnostico, Consulta::Estojo, Consulta::Ciclos, Consulta::TipoBateria, Consulta::Multiponto] {
        s.manda(&Comando::Consulta(c));
        let id = Comando::Consulta(c).id();
        println!("consulta {c:?}: {}", if s.ouve(1500, |_, q, _| q.id == id) { "respondeu" } else { "SEM RESPOSTA" });
    }
    drop(s);
    std::thread::sleep(Duration::from_secs(3));
    let fim = Sessao::abre(f.endereco).unwrap_or_else(|e| panic!("não reabriu: {e}"));
    let (a, b) = (serde_json::to_value(&original).unwrap(), serde_json::to_value(&fim.est.ajustes).unwrap());
    let dif: Vec<_> = a.as_object().unwrap().iter().filter(|(k, v)| b[k.as_str()] != **v).map(|(k, v)| format!("{k}: era {v}, está {}", b[k.as_str()])).collect();
    println!("{}", if dif.is_empty() { "TUDO VOLTOU AO ORIGINAL".into() } else { format!("DIFERENÇAS: {dif:#?}") });
}
