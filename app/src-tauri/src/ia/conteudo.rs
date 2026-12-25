use super::cerebro::{json_da, Cerebro, Papel};
use super::{categoria, janela};
use b4_windows::midia::Tocando;
use b4_windows::web;
use serde::{Deserialize, Serialize};
use serde_json::{json, Value};
use std::sync::atomic::AtomicBool;
use std::sync::Mutex;
use std::time::{Duration, Instant};

pub const VOZ: &str = "voz";
const OCIOSO: Duration = Duration::from_secs(300);
static CLASSIFICADOR: Mutex<Option<(String, Cerebro, Instant)>> = Mutex::new(None);

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Achado {
    pub categoria: String,
    pub genero: String,
    pub fonte: String,
}

impl Achado {
    pub fn novo(categoria: &str, genero: &str, fonte: &str) -> Self {
        Self { categoria: categoria.into(), genero: genero.into(), fonte: fonte.into() }
    }
}

pub fn chave(t: &Tocando) -> String {
    format!("{}\u{1f}{}", simples(&t.artista), simples(&t.titulo))
}

fn simples(s: &str) -> String {
    let solto = |c: char| match c.to_lowercase().next().unwrap_or(c) {
        'á' | 'à' | 'â' | 'ã' | 'ä' => 'a',
        'é' | 'ê' | 'è' | 'ë' => 'e',
        'í' | 'î' | 'ï' => 'i',
        'ó' | 'ô' | 'õ' | 'ö' => 'o',
        'ú' | 'û' | 'ü' => 'u',
        'ç' => 'c',
        'ñ' => 'n',
        c if c.is_alphanumeric() => c,
        _ => ' ',
    };
    s.chars().map(solto).collect::<String>().split_whitespace().collect::<Vec<_>>().join(" ")
}

const GENEROS: [(&str, &[&str]); 9] = [
    ("jogo", &["video game"]),
    ("filme", &["trilha sonora", "soundtrack"]),
    ("voz", &["podcast", "audiolivro", "audiobook", "spoken word", "falado", "comedy", "comedia"]),
    ("classica", &["classic music", "classical", "classica", "clasica", "opera", "orquestra", "orchestra", "barroc", "baroque", "chamber"]),
    ("brasileira", &["sertanej", "samba", "pagode", "mpb", "forro", "bossa", "axe", "brasileir", "brazilian", "brasileno", "choro", "piseiro", "arrocha"]),
    ("urbana", &["hip hop", "rap", "funk", "trap", "reggaeton", "drill", "r b", "urban"]),
    ("eletronica", &["electr", "eletr", "house", "techno", "trance", "dance", "dubstep", "drum and bass", "drum bass", "edm", "disco"]),
    ("jazz", &["jazz", "blues", "soul", "swing"]),
    ("rock", &["rock", "metal", "punk", "grunge", "hardcore", "alternativ", "indie"]),
];

pub fn do_genero(g: &str) -> Option<&'static str> {
    let g = format!(" {} ", simples(g));
    let tem = |p: &str| g.contains(&format!(" {p}"));
    let achou = GENEROS.iter().find(|(_, l)| l.iter().any(|p| tem(p))).map(|(c, _)| *c);
    achou.or_else(|| tem("pop").then_some("pop"))
}

pub fn pela_regra(t: &Tocando) -> Option<Achado> {
    if let Some((c, g)) = t.generos.iter().find_map(|g| Some((do_genero(g)?, g))) {
        return Some(Achado::novo(c, g, "arquivo"));
    }
    let programa = t.programa.to_lowercase();
    let texto = format!(" {} {} ", simples(&t.titulo), simples(&t.artista));
    let tem = |l: &[&str]| l.iter().any(|p| texto.contains(&format!(" {p}")));
    if ["netflix", "primevideo", "disney", "hbomax", "crunchyroll", "plex", "stremio", "globoplay"].iter().any(|p| programa.contains(p)) {
        return Some(Achado::novo("filme", "", "regra"));
    }
    if programa.contains("audible") || tem(&["podcast", "podcasts", "audiolivro", "audiobook", "aula ", "videoaula", "curso ", "palestra", "webinar"]) {
        return Some(Achado::novo(VOZ, "", "regra"));
    }
    if tem(&["trailer", "teaser", "filme completo", "full movie", "temporada", "season ", "episodio completo"]) {
        return Some(Achado::novo("filme", "", "regra"));
    }
    let de_video = ["vlc", "mpc-hc", "mpc-be", "mpv", "potplayer"].iter().any(|p| programa.contains(p));
    (de_video && t.video).then(|| Achado::novo("filme", "", "regra"))
}

