use crate::Nucleo;
use serde_json::{json, Value};
use std::cell::RefCell;

thread_local! {
    static NUCLEO: RefCell<Nucleo> = RefCell::default();
    static CAIXA: RefCell<Vec<u8>> = const { RefCell::new(Vec::new()) };
}

#[no_mangle]
pub extern "C" fn reserva(n: usize) -> *mut u8 {
    CAIXA.with_borrow_mut(|c| {
        c.clear();
        c.resize(n, 0);
        c.as_mut_ptr()
    })
}

#[no_mangle]
pub extern "C" fn atende() -> usize {
    let pedido = CAIXA.with_borrow(|c| serde_json::from_slice::<Value>(c));
    let r = match pedido {
        Ok(p) => NUCLEO.with_borrow_mut(|n| n.atende(&p)),
        Err(e) => Err(e.to_string()),
    };
    let v = r.map_or_else(|erro| json!({ "erro": erro }), |ok| json!({ "ok": ok }));
    CAIXA.with_borrow_mut(|c| {
        *c = serde_json::to_vec(&v).unwrap_or_default();
        c.len()
    })
}

#[no_mangle]
pub extern "C" fn resposta() -> *const u8 {
    CAIXA.with_borrow(Vec::as_ptr)
}
