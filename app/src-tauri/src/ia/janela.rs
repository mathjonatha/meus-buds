use b4_windows::sistema::Frente;
use serde::Serialize;

#[derive(Debug, Clone, PartialEq, Default, Serialize)]
pub struct EmUso {
    pub programa: String,
    pub site: Option<&'static str>,
    pub jogo: bool,
}

const LOJAS: [&str; 10] = ["\\steamapps\\common\\", "\\epic games\\", "\\xboxgames\\", "\\gog galaxy\\games\\", "\\gog games\\", "\\riot games\\", "\\ubisoft game launcher\\games\\", "\\ea games\\", "\\battle.net\\games\\", "\\rockstar games\\"];
const NAO_SAO_JOGOS: [&str; 9] = ["epicgameslauncher.exe", "riotclientservices.exe", "riotclientux.exe", "launcher.exe", "wallpaper32.exe", "wallpaper64.exe", "wallpaperservice32.exe", "eadesktop.exe", "rockstarservice.exe"];
const NAVEGADORES: [&str; 8] = ["chrome.exe", "msedge.exe", "firefox.exe", "brave.exe", "opera.exe", "vivaldi.exe", "arc.exe", "zen.exe"];
const SITES: [(&str, &str, Option<&str>); 17] = [
    ("youtube music", "YouTube Music", None),
    ("youtube", "YouTube", None),
    ("netflix", "Netflix", Some("filme")),
    ("prime video", "Prime Video", Some("filme")),
    ("disney+", "Disney+", Some("filme")),
    ("globoplay", "Globoplay", Some("filme")),
    ("crunchyroll", "Crunchyroll", Some("filme")),
    ("hbo max", "HBO Max", Some("filme")),
    ("apple tv", "Apple TV", Some("filme")),
    ("twitch", "Twitch", Some("voz")),
    ("spotify", "Spotify", None),
    ("deezer", "Deezer", None),
    ("soundcloud", "SoundCloud", None),
    ("udemy", "Udemy", Some("voz")),
    ("coursera", "Coursera", Some("voz")),
    ("hotmart", "Hotmart", Some("voz")),
    ("google meet", "Google Meet", None),
];

fn site(titulo: &str) -> Option<&'static (&'static str, &'static str, Option<&'static str>)> {
    let t = titulo.to_lowercase().replace('\u{a0}', " ");
    let partes: Vec<&str> = t.split(" - ").flat_map(|p| p.split(" | ")).map(str::trim).collect();
    SITES.iter().find(|(s, _, _)| partes.iter().any(|p| p == s || p.starts_with(&format!("{s}:")) || p.ends_with(&format!(") {s}"))))
}

pub fn le(f: &Frente, tela_cheia: bool) -> EmUso {
    let caminho = f.caminho.to_lowercase();
    let de_loja = LOJAS.iter().any(|l| caminho.contains(l)) && !NAO_SAO_JOGOS.contains(&f.exe.as_str());
    let navegador = NAVEGADORES.contains(&f.exe.as_str());
    EmUso { programa: f.exe.clone(), site: navegador.then(|| site(&f.titulo)).flatten().map(|s| s.1), jogo: de_loja || tela_cheia && !navegador }
}

pub fn do_site(nome: &str) -> Option<&'static str> {
    SITES.iter().find(|s| s.1 == nome)?.2
}

#[cfg(test)]
mod testes {
    use super::*;

    fn em(exe: &str, caminho: &str, titulo: &str) -> EmUso {
        le(&Frente { exe: exe.into(), caminho: caminho.into(), titulo: titulo.into() }, false)
    }

    #[test]
    fn jogo_pela_pasta_da_loja_e_nao_o_iniciador() {
        assert!(em("cs2.exe", r"D:\SteamLibrary\steamapps\common\Counter-Strike\cs2.exe", "").jogo);
        assert!(em("jogo.exe", r"C:\XboxGames\X\Content\jogo.exe", "").jogo);
        assert!(!em("wallpaper64.exe", r"C:\Steam\steamapps\common\wallpaper_engine\wallpaper64.exe", "").jogo);
        assert!(!em("steam.exe", r"C:\Program Files (x86)\Steam\steam.exe", "Steam").jogo);
        let f = Frente { exe: "chrome.exe".into(), ..Default::default() };
        assert!(!le(&f, true).jogo && le(&Frente { exe: "x.exe".into(), ..f }, true).jogo);
    }

    #[test]
    fn site_so_pelo_nome_dele_e_so_no_navegador() {
        let s = |t: &str| em("chrome.exe", "", t).site;
        assert_eq!(s("(3) Aula de violão - YouTube - Google Chrome"), Some("YouTube"));
        assert_eq!(s("Rádio - YouTube Music - Google Chrome"), Some("YouTube Music"));
        assert_eq!(s("Netflix - Google Chrome"), Some("Netflix"));
        assert_eq!(s("Prime Video: Filme - Google Chrome"), Some("Prime Video"));
        assert_eq!(s("Sua conta do Netflix venceu - Gmail - Google Chrome"), None, "assunto de e-mail");
        assert_eq!(em("winword.exe", "", "Texto - YouTube").site, None);
        assert_eq!((do_site("Netflix"), do_site("YouTube")), (Some("filme"), None));
    }
}
