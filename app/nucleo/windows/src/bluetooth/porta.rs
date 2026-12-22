use b4_protocolo::Canal;
use windows::core::{GUID, HSTRING, PWSTR};
use windows::Win32::Networking::WinSock::*;

const NS_BTH: u32 = 16;

pub(super) fn endereco_escrito(e: u64) -> String {
    let b = e.to_be_bytes();
    format!("({:02X}:{:02X}:{:02X}:{:02X}:{:02X}:{:02X})", b[2], b[3], b[4], b[5], b[6], b[7])
}

pub fn porta(endereco: u64, canal: Canal) -> Option<u32> {
    super::rfcomm::prepara();
    let servico = GUID::from_u128(canal.uuid());
    let contexto = HSTRING::from(endereco_escrito(endereco));
    unsafe {
        let pedido = WSAQUERYSETW {
            dwSize: size_of::<WSAQUERYSETW>() as u32,
            lpServiceClassId: (&raw const servico).cast_mut(),
            dwNameSpace: NS_BTH,
            lpszContext: PWSTR(contexto.as_ptr().cast_mut()),
            ..Default::default()
        };
        let mut busca = Default::default();
        if WSALookupServiceBeginW(&pedido, LUP_FLUSHCACHE | LUP_RETURN_ADDR, &mut busca) != 0 {
            return None;
        }
        let mut espaco = [0u64; 512];
        let mut cabe = size_of_val(&espaco) as u32;
        let r = espaco.as_mut_ptr().cast::<WSAQUERYSETW>();
        let ok = WSALookupServiceNextW(busca, LUP_RETURN_ADDR, &mut cabe, Some(r)) == 0;
        let achada = (ok && (*r).dwNumberOfCsAddrs > 0 && !(*r).lpcsaBuffer.is_null()).then(|| {
            let a = (*(*r).lpcsaBuffer).RemoteAddr;
            (!a.lpSockaddr.is_null()).then(|| (*a.lpSockaddr.cast::<windows::Win32::Devices::Bluetooth::SOCKADDR_BTH>()).port)
        });
        let _ = WSALookupServiceEnd(busca);
        achada.flatten().filter(|p| (1..=30).contains(p))
    }
}

#[cfg(test)]
mod testes {
    #[test]
    fn escreve_o_endereco() {
        assert_eq!(super::endereco_escrito(0x0102_0304_0506), "(01:02:03:04:05:06)");
    }
}
