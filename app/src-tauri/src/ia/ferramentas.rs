use super::protocolo::Acesso;
use super::gravacao;
use super::{acao_livre, categoria, preferencia_livre, texto, Ordem, Sugestao, CATALOGO, CATEGORIAS, ESTILOS};
use crate::motor::{self, Visao};
use crate::{arquivos, diario};
use b4_windows::sistema::programas_abertos;
use serde_json::{json, Map, Value};
use std::sync::LazyLock;

pub static FERRAMENTAS: LazyLock<Value> = LazyLock::new(|| serde_json::from_str(include_str!("ferramentas.json")).expect("ferramentas.json"));

type Resposta = Result<Value, String>;

pub fn chama(nome: &str, p: &Value, a: &dyn Acesso) -> Option<Resposta> {
    if !FERRAMENTAS.as_array()?.iter().any(|f| f["name"] == nome) {
        return None;
    }
    let v = match a.visao() {
        None => return Some(Err(texto("sem_app").into())),
        Some(v) if !v.config.ia_ativa || !v.config.ia_mcp => return Some(Err(texto("desligada").into())),
        Some(v) => v,
    };
    let o = |k: &str| p[k].as_object().cloned().unwrap_or_default();
    let s = |k: &str| p[k].as_str().unwrap_or_default().trim().to_string();
    Some(match nome {
        "ler_estado" => Ok(estado(&v)),
        "listar_opcoes" => Ok(opcoes(&v, &s("parte"))),
        "mudar_ajustes" => ajustes(&v, o("ajustes")).and_then(|x| a.ordena(Ordem::Ajustar(x))),
        "mudar_preferencias" => preferencias(o("preferencias")).and_then(|x| a.ordena(Ordem::Configurar(x))),
        "agir" => match s("acao") {
            x if acao_livre(&x) => a.ordena(Ordem::Agir(x)),
            x => Err(format!("{x}: {}", texto("acao_proibida"))),
        },
        "salvar_perfil" => perfil(&v, p, &s("nome")).and_then(|l| a.ordena(Ordem::Configurar(um("perfis", l)))),
        "apagar_perfil" => sem(json!(v.config.perfis), &s("nome")).and_then(|l| a.ordena(Ordem::Configurar(um("perfis", l)))),
        "apagar_curva" => sem(json!(v.config.eq_salvos), &s("nome")).and_then(|l| a.ordena(Ordem::Configurar(um("eq_salvos", l)))),
        "salvar_curva" => salva_curva(&v, p, &s("nome"), a),
        "estilos" => match s("usar") {
            x if x.is_empty() => Ok(json!(*ESTILOS)),
            x if x == "normal" => a.ordena(Ordem::Agir("estilo:".into())),
            x if ESTILOS.iter().any(|e| e.id == x) => a.ordena(Ordem::Agir(format!("estilo:{x}"))),
            x => Err(format!("{x}: {}", texto("chave_desconhecida"))),
        },
        "gravacoes" if !v.config.ia_ler_gravacoes => Err(texto("sem_gravacoes").into()),
        "gravacoes" => gravacoes(&s("ler")),
        "o_que_toca" => Ok(json!({ "em_uso": v.ia.em_uso, "tocando": v.tocando, "reconhecido": v.ia.conteudo, "som_do_momento": v.ia.som })),
        "classificar" => a.ordena(Ordem::Classificar { categoria: s("categoria"), genero: s("genero").chars().take(30).collect() }),
        "mudar_som_da_categoria" => som_da_categoria(&v, p, &s("categoria")).and_then(|x| a.ordena(Ordem::Configurar(x))),
        "dados_de_uso" => Ok(uso(p["dias"].as_u64().unwrap_or(14) as usize)),
        "modo_foco" => a.ordena(Ordem::Agir(format!("foco:{}", p["minutos"].as_u64().unwrap_or(0)))),
        "falar" => a.ordena(Ordem::Falar(s("texto").chars().take(300).collect())),
        "sugerir" => sugestao(&v, p).and_then(|x| a.ordena(Ordem::Sugerir(x))),
        "programas_abertos" => Ok(programas_abertos().into_iter().map(|p| p.exe).collect()),
        "diagnostico" => Ok(json!(diario::ultimas(p["linhas"].as_u64().unwrap_or(80).min(300) as usize))),
        "desfazer_mudancas_da_ia" => a.ordena(Ordem::Desfazer),
        _ => return None,
    })
}

