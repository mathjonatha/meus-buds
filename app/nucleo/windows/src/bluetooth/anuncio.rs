use windows::core::Result;
use windows::Devices::Bluetooth::Advertisement::*;
use windows::Foundation::TypedEventHandler;
use windows::Storage::Streams::{DataReader, DataWriter, IBuffer};

const SAMSUNG: u16 = 0x0075;
const TIPO: [u8; 2] = [0x42, 0x09];

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Anuncio {
    pub sinal: i16,
    pub convida: bool,
    pub no_estojo_fechado: bool,
    pub em_uso: bool,
    pub modelo: u16,
    pub dono: u16,
    pub bruto: Vec<u8>,
}

impl Anuncio {
    pub fn le(sinal: i16, d: &[u8]) -> Option<Self> {
        if d.len() < 18 || d[..2] != TIPO {
            return None;
        }
        Some(Self {
            sinal,
            convida: d[15] & 0x80 == 0,
            no_estojo_fechado: d[9] >> 6 == 3,
            em_uso: d[9] >> 6 == 1,
            modelo: u16::from_be_bytes([d[12], d[13]]),
            dono: u16::from_le_bytes([d[16], d[17]]),
            bruto: d.to_vec(),
        })
    }

    pub fn e_buds4_pro(&self) -> bool {
        (359..=361).contains(&self.modelo)
    }
}

fn bytes(b: &IBuffer) -> Result<Vec<u8>> {
    let mut v = vec![0; b.Length()? as usize];
    DataReader::FromBuffer(b)?.ReadBytes(&mut v)?;
    Ok(v)
}

pub struct Escuta(BluetoothLEAdvertisementWatcher);

impl Escuta {
    pub fn inicia(ouviu: impl Fn(Anuncio) + Send + 'static) -> Result<Self> {
        let w = BluetoothLEAdvertisementWatcher::new()?;
        w.SetScanningMode(BluetoothLEScanningMode::Passive)?;
        let e = DataWriter::new()?;
        e.WriteBytes(&TIPO)?;
        let filtro = BluetoothLEManufacturerData::Create(SAMSUNG, &e.DetachBuffer()?)?;
        w.AdvertisementFilter()?.Advertisement()?.ManufacturerData()?.Append(&filtro)?;
        let ouviu = std::sync::Mutex::new(ouviu);
        w.Received(&TypedEventHandler::<_, BluetoothLEAdvertisementReceivedEventArgs>::new(move |_, a| {
            let Some(a) = a.as_ref() else { return Ok(()) };
            for m in a.Advertisement()?.GetManufacturerDataByCompanyId(SAMSUNG)? {
                if let Some(x) = Anuncio::le(a.RawSignalStrengthInDBm()?, &bytes(&m.Data()?)?) {
                    if let Ok(f) = ouviu.lock() {
                        f(x);
                    }
                }
            }
            Ok(())
        }))?;
        w.Start()?;
        Ok(Self(w))
    }

    pub fn ativa(&self) -> bool {
        self.0.Status().is_ok_and(|s| s == BluetoothLEAdvertisementWatcherStatus::Started)
    }
}

impl Drop for Escuta {
    fn drop(&mut self) {
        let _ = self.0.Stop();
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn le_anuncio_real() {
        let d = [0x42, 0x09, 0x81, 0x02, 0x14, 0x15, 0x06, 0x21, 0x01, 0x49, 0x3B, 0x0C, 0x01, 0x67, 0x06, 0xBC, 0x34, 0x12, 0, 0, 0, 0, 0x34, 0];
        let a = Anuncio::le(-73, &d).unwrap();
        assert!(a.e_buds4_pro() && a.em_uso && !a.convida && !a.no_estojo_fechado);
    }

    #[test]
    fn le_convite() {
        let mut d = [0u8; 24];
        d[..2].copy_from_slice(&TIPO);
        d[9] = 0xC0;
        d[15] = 0x3C;
        d[16..18].copy_from_slice(&[0x34, 0x12]);
        let a = Anuncio::le(-50, &d).unwrap();
        assert!(a.convida && a.no_estojo_fechado);
        assert_eq!(a.dono, 0x1234);
        d[15] = 0xBC;
        assert!(!Anuncio::le(-50, &d).unwrap().convida);
        d[0] = 0;
        assert!(Anuncio::le(-50, &d).is_none());
        assert!(Anuncio::le(-50, &[0x42]).is_none());
    }
}
