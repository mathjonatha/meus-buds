use super::{itens, nada, AoMudar};
use crate::estado::Estado;
use crate::ligacoes::paleta::*;
use windows_core::{implement, Array, Ref, Result, HSTRING};

#[implement(IListPage, IPage, ICommand, INotifyItemsChanged, INotifyPropChanged)]
pub struct Pagina;

impl Pagina {
    pub fn nova() -> Self {
        Self
    }
}

crate::sem_avisos!(Pagina_Impl);

impl ICommand_Impl for Pagina_Impl {
    fn Name(&self) -> Result<HSTRING> {
        Ok(b4_idioma::tr("Abrir").into())
    }
    fn Id(&self) -> Result<HSTRING> {
        Ok("meusbuds.pagina".into())
    }
    fn Icon(&self) -> Result<IIconInfo> {
        Ok(itens::icone(itens::FONE))
    }
}

impl IPage_Impl for Pagina_Impl {
    fn Title(&self) -> Result<HSTRING> {
        Ok("Galaxy Buds4 Pro".into())
    }
    fn IsLoading(&self) -> Result<bool> {
        Ok(false)
    }
    fn AccentColor(&self) -> Result<OptionalColor> {
        Ok(OptionalColor::default())
    }
}

impl INotifyItemsChanged_Impl for Pagina_Impl {
    fn ItemsChanged(&self, _: Ref<AoMudar>) -> Result<i64> {
        Ok(1)
    }
    fn RemoveItemsChanged(&self, _: i64) -> Result<()> {
        Ok(())
    }
}

impl IListPage_Impl for Pagina_Impl {
    fn SearchText(&self) -> Result<HSTRING> {
        Ok(HSTRING::new())
    }
    fn PlaceholderText(&self) -> Result<HSTRING> {
        Ok(b4_idioma::tr("O que fazer com os fones?").into())
    }
    fn ShowDetails(&self) -> Result<bool> {
        Ok(false)
    }
    fn Filters(&self) -> Result<IFilters> {
        nada()
    }
    fn GridProperties(&self) -> Result<IGridProperties> {
        nada()
    }
    fn HasMoreItems(&self) -> Result<bool> {
        Ok(false)
    }
    fn EmptyContent(&self) -> Result<ICommandItem> {
        nada()
    }
    fn GetItems(&self) -> Result<Array<IListItem>> {
        Ok(Array::from_slice(&itens::da_pagina(&Estado::le()).into_iter().map(Some).collect::<Vec<_>>()))
    }
    fn LoadMore(&self) -> Result<()> {
        Ok(())
    }
}