fn gravacoes(ler: &str) -> Resposta {
    if ler.is_empty() {
        let l = gravacao::todas().into_iter().map(|g| json!({ "id": g.id, "nome": g.nome, "segundos": g.segundos, "transcrita": g.transcrita, "resumo": g.resumo }));
        return Ok(l.collect());
    }
    let g = gravacao::abre(ler).ok_or_else(|| format!("{ler}: {}", texto("chave_desconhecida")))?;
    Ok(json!({ "id": g.id, "nome": g.nome, "transcricao": gravacao::texto(&g), "resumo": g.resumo }))
}

fn um(chave: &str, v: Value) -> Map<String, Value> {
    Map::from_iter([(chave.to_string(), v)])
}

pub fn estado(v: &Visao) -> Value {
    let f = &v.fone;
    json!({
        "situacao": v.situacao, "conectado": f.sincronizado, "nome": v.nome, "versao_do_app": v.versao,
        "bateria": { "esquerdo": f.bateria_e, "direito": f.bateria_d, "estojo": f.bateria_estojo, "carregando": [f.carregando_e, f.carregando_d] },
        "posicao": { "esquerdo": f.lugar_e, "direito": f.lugar_d },
        "som_neste_computador": f.multiponto.map(|m| m.aqui), "em_chamada": f.multiponto.map(|m| m.em_chamada),
        "ajustes": f.ajustes, "tocando": v.tocando, "perfil": v.perfil, "perfil_fixo": v.perfil_fixo,
        "microfone_mudo": v.microfone_mudo, "pausa_marcada": v.pausa, "ia": v.ia, "som_de_ambiente": v.ambiente,
    })
}

fn opcoes(v: &Visao, parte: &str) -> Value {
    let agora = |grupo: &str, valores: Value| -> Value {
        let l = CATALOGO[grupo].as_object().into_iter().flatten();
        l.map(|(k, d)| (k.clone(), json!({ "o_que": d, "agora": valores[k] }))).collect::<Map<_, _>>().into()
    };
    let mut r = Map::new();
    let tudo = parte.is_empty() || parte == "tudo";
    if tudo || parte == "ajustes" {
        r.insert("ajustes".into(), agora("ajustes", json!(v.fone.ajustes)));
    }
    if tudo || parte == "preferencias" {
        r.insert("preferencias".into(), agora("preferencias", json!(v.config)));
    }
    if tudo || parte == "acoes" {
        r.insert("acoes".into(), CATALOGO["acoes"].clone());
    }
    if tudo || parte == "categorias" {
        let l = CATEGORIAS.iter().map(|c| json!({ "id": c.id, "nome": c.nome, "bandas": v.config.auto_tabela.get(c.id).unwrap_or(&c.curva) }));
        r.insert("categorias".into(), l.collect());
    }
    r.into()
}

fn ajustes(v: &Visao, l: Map<String, Value>) -> Result<Map<String, Value>, String> {
    if l.is_empty() {
        return Err(texto("chave_desconhecida").into());
    }
    if !v.fone.sincronizado {
        return Err(texto("sem_fone").into());
    }
    conhecidos(&l)?;
    Ok(l)
}

fn conhecidos(l: &Map<String, Value>) -> Result<(), String> {
    let mut e = b4_protocolo::Estado::default();
    e.ajustes.nivel_adaptativo = Some(0);
    for (k, v) in l {
        if CATALOGO["ajustes"].get(k).is_none() {
            return Err(format!("{k}: {}", texto("chave_desconhecida")));
        }
        b4_protocolo::comando_de(&mut e, k, v).map_err(|m| format!("{k}: {m}"))?;
    }
    Ok(())
}

fn preferencias(l: Map<String, Value>) -> Result<Map<String, Value>, String> {
    if l.is_empty() {
        return Err(texto("chave_desconhecida").into());
    }
    l.iter().try_for_each(|(k, v)| preferencia_livre(k, v))?;
    Ok(l)
}

fn sem(lista: Value, nome: &str) -> Resposta {
    let mut l = lista.as_array().cloned().unwrap_or_default();
    let antes = l.len();
    l.retain(|i| i["nome"] != nome);
    if l.len() == antes {
        return Err(format!("{nome}: {}", texto("chave_desconhecida")));
    }
    Ok(l.into())
}

fn com(lista: Value, novo: Value) -> Value {
    let mut l = lista.as_array().cloned().unwrap_or_default();
    match l.iter_mut().find(|i| i["nome"] == novo["nome"]) {
        Some(i) => *i = novo,
        None => l.push(novo),
    }
    l.into()
}

