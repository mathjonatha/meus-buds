use super::{Config, EqSalvo, Perfil};
use serde_json::{json, Map, Value};
use std::path::Path;

const LIMITE: u64 = 256 * 1024;
const FORA: [&str; 15] = ["ia_ativa", "ia_mcp", "ia_perguntar", "ia_ler_gravacoes", "ia_avisos", "ia_haste", "ia_gravar_mic", "ia_cerebro", "endereco", "porta_troca", "dono", "escuta_microfone", "idioma", "iniciar_com_windows", "eq_salvos"];
const CURVAS: usize = 50;
const NOME: usize = 24;

#[derive(Debug, Clone, PartialEq)]
pub struct Lido {
    preferencias: Option<Map<String, Value>>,
    curvas: Vec<EqSalvo>,
    da_web: bool,
}

pub fn exporta(c: &Config) -> String {
    let mut preferencias = json!(c);
    if let Some(p) = preferencias.as_object_mut() {
        p.retain(|k, v| vai(k, v));
    }
    format!("{:#}", json!({"app": "meus-buds", "formato": 1, "origem": "windows", "curvas": c.eq_salvos, "preferencias": preferencias}))
}

impl Lido {
    pub fn abre(caminho: &Path) -> Option<Self> {
        if std::fs::metadata(caminho).ok()?.len() > LIMITE {
            return None;
        }
        Self::de(&std::fs::read(caminho).ok()?)
    }

    pub fn de(arquivo: &[u8]) -> Option<Self> {
        if arquivo.len() as u64 > LIMITE {
            return None;
        }
        let v: Value = serde_json::from_slice(arquivo.strip_prefix(b"\xef\xbb\xbf").unwrap_or(arquivo)).ok()?;
        if v["app"] != "meus-buds" || v["formato"] != 1 {
            return None;
        }
        let preferencias = matches!(v["origem"].as_str(), Some("windows" | "web")).then(|| {
            let mut p = v["preferencias"].as_object().cloned().unwrap_or_default();
            p.retain(|k, v| vai(k, v));
            p
        });
        let mut curvas: Vec<EqSalvo> = Vec::new();
        for c in v["curvas"].as_array().into_iter().flatten().filter_map(curva) {
            curvas.retain(|x| x.nome != c.nome);
            if curvas.len() < CURVAS {
                curvas.push(c);
            }
        }
        Some(Self { preferencias, curvas, da_web: v["origem"] == "web" })
    }

    pub fn so_curvas(&self) -> bool {
        self.preferencias.is_none()
    }

    pub fn aplica(&self, atual: &Config) -> Config {
        let mut c = atual.clone().junta_uma_a_uma(self.preferencias.clone().unwrap_or_default()).0;
        if self.da_web {
            for n in std::mem::replace(&mut c.perfis, atual.perfis.clone()) {
                match c.perfis.iter_mut().find(|p| p.nome == n.nome) {
                    Some(p) => p.ajustes = n.ajustes,
                    None => c.perfis.push(Perfil { ativo: false, ..n }),
                }
            }
        }
        c.eq_salvos.retain(|s| self.curvas.iter().all(|n| n.nome != s.nome));
        c.eq_salvos.extend(self.curvas.iter().cloned());
        c
    }
}

fn vai(chave: &str, v: &Value) -> bool {
    !FORA.contains(&chave) && !(v.is_null() && matches!(chave, "eixo_sim" | "eixo_nao"))
}

fn visivel(c: &char) -> bool {
    !c.is_control() && !matches!(c, '\u{ad}' | '\u{200b}'..='\u{200f}' | '\u{202a}'..='\u{202e}' | '\u{2060}'..='\u{206f}' | '\u{e000}'..='\u{f8ff}' | '\u{feff}' | '\u{e0000}'..)
}

fn curva(v: &Value) -> Option<EqSalvo> {
    let limpo: String = v["nome"].as_str()?.chars().filter(visivel).collect();
    let nome: String = limpo.trim().chars().take(NOME).collect();
    let bandas: [i8; 9] = serde_json::from_value(v["bandas"].clone()).ok()?;
    (!nome.is_empty() && bandas.iter().all(|b| (-10..=10).contains(b))).then_some(EqSalvo { nome, bandas })
}

#[cfg(test)]
mod testes {
    use super::*;
    use crate::config::Quando;

