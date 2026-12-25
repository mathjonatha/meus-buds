use windows::core::{Result, HSTRING};
use windows::Foundation::Uri;
use windows::Web::Http::HttpClient;

fn cliente() -> Result<HttpClient> {
    let c = HttpClient::new()?;
    c.DefaultRequestHeaders()?.UserAgent()?.TryParseAdd(&HSTRING::from("MeusBuds"))?;
    Ok(c)
}

fn uri(endereco: &str) -> Result<Uri> {
    Uri::CreateUri(&HSTRING::from(endereco))
}

pub fn parte(texto: &str) -> String {
    texto.bytes().fold(String::new(), |mut s, b| {
        match b {
            b'a'..=b'z' | b'A'..=b'Z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => s.push(b as char),
            _ => s.push_str(&format!("%{b:02X}")),
        }
        s
    })
}

pub fn busca(endereco: &str) -> Option<String> {
    let f = || -> Result<String> { Ok(cliente()?.GetStringAsync(&uri(endereco)?)?.get()?.to_string()) };
    f().ok()
}

#[cfg(test)]
mod testes {
    #[test]
    fn endereco_sem_sinal_solto() {
        assert_eq!(super::parte("AC/DC & Você"), "AC%2FDC%20%26%20Voc%C3%AA");
    }
}