fn perfil(v: &Visao, p: &Value, nome: &str) -> Resposta {
    let ajustes = p["ajustes"].as_object().cloned().unwrap_or_default();
    conhecidos(&ajustes)?;
    if nome.is_empty() || nome.chars().count() > 40 {
        return Err(format!("nome: {}", texto("chave_desconhecida")));
    }
    let velho = v.config.perfis.iter().find(|x| x.nome == nome);
    let programas: Vec<String> = match p["programas"].as_array() {
        Some(l) => l.iter().filter_map(|x| x.as_str()).map(str::to_lowercase).collect(),
        None => velho.map(|x| x.programas.clone()).unwrap_or_default(),
    };
    let quando = p.get("quando").cloned().or_else(|| velho.map(|x| json!(x.quando))).unwrap_or(json!("na_frente"));
    let novo = json!({ "nome": nome, "programas": programas, "quando": quando, "ativo": p["ativo"].as_bool().unwrap_or(true), "ajustes": ajustes });
    Ok(com(json!(v.config.perfis), novo))
}

fn bandas(p: &Value) -> Result<[i8; 9], String> {
    let l: Option<[i8; 9]> = serde_json::from_value(p["bandas"].clone()).ok();
    l.filter(|l| l.iter().all(|b| (-10..=10).contains(b))).ok_or_else(|| CATALOGO["ajustes"]["eq_bandas"].as_str().unwrap_or_default().into())
}

fn salva_curva(v: &Visao, p: &Value, nome: &str, a: &dyn Acesso) -> Resposta {
    let b = bandas(p)?;
    let nome: String = nome.chars().filter(|c| !c.is_control()).take(24).collect();
    if nome.is_empty() {
        return Err(format!("nome: {}", texto("chave_desconhecida")));
    }
    let l = com(json!(v.config.eq_salvos), json!({ "nome": nome, "bandas": b }));
    let salvou = a.ordena(Ordem::Configurar(um("eq_salvos", l)))?;
    if p["usar"] != true {
        return Ok(salvou);
    }
    ajustes(v, um("eq_bandas", json!(b))).and_then(|x| a.ordena(Ordem::Ajustar(x)))
}

fn som_da_categoria(v: &Visao, p: &Value, id: &str) -> Result<Map<String, Value>, String> {
    let c = categoria(id).ok_or_else(|| format!("{id}: {}", texto("chave_desconhecida")))?;
    let mut t = v.config.auto_tabela.clone();
    t.insert(c.id.into(), bandas(p)?);
    Ok(um("auto_tabela", json!(t)))
}

pub fn sugestao(v: &Visao, p: &Value) -> Result<Sugestao, String> {
    let s: Sugestao = serde_json::from_value(p.clone()).map_err(|e| e.to_string())?;
    let junta = v.config.junta(Value::Object(s.preferencias.clone()));
    s.preferencias.iter().try_for_each(|(k, v)| preferencia_livre(k, v))?;
    junta?;
    conhecidos(&s.ajustes)?;
    let texto: String = s.texto.chars().filter(|c| !c.is_control()).take(200).collect();
    (!texto.trim().is_empty()).then_some(Sugestao { texto, ..s }).ok_or_else(|| "texto".into())
}

pub fn uso(dias: usize) -> Value {
    let l = motor::uso();
    let pula = l.len().saturating_sub(dias.clamp(1, 60));
    let bateria: Vec<Value> = arquivos::le("bateria.json").unwrap_or_default();
    let resto = bateria.len().saturating_sub(200);
    json!({
        "unidade": "segundos",
        "dias": l.into_iter().skip(pula).collect::<std::collections::BTreeMap<_, _>>(),
        "bateria_7_dias": { "campos": "t = segundos Unix, e = esquerdo, d = direito, c = estojo", "leituras": bateria[resto..] },
        "saude_da_bateria": motor::saude(),
    })
}

pub fn para_sugerir(v: &Visao) -> String {
    json!({ "estado": estado(v), "opcoes": opcoes(v, "tudo"), "uso": uso(14) }).to_string()
}

#[cfg(test)]
mod testes {
    use super::*;
    use crate::ia::protocolo::responde;
    use std::sync::Mutex;

    struct Falso {
        visao: Visao,
        ordens: Mutex<Vec<String>>,
    }

    impl Acesso for Falso {
        fn visao(&self) -> Option<Visao> {
            Some(self.visao.clone())
        }
        fn ordena(&self, o: Ordem) -> Resposta {
            self.ordens.lock().unwrap().push(format!("{o:?}"));
            Ok(json!("feito"))
        }
    }

    fn falso(ligada: bool) -> Falso {
        let mut visao = Visao::de_teste();
        visao.config.ia_ativa = ligada;
        visao.fone.sincronizado = true;
        Falso { visao, ordens: Mutex::default() }
    }