    fn curvas(nomes: &[&str]) -> Vec<EqSalvo> {
        nomes.iter().map(|n| EqSalvo { nome: (*n).into(), bandas: [-10, -3, 0, 2, 4, 4, 2, 0, 10] }).collect()
    }

    fn arquivo(origem: &str, curvas: Value, preferencias: Value) -> Option<Lido> {
        Lido::de(json!({"app": "meus-buds", "formato": 1, "origem": origem, "curvas": curvas, "preferencias": preferencias}).to_string().as_bytes())
    }

    fn cheia() -> Config {
        let mut c = Config { tema: "light".into(), alerta_bateria: 30, daqui_modo: Some(2), eixo_sim: Some([0.1, -0.7, 0.3]), eq_salvos: curvas(&["Podcast", "Festa"]), ..Config::default() };
        c.atalhos.insert("abrir:C:\\a.exe".into(), "Ctrl+Alt+A".into());
        c.perfis[0].ativo = true;
        c
    }

    fn do_aparelho() -> Config {
        Config { idioma: "es".into(), iniciar_com_windows: true, escuta_microfone: "mic".into(), endereco: Some(123_456), porta_troca: Some(9), dono: Some(7), ..Config::default() }
    }

    #[test]
    fn ida_e_volta_igual() {
        let c = cheia();
        let lido = Lido::de(exporta(&c).as_bytes()).unwrap();
        assert!(!lido.so_curvas());
        assert_eq!(lido.aplica(&Config::default()), c);
        assert_eq!(lido.aplica(&c), c);
        assert_eq!(Lido::de(format!("\u{feff}{}", exporta(&c)).as_bytes()), Some(lido));
    }

    #[test]
    fn o_que_e_do_aparelho_nao_sai_nem_entra() {
        let saiu: Value = serde_json::from_str(&exporta(&do_aparelho())).unwrap();
        assert!(FORA.iter().all(|k| saiu["preferencias"].get(k).is_none()), "{saiu}");
        assert_eq!((saiu["origem"].as_str(), saiu["formato"].as_u64()), (Some("windows"), Some(1)));
        let intruso = json!({"idioma": "en", "iniciar_com_windows": false, "escuta_microfone": "x", "endereco": 1, "porta_troca": 1, "dono": 1, "eq_salvos": [], "tema": "light"});
        let atual = Config { eq_salvos: curvas(&["Minha"]), ..do_aparelho() };
        let novo = arquivo("windows", json!([]), intruso).unwrap().aplica(&atual);
        assert_eq!(novo, Config { tema: "light".into(), ..atual });
    }

    #[test]
    fn calibracao_vazia_ou_torta_nao_sai_nem_apaga_a_que_existe() {
        let saiu: Value = serde_json::from_str(&exporta(&Config::default())).unwrap();
        assert!(["eixo_sim", "eixo_nao"].iter().all(|k| saiu["preferencias"].get(k).is_none()), "{saiu}");
        let atual = Config { eixo_sim: Some([0.0, 0.0, 1.0]), eixo_nao: Some([0.0, 1.0, 0.0]), ..Config::default() };
        for ruim in [json!(null), json!([1, 2]), json!([1, 2, 3, 4]), json!([1, "a", 0]), json!("x")] {
            let p = json!({"eixo_sim": ruim.clone(), "eixo_nao": ruim});
            assert_eq!(arquivo("web", json!([]), p).unwrap().aplica(&atual), atual);
        }
    }

    #[test]
    fn chave_estranha_e_tipo_errado_sao_ignorados_e_o_resto_vale() {
        let p = json!({"inventado": 1, "postura": "sim", "perfis": "nenhum", "daqui_modo": -1, "tema": "light", "alerta_bateria": 200, "postura_graus": 1});
        let atual = Config { cor: "gelo".into(), ..Config::default() };
        let novo = arquivo("web", json!([]), p).unwrap().aplica(&atual);
        assert_eq!(novo, Config { tema: "light".into(), alerta_bateria: 50, postura_graus: 10, ..atual });
    }

