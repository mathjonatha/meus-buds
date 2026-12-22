use crate::largo;
use std::sync::Mutex;
use windows::core::{Interface, Result, HSTRING, PCWSTR};
use windows::Data::Xml::Dom::XmlDocument;
use windows::Foundation::TypedEventHandler;
use windows::Win32::System::Registry::*;
use windows::Win32::UI::Shell::SetCurrentProcessExplicitAppUserModelID;
use windows::UI::Notifications::{ToastActivatedEventArgs, ToastNotification, ToastNotificationManager};

pub struct Aviso<'a> {
    pub titulo: &'a str,
    pub texto: &'a str,
    pub marca: &'a str,
    pub botoes: &'a [(&'a str, &'a str)],
    pub silencioso: bool,
}

pub fn registra_app(id: &str, nome: &str, icone: Option<&str>) {
    unsafe {
        let _ = SetCurrentProcessExplicitAppUserModelID(&HSTRING::from(id));
        let chave = largo(&format!("Software\\Classes\\AppUserModelId\\{id}"));
        let grava = |n: PCWSTR, v: &str| {
            let v = largo(v);
            let _ = RegSetKeyValueW(HKEY_CURRENT_USER, PCWSTR(chave.as_ptr()), n, REG_SZ.0, Some(v.as_ptr().cast()), (v.len() * 2) as u32);
        };
        grava(windows::core::w!("DisplayName"), nome);
        if let Some(i) = icone {
            grava(windows::core::w!("IconUri"), i);
        }
    }
}

fn xml(s: &str) -> String {
    s.replace('&', "&amp;").replace('<', "&lt;").replace('>', "&gt;").replace('"', "&quot;")
}

pub fn mostra_aviso(id: &str, a: &Aviso, ao_clicar: impl Fn(String) + Send + 'static) -> Result<()> {
    let botoes: String = a.botoes.iter().map(|(k, t)| format!(r#"<action content="{}" arguments="{}"/>"#, xml(t), xml(k))).collect();
    let som = if a.silencioso { r#"<audio silent="true"/>"# } else { "" };
    let d = XmlDocument::new()?;
    d.LoadXml(&HSTRING::from(format!(
        r#"<toast><visual><binding template="ToastGeneric"><text>{}</text><text>{}</text></binding></visual>{som}<actions>{botoes}</actions></toast>"#,
        xml(a.titulo),
        xml(a.texto)
    )))?;
    let n = ToastNotification::CreateToastNotification(&d)?;
    n.SetTag(&HSTRING::from(a.marca))?;
    let f = Mutex::new(ao_clicar);
    n.Activated(&TypedEventHandler::new(move |_, e: windows::core::Ref<'_, windows::core::IInspectable>| {
        let acao = e.as_ref().and_then(|e| e.cast::<ToastActivatedEventArgs>().ok()).and_then(|e| e.Arguments().ok());
        if let Ok(f) = f.lock() {
            f(acao.map(|s| s.to_string()).unwrap_or_default());
        }
        Ok(())
    }))?;
    ToastNotificationManager::CreateToastNotifierWithId(&HSTRING::from(id))?.Show(&n)
}
