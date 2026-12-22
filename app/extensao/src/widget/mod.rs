mod cartao;

use crate::acao;
use crate::estado::Estado;
use crate::ligacoes::widgets::*;
use crate::vida::Uso;
use std::collections::BTreeSet;
use std::sync::Mutex;
use windows_core::{implement, Ref, Result, HSTRING};

static NA_TELA: Mutex<BTreeSet<String>> = Mutex::new(BTreeSet::new());

#[implement(IWidgetProvider)]
pub struct Provedor {
    _uso: Uso,
}

impl Provedor {
    pub fn novo() -> Self {
        Self { _uso: Uso::novo() }
    }
}

fn manda(id: &HSTRING, e: &Estado) -> Result<()> {
    let o = WidgetUpdateRequestOptions::CreateInstance(id)?;
    o.SetTemplate(&cartao::monta(e).into())?;
    o.SetData(&"{}".into())?;
    WidgetManager::GetDefault()?.UpdateWidget(&o)
}

pub fn atualiza_todos(e: &Estado) {
    let Ok(l) = NA_TELA.lock().map(|g| g.clone()) else { return };
    for id in l {
        let _ = manda(&id.into(), e);
    }
}

fn marca(id: &HSTRING, visivel: bool) {
    if let Ok(mut g) = NA_TELA.lock() {
        if visivel {
            g.insert(id.to_string());
        } else {
            g.remove(&id.to_string());
        }
    }
}

impl IWidgetProvider_Impl for Provedor_Impl {
    fn CreateWidget(&self, c: Ref<WidgetContext>) -> Result<()> {
        let id = c.ok()?.Id()?;
        marca(&id, true);
        manda(&id, &Estado::le())
    }

    fn DeleteWidget(&self, id: &HSTRING, _: &HSTRING) -> Result<()> {
        marca(id, false);
        Ok(())
    }

    fn OnActionInvoked(&self, a: Ref<WidgetActionInvokedArgs>) -> Result<()> {
        acao::pede(&a.ok()?.Verb()?.to_string());
        Ok(())
    }

    fn OnWidgetContextChanged(&self, a: Ref<WidgetContextChangedArgs>) -> Result<()> {
        manda(&a.ok()?.WidgetContext()?.Id()?, &Estado::le())
    }

    fn Activate(&self, c: Ref<WidgetContext>) -> Result<()> {
        let id = c.ok()?.Id()?;
        marca(&id, true);
        manda(&id, &Estado::le())
    }

    fn Deactivate(&self, id: &HSTRING) -> Result<()> {
        marca(id, false);
        Ok(())
    }
}
