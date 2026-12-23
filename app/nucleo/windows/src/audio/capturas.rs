use super::aparelhos;
use crate::sistema::exe_do_processo;
use std::collections::BTreeSet;
use windows::core::{Interface, Result};
use windows::Win32::Media::Audio::{eCapture, AudioSessionStateActive, IAudioSessionControl2, IAudioSessionManager2, DEVICE_STATE_ACTIVE};
use windows::Win32::System::Com::CLSCTX_ALL;

pub fn usando_o_microfone() -> Vec<String> {
    let mut processos = BTreeSet::new();
    let _ = junta(&mut processos);
    processos.remove(&0);
    processos.remove(&std::process::id());
    let nomes: BTreeSet<String> = processos.into_iter().filter_map(exe_do_processo).collect();
    nomes.into_iter().collect()
}

fn junta(processos: &mut BTreeSet<u32>) -> Result<()> {
    unsafe {
        let l = aparelhos()?.EnumAudioEndpoints(eCapture, DEVICE_STATE_ACTIVE)?;
        for d in (0..l.GetCount()?).filter_map(|i| l.Item(i).ok()) {
            let Ok(sessoes) = d.Activate::<IAudioSessionManager2>(CLSCTX_ALL, None).and_then(|g| g.GetSessionEnumerator()) else { continue };
            for s in (0..sessoes.GetCount().unwrap_or(0)).filter_map(|i| sessoes.GetSession(i).ok()) {
                if s.GetState().is_ok_and(|e| e == AudioSessionStateActive) {
                    processos.extend(s.cast::<IAudioSessionControl2>().and_then(|s| s.GetProcessId()).ok());
                }
            }
        }
    }
    Ok(())
}
