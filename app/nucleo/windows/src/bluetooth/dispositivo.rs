use windows::Win32::Devices::Bluetooth::*;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Fone {
    pub nome: String,
    pub endereco: u64,
    pub conectado: bool,
}

fn ficha() -> BLUETOOTH_DEVICE_INFO {
    BLUETOOTH_DEVICE_INFO { dwSize: size_of::<BLUETOOTH_DEVICE_INFO>() as u32, ..Default::default() }
}

fn para_fone(f: &BLUETOOTH_DEVICE_INFO) -> Fone {
    let fim = f.szName.iter().position(|&c| c == 0).unwrap_or(f.szName.len());
    Fone {
        nome: String::from_utf16_lossy(&f.szName[..fim]),
        endereco: unsafe { f.Address.Anonymous.ullLong },
        conectado: f.fConnected.as_bool(),
    }
}

fn pareados() -> Vec<Fone> {
    let busca = BLUETOOTH_DEVICE_SEARCH_PARAMS {
        dwSize: size_of::<BLUETOOTH_DEVICE_SEARCH_PARAMS>() as u32,
        fReturnAuthenticated: true.into(),
        fReturnRemembered: true.into(),
        fReturnConnected: true.into(),
        ..Default::default()
    };
    let mut lista = Vec::new();
    unsafe {
        let mut f = ficha();
        let Ok(h) = BluetoothFindFirstDevice(&busca, &mut f) else { return lista };
        loop {
            lista.push(para_fone(&f));
            f = ficha();
            if BluetoothFindNextDevice(h, &mut f).is_err() {
                break;
            }
        }
        let _ = BluetoothFindDeviceClose(h);
    }
    lista
}

pub fn procura_fone(lembrado: Option<u64>) -> Option<Fone> {
    let mut l = pareados();
    l.retain(|f| Some(f.endereco) == lembrado || f.nome.to_lowercase().contains("buds4 pro"));
    l.sort_by_key(|f| (!f.conectado, Some(f.endereco) != lembrado));
    l.into_iter().next()
}

pub fn conectado(endereco: u64) -> bool {
    let mut f = ficha();
    f.Address.Anonymous.ullLong = endereco;
    unsafe { BluetoothGetDeviceInfo(None, &mut f) == 0 && f.fConnected.as_bool() }
}