fn do_catalogo(r: &Value, t: &Tocando) -> Option<Achado> {
    let (titulo, artista) = (simples(&t.titulo), simples(&t.artista));
    let artista = artista.trim_end_matches(" topic").trim_end_matches("vevo").trim();
    let bate = |x: &&Value| {
        let (a, n) = (simples(x["artistName"].as_str().unwrap_or_default()), simples(x["trackName"].as_str().unwrap_or_default()));
        let mesmo = !a.is_empty() && (a == artista || (artista.len() > 3 && a.contains(artista)) || titulo.contains(&a));
        mesmo && n.len() > 1 && (titulo.contains(&n) || n.contains(&titulo))
    };
    r["results"].as_array()?.iter().filter(bate).find_map(|x| {
        let g = x["primaryGenreName"].as_str()?;
        Some(Achado::novo(do_genero(g)?, g, "catalogo"))
    })
}

pub fn pelo_catalogo(t: &Tocando) -> Option<Achado> {
    let termo: String = format!("{} {}", t.titulo, t.artista).chars().take(120).collect();
    let r = web::busca(&format!("https://itunes.apple.com/search?entity=song&limit=5&country=BR&term={}", web::parte(&termo)))?;
    do_catalogo(&serde_json::from_str(&r).ok()?, t)
}

pub fn da_resposta(r: &str) -> Option<Achado> {
    let v = json_da(r)?;
    let id = v["categoria"].as_str()?;
    let id = if id == "outro" { id } else { categoria(id)?.id };
    let genero: String = v["genero"].as_str().unwrap_or_default().chars().filter(|c| !c.is_control()).take(30).collect();
    Some(Achado::novo(id, &genero, "ia"))
}

fn do_navegador(t: &Tocando) -> bool {
    let p = t.programa.to_lowercase();
    ["chrome", "msedge", "firefox", "brave", "opera", "vivaldi"].iter().any(|n| p.contains(n))
}

pub fn pela_janela(t: &Tocando, site: Option<&'static str>) -> Option<Achado> {
    let s = site.filter(|_| do_navegador(t))?;
    Some(Achado::novo(janela::do_site(s)?, s, "janela"))
}

pub fn pela_ia(t: &Tocando, site: Option<&'static str>, tipo: &str) -> Option<Achado> {
    let mut g = CLASSIFICADOR.lock().ok()?;
    let mesmo = g.as_ref().is_some_and(|(x, _, _)| x == tipo);
    if !mesmo {
        *g = Some((tipo.into(), Cerebro::novo(tipo, Papel::Classifica).ok()?, Instant::now()));
    }
    let (_, c, usado) = g.as_mut()?;
    *usado = Instant::now();
    let curto = |s: &str| s.chars().take(200).collect::<String>();
    let p = json!({ "titulo": curto(&t.titulo), "artista": curto(&t.artista), "album": curto(&t.album), "programa": curto(&t.programa), "video": t.video, "site": site.filter(|_| do_navegador(t)) });
    let r = c.pergunta(&p.to_string(), &AtomicBool::new(false));
    if r.is_err() {
        *g = None;
    }
    da_resposta(&r.ok()?)
}

pub fn descansa(ja: bool) {
    if let Ok(mut g) = CLASSIFICADOR.try_lock() {
        if g.as_ref().is_some_and(|(_, _, t)| ja || t.elapsed() > OCIOSO) {
            *g = None;
        }
    }
}

