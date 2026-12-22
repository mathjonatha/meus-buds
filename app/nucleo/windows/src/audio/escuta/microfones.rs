use super::super::{aparelhos, conexao};
use serde::Serialize;
use windows::Win32::Devices::FunctionDiscovery::PKEY_Device_FriendlyName;
use windows::Win32::Media::Audio::{eAll, eCapture, eConsole, IMMDevice, DEVICE_STATE_ACTIVE};
use windows::Win32::System::Com::STGM_READ;
use windows::core::HSTRING;

#[derive(Debug, Clone, Serialize)]
pub struct Microfone {
    pub id: String,
    pub nome: String,
}

fn nome(d: &IMMDevice) -> Option<String> {
    unsafe { Some(d.OpenPropertyStore(STGM_READ).ok()?.GetValue(&PKEY_Device_FriendlyName).ok()?.to_string()) }
}

fn do_fone(d: &IMMDevice, endereco: u64) -> bool {
    let Some(g) = conexao::grupo(d) else { return false };
    let saidas = || unsafe {
        let l = aparelhos().ok()?.EnumAudioEndpoints(eAll, DEVICE_STATE_ACTIVE).ok()?;
        Some((0..l.GetCount().ok()?).filter_map(|i| l.Item(i).ok()).collect::<Vec<_>>())
    };
    saidas().unwrap_or_default().iter().any(|o| {
        conexao::grupo(o) == Some(g) && conexao::filtro(o).is_some_and(|f| conexao::e_do_fone(&f, endereco))
    })
}

pub fn microfones(endereco: u64) -> Vec<Microfone> {
    let lista = || unsafe {
        let l = aparelhos().ok()?.EnumAudioEndpoints(eCapture, DEVICE_STATE_ACTIVE).ok()?;
        Some((0..l.GetCount().ok()?).filter_map(|i| l.Item(i).ok()).collect::<Vec<_>>())
    };
    lista()
        .unwrap_or_default()
        .iter()
        .filter(|d| !do_fone(d, endereco))
        .filter_map(|d| Some(Microfone { id: unsafe { d.GetId().ok()?.to_string().ok()? }, nome: nome(d)? }))
        .collect()
}

pub(super) fn acha(id: &str, endereco: u64) -> Option<IMMDevice> {
    let ap = aparelhos().ok()?;
    let por_id = |id: &str| unsafe { ap.GetDevice(&HSTRING::from(id)).ok() };
    if !id.is_empty() {
        return por_id(id);
    }
    let padrao = unsafe { ap.GetDefaultAudioEndpoint(eCapture, eConsole).ok() };
    padrao.filter(|d| !do_fone(d, endereco)).or_else(|| por_id(&microfones(endereco).first()?.id))
}
