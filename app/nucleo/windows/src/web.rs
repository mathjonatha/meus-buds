use windows::core::{Result, HSTRING};
use windows::Foundation::Uri;
use windows::Storage::Streams::UnicodeEncoding;
use windows::Web::Http::{HttpClient, HttpStringContent};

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

pub fn envia_json(endereco: &str, corpo: &str) -> Option<String> {
    let f = || -> Result<Option<String>> {
        let c = HttpStringContent::CreateFromStringWithEncodingAndMediaType(&HSTRING::from(corpo), UnicodeEncoding::Utf8, &HSTRING::from("application/json"))?;
        let r = cliente()?.PostAsync(&uri(endereco)?, &c)?.get()?;
        if !r.IsSuccessStatusCode()? {
            return Ok(None);
        }
        Ok(Some(r.Content()?.ReadAsStringAsync()?.get()?.to_string()))
    };
    f().ok().flatten()
}

#[cfg(test)]
mod testes {
    #[test]
    fn endereco_sem_sinal_solto() {
        assert_eq!(super::parte("AC/DC & Você"), "AC%2FDC%20%26%20Voc%C3%AA");
    }
}