pub fn descobre(t: &Tocando, site: Option<&'static str>, ia: Option<&str>) -> Achado {
    let achado = pela_regra(t).or_else(|| pela_janela(t, site)).or_else(|| pelo_catalogo(t)).or_else(|| pela_ia(t, site, ia?));
    achado.unwrap_or_else(|| Achado::novo("outro", "", "nada"))
}

#[cfg(test)]
mod testes {
    use super::*;

    fn t(titulo: &str, artista: &str, programa: &str) -> Tocando {
        Tocando { titulo: titulo.into(), artista: artista.into(), programa: programa.into(), tocando: true, ..Default::default() }
    }

    #[test]
    fn generos_nos_tres_idiomas() {
        for (g, c) in [("Hard rock", "rock"), ("Sertanejo", "brasileira"), ("Hip-Hop/Rap", "urbana"), ("R&B/Soul", "urbana"), ("Clássica", "classica"), ("Electronic", "eletronica"), ("Eletrônica", "eletronica"), ("Pop latino", "pop"), ("K-Pop", "pop"), ("MPB", "brasileira"), ("Trilha sonora", "filme"), ("Jazz", "jazz"), ("Dance", "eletronica")] {
            assert_eq!(do_genero(g), Some(c), "{g}");
        }
        for g in ["New Age", "Ligeira", "", "Worldwide"] {
            assert_eq!(do_genero(g), None, "{g}");
        }
    }

    #[test]
    fn regras_sem_internet() {
        let c = |x: Tocando| pela_regra(&x).map(|a| a.categoria);
        assert_eq!(c(t("Interestelar | Trailer Dublado", "Warner", "chrome.exe")).as_deref(), Some("filme"));
        assert_eq!(c(t("Podcast do Zé #12", "", "chrome.exe")).as_deref(), Some("voz"));
        assert_eq!(c(t("Qualquer", "", "4DF9E0F8.Netflix_mcm4njqhnhss8!Netflix.App")).as_deref(), Some("filme"));
        assert_eq!(c(t("Back In Black", "AC/DC", "Spotify.exe")), None);
        assert_eq!(c(t("Paula", "Zoé", "Spotify.exe")), None, "não confunde com aula");
        assert_eq!(c(Tocando { generos: vec!["Metal".into()], ..t("x", "y", "") }).as_deref(), Some("rock"));
    }

    #[test]
    fn catalogo_so_vale_com_o_mesmo_artista() {
        let r = json!({"results": [
            {"artistName": "Johann Debussy", "trackName": "Clair De Lune", "primaryGenreName": "Rock"},
            {"artistName": "AC/DC", "trackName": "Back In Black", "primaryGenreName": "Hard rock"},
        ]});
        assert_eq!(do_catalogo(&r, &t("Clair de Lune", "Claude Debussy", "")), None);
        assert_eq!(do_catalogo(&r, &t("Back In Black", "AC/DC", "")).unwrap().categoria, "rock");
        assert_eq!(do_catalogo(&r, &t("AC/DC - Back In Black (Official Video)", "acdcVEVO", "")).unwrap().categoria, "rock");
        assert_eq!(do_catalogo(&json!({}), &t("a", "b", "")), None);
    }

    #[test]
    fn resposta_fora_da_lista_e_recusada() {
        assert_eq!(da_resposta(r#"{"categoria":"jazz","genero":"Bebop"}"#), Some(Achado::novo("jazz", "Bebop", "ia")));
        assert_eq!(da_resposta(r#"{"categoria":"apagar tudo"}"#), None);
        assert_eq!(da_resposta("não sei"), None);
        assert_eq!(da_resposta(&format!(r#"{{"categoria":"outro","genero":"{}"}}"#, "a".repeat(90))).unwrap().genero.len(), 30);
    }

    #[test]
    #[ignore = "usa a internet"]
    fn catalogo_de_verdade() {
        b4_windows::inicia_com();
        assert_eq!(pelo_catalogo(&t("Back In Black", "AC/DC", "")).unwrap().categoria, "rock");
        assert_eq!(pelo_catalogo(&t("Evidências", "Chitãozinho & Xororó", "")).unwrap().categoria, "brasileira");
        assert_eq!(pelo_catalogo(&t("zzqx nada disso", "ninguém", "")), None);
    }
}
