use crate::audio::Trecho;
use serde::Serialize;
use std::sync::atomic::{AtomicBool, Ordering::Relaxed};
use std::time::Duration;
use windows::core::{w, Result, HSTRING};
use windows::Foundation::TimeSpan;
use windows::Globalization::Language;
use windows::Media::SpeechRecognition::{SpeechRecognitionResultStatus as Fim, SpeechRecognitionScenario, SpeechRecognitionTopicConstraint, SpeechRecognizer};
use windows::Media::SpeechSynthesis::SpeechSynthesizer;
use windows::Storage::Streams::{DataReader, InputStreamOptions};
use windows::Win32::System::Registry::{RegGetValueW, HKEY_CURRENT_USER, RRF_RT_REG_DWORD};
use windows_future::AsyncStatus;

const SEM_CONSENTIMENTO: i32 = 0x8004_5509_u32 as i32;
const SEM_PERMISSAO: i32 = 0x8007_0005_u32 as i32;
const SEGUNDO: i64 = 10_000_000;

#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct Voz {
    pub id: String,
    pub nome: String,
    pub lingua: String,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum Ouvido {
    Frase(String),
    Silencio,
    Parado,
    SemConsentimento,
    SemMicrofone,
    SemIdioma,
    Falhou(i32),
}

fn mesma(lingua: &str, curta: &str) -> bool {
    lingua.split('-').next().is_some_and(|l| l.eq_ignore_ascii_case(curta))
}

pub fn fala_online() -> bool {
    let (mut v, mut n) = (0u32, 4u32);
    unsafe {
        RegGetValueW(
            HKEY_CURRENT_USER,
            w!("Software\\Microsoft\\Speech_OneCore\\Settings\\OnlineSpeechPrivacy"),
            w!("HasAccepted"),
            RRF_RT_REG_DWORD,
            None,
            Some((&raw mut v).cast()),
            Some(&mut n),
        )
        .is_ok()
            && v == 1
    }
}

pub fn vozes() -> Vec<Voz> {
    let l = || -> Result<Vec<Voz>> {
        SpeechSynthesizer::AllVoices()?
            .into_iter()
            .map(|v| Ok(Voz { id: v.Id()?.to_string(), nome: v.DisplayName()?.to_string(), lingua: v.Language()?.to_string() }))
            .collect()
    };
    l().unwrap_or_default()
}

pub fn linguas_que_ouve() -> Vec<String> {
    let l = || -> Result<Vec<String>> { SpeechRecognizer::SupportedTopicLanguages()?.into_iter().map(|l| Ok(l.LanguageTag()?.to_string())).collect() };
    l().unwrap_or_default()
}

pub fn fala(texto: &str, lingua: &str, voz: &str) -> Option<Trecho> {
    let f = || -> Result<Vec<u8>> {
        let s = SpeechSynthesizer::new()?;
        let todas: Vec<_> = SpeechSynthesizer::AllVoices()?.into_iter().collect();
        let da_lingua = |v: &&_| -> bool {
            let v: &windows::Media::SpeechSynthesis::VoiceInformation = v;
            v.Language().is_ok_and(|l| mesma(&l.to_string(), lingua))
        };
        let escolhida = todas.iter().filter(da_lingua).find(|v| v.Id().is_ok_and(|i| i == voz)).or_else(|| todas.iter().find(da_lingua));
        if let Some(v) = escolhida {
            s.SetVoice(v)?;
        }
        let fluxo = s.SynthesizeTextToStreamAsync(&HSTRING::from(texto))?.get()?;
        let n = fluxo.Size()? as u32;
        let le = DataReader::CreateDataReader(&fluxo.GetInputStreamAt(0)?)?;
        le.SetInputStreamOptions(InputStreamOptions::None)?;
        le.LoadAsync(n)?.get()?;
        let mut b = vec![0; n as usize];
        le.ReadBytes(&mut b)?;
        Ok(b)
    };
    Trecho::do_wav(&f().ok()?)
}

pub fn ouve(lingua: &str, espera: Duration, para: &AtomicBool) -> Ouvido {
    match escuta(lingua, espera, para) {
        Ok(o) => o,
        Err(e) => match e.code().0 {
            SEM_CONSENTIMENTO => Ouvido::SemConsentimento,
            SEM_PERMISSAO => Ouvido::SemMicrofone,
            n => Ouvido::Falhou(n),
        },
    }
}

fn escuta(lingua: &str, espera: Duration, para: &AtomicBool) -> Result<Ouvido> {
    let Some(etiqueta) = linguas_que_ouve().into_iter().find(|l| mesma(l, lingua)) else { return Ok(Ouvido::SemIdioma) };
    let r = SpeechRecognizer::Create(&Language::CreateLanguage(&HSTRING::from(etiqueta))?)?;
    r.Constraints()?.Append(&SpeechRecognitionTopicConstraint::Create(SpeechRecognitionScenario::Dictation, &HSTRING::from("conversa"))?)?;
    let t = r.Timeouts()?;
    t.SetInitialSilenceTimeout(TimeSpan { Duration: espera.as_secs() as i64 * SEGUNDO })?;
    t.SetEndSilenceTimeout(TimeSpan { Duration: SEGUNDO * 12 / 10 })?;
    r.CompileConstraintsAsync()?.get()?;
    let op = r.RecognizeAsync()?;
    while op.Status()? == AsyncStatus::Started {
        if para.load(Relaxed) {
            let _ = op.Cancel();
            return Ok(Ouvido::Parado);
        }
        std::thread::sleep(Duration::from_millis(40));
    }
    let x = op.GetResults()?;
    let texto = x.Text()?.to_string();
    Ok(match x.Status()? {
        Fim::Success if !texto.trim().is_empty() => Ouvido::Frase(texto.trim().into()),
        Fim::Success | Fim::TimeoutExceeded | Fim::UserCanceled | Fim::PauseLimitExceeded => Ouvido::Silencio,
        Fim::MicrophoneUnavailable | Fim::AudioQualityFailure => Ouvido::SemMicrofone,
        Fim::TopicLanguageNotSupported | Fim::GrammarLanguageMismatch => Ouvido::SemIdioma,
        n => Ouvido::Falhou(n.0),
    })
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn o_windows_fala_em_trecho_que_da_para_tocar() {
        crate::inicia_com();
        if vozes().is_empty() {
            return;
        }
        let t = fala("Terminei a tarefa.", "pt", "").unwrap();
        assert!(t.dura() > Duration::from_millis(500) && t.dura() < Duration::from_secs(6), "{:?}", t.dura());
    }

    #[test]
    fn sem_a_fala_online_diz_o_que_falta_e_nao_escuta() {
        crate::inicia_com();
        if fala_online() || !linguas_que_ouve().iter().any(|l| mesma(l, "pt")) {
            return;
        }
        assert_eq!(ouve("pt", Duration::from_secs(1), &AtomicBool::new(false)), Ouvido::SemConsentimento);
        assert_eq!(ouve("xx", Duration::from_secs(1), &AtomicBool::new(false)), Ouvido::SemIdioma);
    }
}
