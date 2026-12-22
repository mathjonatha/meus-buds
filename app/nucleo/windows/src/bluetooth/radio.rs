use windows::Devices::Radios::{Radio, RadioAccessStatus, RadioKind, RadioState};

fn radio() -> windows::core::Result<Option<Radio>> {
    for r in Radio::GetRadiosAsync()?.get()? {
        if r.Kind()? == RadioKind::Bluetooth {
            return Ok(Some(r));
        }
    }
    Ok(None)
}

pub fn bluetooth_ligado() -> Option<bool> {
    radio().ok().flatten()?.State().ok().map(|s| s == RadioState::On)
}

pub fn liga_bluetooth() -> bool {
    let f = || -> windows::core::Result<bool> {
        let Some(r) = radio()? else { return Ok(false) };
        Ok(r.SetStateAsync(RadioState::On)?.get()? == RadioAccessStatus::Allowed)
    };
    f().unwrap_or(false)
}