    #[test]
    fn curva_ruim_fica_de_fora_e_a_repetida_e_trocada() {
        let z = [0; 9];
        let lista = json!([
            {"nome": " Gra\u{7}ves\u{202e} ", "bandas": z}, {"nome": "a".repeat(30), "bandas": z}, {"nome": " \n ", "bandas": z},
            {"nome": "Oito", "bandas": &z[1..]}, {"nome": "Alta", "bandas": [11, 0, 0, 0, 0, 0, 0, 0, 0]}, {"nome": "Meia", "bandas": [0.5, 0, 0, 0, 0, 0, 0, 0, 0]},
            {"nome": 1, "bandas": z}, "lixo", {"nome": "Podcast", "bandas": z},
        ]);
        let atual = Config { eq_salvos: curvas(&["Podcast", "Festa"]), ..Config::default() };
        let novo = arquivo("windows", lista, json!({})).unwrap().aplica(&atual);
        let nomes: Vec<_> = novo.eq_salvos.iter().map(|c| c.nome.as_str()).collect();
        assert_eq!(nomes, ["Festa", "Graves", &"a".repeat(24), "Podcast"]);
        assert_eq!(novo.eq_salvos[3].bandas, z);
        let muitas: Vec<_> = (0..60).map(|n| json!({"nome": n.to_string(), "bandas": z})).collect();
        assert_eq!(arquivo("web", json!(muitas), json!({})).unwrap().aplica(&Config::default()).eq_salvos.len(), 50);
    }

    #[test]
    fn perfil_vindo_da_web_so_troca_os_ajustes() {
        let p = |nome: &str, programas: &[&str], quando, ativo, modo: u8| Perfil {
            nome: nome.into(),
            programas: programas.iter().map(|p| (*p).into()).collect(),
            quando,
            ativo,
            ajustes: Map::from_iter([("modo".into(), json!(modo))]),
        };
        let (frente, aberto) = (Quando::NaFrente, Quando::Aberto);
        let atual = Config { perfis: vec![p("Música", &["spotify.exe"], aberto, true, 1), p("Só daqui", &["a.exe"], frente, true, 2)], ..Config::default() };
        let veio = json!({"perfis": [p("Novo", &[], frente, true, 3), p("Música", &[], frente, false, 0)]});
        let da_web = arquivo("web", json!([]), veio.clone()).unwrap().aplica(&atual);
        assert_eq!(da_web.perfis, [p("Música", &["spotify.exe"], aberto, true, 0), p("Só daqui", &["a.exe"], frente, true, 2), p("Novo", &[], frente, false, 3)]);
        let do_windows = arquivo("windows", json!([]), veio).unwrap().aplica(&atual);
        assert_eq!(do_windows.perfis, [p("Novo", &[], frente, true, 3), p("Música", &[], frente, false, 0)]);
        assert_eq!(arquivo("web", json!([]), json!({})).unwrap().aplica(&atual), atual);
    }

    #[test]
    fn de_outra_familia_so_vem_as_curvas() {
        let lido = arquivo("android", json!([{"nome": "Nova", "bandas": [1, 1, 1, 1, 1, 1, 1, 1, 1]}]), json!({"tema": "light"})).unwrap();
        assert!(lido.so_curvas());
        let novo = lido.aplica(&Config::default());
        assert_eq!((novo.tema.as_str(), novo.eq_salvos.len()), ("dark", 1));
    }

    #[test]
    fn formato_novo_lixo_e_arquivo_grande_sao_recusados() {
        let de = |v: Value| Lido::de(v.to_string().as_bytes());
        assert!(de(json!({"app": "meus-buds", "formato": 1})).is_some());
        assert!(de(json!({"app": "meus-buds", "formato": 2})).is_none());
        assert!(de(json!({"app": "outro", "formato": 1})).is_none());
        assert!(de(json!({"formato": 1})).is_none() && de(json!([1])).is_none() && de(json!("meus-buds")).is_none());
        assert!(Lido::de(b"nada disso").is_none() && Lido::de(b"").is_none());
        let grande = json!({"app": "meus-buds", "formato": 1, "sobra": "x".repeat(LIMITE as usize)});
        assert!(de(grande.clone()).is_none());
        let caminho = std::env::temp_dir().join(format!("meus-buds-teste-{}.json", std::process::id()));
        std::fs::write(&caminho, grande.to_string()).unwrap();
        assert!(Lido::abre(&caminho).is_none());
        std::fs::write(&caminho, exporta(&cheia())).unwrap();
        assert!(Lido::abre(&caminho).is_some());
        std::fs::remove_file(&caminho).unwrap();
    }
}