    fn usa(a: &Falso, nome: &str, p: Value) -> Value {
        let l = responde(&json!({ "jsonrpc": "2.0", "id": 1, "method": "tools/call", "params": { "name": nome, "arguments": p } }).to_string(), a);
        serde_json::from_str::<Value>(&l).unwrap()["result"].clone()
    }

    #[test]
    fn aperto_de_mao_e_mensagens_estranhas() {
        let a = falso(true);
        let r = |s: &str| serde_json::from_str::<Value>(&responde(s, &a)).unwrap_or_default();
        let i = r(r#"{"jsonrpc":"2.0","id":0,"method":"initialize","params":{"protocolVersion":"2025-06-18"}}"#);
        assert_eq!((i["result"]["protocolVersion"].as_str(), i["result"]["serverInfo"]["name"].as_str()), (Some("2025-06-18"), Some("meus-buds")));
        assert_eq!(r(r#"{"jsonrpc":"2.0","id":0,"method":"initialize","params":{"protocolVersion":"1999"}}"#)["result"]["protocolVersion"], "2025-11-25");
        assert_eq!(responde(r#"{"jsonrpc":"2.0","method":"notifications/initialized"}"#, &a), "");
        assert_eq!(r("lixo")["error"]["code"], -32700);
        assert_eq!(r(r#"{"jsonrpc":"2.0","id":"x","method":"outro"}"#)["error"]["code"], -32601);
        assert_eq!(r(r#"{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"formatar"}}"#)["error"]["code"], -32602);
        assert_eq!(r(r#"[{"id":1,"method":"ping"},{"method":"x"}]"#).as_array().map(Vec::len), Some(1));
        assert!(!responde(r#"{"id":1,"method":"tools/list"}"#, &a).contains('\n'));
    }

    #[test]
    fn toda_ferramenta_anunciada_responde() {
        let a = falso(true);
        for f in FERRAMENTAS.as_array().unwrap() {
            let nome = f["name"].as_str().unwrap();
            assert_eq!(f["inputSchema"]["type"], "object", "{nome}");
            assert!(chama(nome, &json!({}), &a).is_some(), "{nome}");
        }
    }

    #[test]
    fn desligada_nao_le_nem_muda() {
        let a = falso(false);
        for f in FERRAMENTAS.as_array().unwrap() {
            assert_eq!(usa(&a, f["name"].as_str().unwrap(), json!({}))["isError"], true);
        }
        assert!(a.ordens.lock().unwrap().is_empty());
    }

    #[test]
    fn o_que_nao_pode_nem_chega_ao_motor() {
        let a = falso(true);
        let casos = [
            ("agir", json!({"acao": "abrir:calc.exe"})), ("agir", json!({"acao": "sair"})), ("agir", json!({})),
            ("mudar_ajustes", json!({"ajustes": {"modo": 9}})), ("mudar_ajustes", json!({"ajustes": {"firmware": 1}})), ("mudar_ajustes", json!({"ajustes": {"eq_bandas": [1, 2]}})),
            ("mudar_preferencias", json!({"preferencias": {"ia_ativa": false}})), ("mudar_preferencias", json!({"preferencias": {"segurar_e": "teclas:Win+R"}})),
            ("salvar_perfil", json!({"nome": "x", "ajustes": {"inventado": 1}})), ("apagar_perfil", json!({"nome": "nao existe"})),
            ("salvar_curva", json!({"nome": "x", "bandas": [11, 0, 0, 0, 0, 0, 0, 0, 0]})), ("estilos", json!({"usar": "zzz"})),
            ("sugerir", json!({"texto": "x", "preferencias": {"dono": 1}})), ("sugerir", json!({"texto": " "})),
        ];
        for (n, p) in casos {
            assert_eq!(usa(&a, n, p.clone())["isError"], true, "{n} {p}");
        }
        assert!(a.ordens.lock().unwrap().is_empty());
    }

    #[test]
    fn criar_e_mudar_perfil_preserva_os_outros() {
        let a = falso(true);
        usa(&a, "salvar_perfil", json!({"nome": "Edição", "programas": ["Premiere.EXE"], "ajustes": {"modo": 1}}));
        usa(&a, "salvar_perfil", json!({"nome": "Jogo", "ajustes": {"modo": 0}}));
        let o = a.ordens.lock().unwrap();
        assert!(o[0].contains("premiere.exe") && o[0].contains("Reunião") && o[0].contains("Jogo"), "{}", o[0]);
        assert!(o[1].contains("steam.exe"), "o programa de antes continua: {}", o[1]);
    }
}
