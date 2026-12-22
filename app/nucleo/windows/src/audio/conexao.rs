use super::aparelhos;
use std::collections::HashSet;
use windows::core::{Interface, Result, GUID, HSTRING};
use windows::Win32::Devices::FunctionDiscovery::PKEY_Device_ContainerId;
use windows::Win32::Media::Audio::*;
use windows::Win32::Media::KernelStreaming::{IKsControl, KSIDENTIFIER, KSIDENTIFIER_0, KSIDENTIFIER_0_0};
use windows::Win32::System::Com::{CLSCTX_ALL, STGM_READ};
use windows::Win32::System::Variant::VT_CLSID;

const BT_AUDIO: GUID = GUID::from_u128(0x7FA06C40_B8F6_4C7E_8556_E8C33A12E54D);
const RECONECTAR: u32 = 0;
const DESCONECTAR: u32 = 1;
const LER: u32 = 1;

pub fn conecta(endereco: u64) -> bool {
    pede(endereco, RECONECTAR).unwrap_or(0) > 0
}
pub fn desconecta(endereco: u64) -> bool {
    pede(endereco, DESCONECTAR).unwrap_or(0) > 0
}

pub(super) fn grupo(d: &IMMDevice) -> Option<GUID> {
    unsafe {
        let v = d.OpenPropertyStore(STGM_READ).ok()?.GetValue(&PKEY_Device_ContainerId).ok()?;
        let i = &v.Anonymous.Anonymous;
        (i.vt == VT_CLSID && !i.Anonymous.puuid.is_null()).then(|| *i.Anonymous.puuid)
    }
}

pub(super) fn filtro(d: &IMMDevice) -> Option<String> {
    unsafe {
        let t: IDeviceTopology = d.Activate(CLSCTX_ALL, None).ok()?;
        t.GetConnector(0).ok()?.GetDeviceIdConnectedTo().ok()?.to_string().ok()
    }
}

pub(super) fn e_do_fone(filtro: &str, endereco: u64) -> bool {
    filtro.to_ascii_lowercase().contains(&format!("{endereco:012x}"))
}

fn pede(endereco: u64, acao: u32) -> Result<usize> {
    unsafe {
        let ap = aparelhos()?;
        let l = ap.EnumAudioEndpoints(eAll, DEVICE_STATE(DEVICE_STATEMASK_ALL))?;
        let todos: Vec<_> = (0..l.GetCount()?)
            .filter_map(|i| l.Item(i).ok())
            .filter_map(|d| Some((filtro(&d)?, grupo(&d))))
            .collect();
        let g = todos.iter().find(|(f, g)| g.is_some() && e_do_fone(f, endereco)).and_then(|(_, g)| *g);
        let mut feitos = HashSet::new();
        let mut aceitos = 0;
        for (f, gr) in &todos {
            if !(e_do_fone(f, endereco) || (g.is_some() && *gr == g)) || !feitos.insert(f.to_lowercase()) {
                continue;
            }
            let Ok(d) = ap.GetDevice(&HSTRING::from(f.as_str())) else { continue };
            let Ok(ks) = d.Activate::<IKsControl>(CLSCTX_ALL, None) else { continue };
            let p = KSIDENTIFIER { Anonymous: KSIDENTIFIER_0 { Anonymous: KSIDENTIFIER_0_0 { Set: BT_AUDIO, Id: acao, Flags: LER } } };
            let mut n = 0;
            let hr = (ks.vtable().KsProperty)(ks.as_raw(), &p, size_of::<KSIDENTIFIER>() as u32, std::ptr::null_mut(), 0, &mut n);
            if hr.is_ok() {
                aceitos += 1;
            }
        }
        Ok(aceitos)
    }
}
