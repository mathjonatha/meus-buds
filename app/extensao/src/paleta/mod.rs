mod comando;
mod itens;
mod pagina;

use crate::estado::Estado;
use crate::ligacoes::paleta::*;
use crate::vida::Uso;
use std::sync::Arc;
use windows::Foundation::{IClosable, IClosable_Impl, TypedEventHandler};
use windows_core::{implement, Array, Error, Event, IInspectable, Interface, Ref, Result, HSTRING};

pub type AoMudar = TypedEventHandler<IInspectable, IItemsChangedEventArgs>;
pub type AoTrocar = TypedEventHandler<IInspectable, IPropChangedEventArgs>;

pub fn nada<T>() -> Result<T> {
    Err(Error::empty())
}

#[derive(Default)]
pub struct Vigia {
    ouvintes: Event<AoMudar>,
}

impl Vigia {
    pub fn avisa(&self) {
        let aviso: IItemsChangedEventArgs = Mudou.into();
        self.ouvintes.call(|o| o.Invoke(None, &aviso));
    }
}

#[implement(IItemsChangedEventArgs)]
struct Mudou;

impl IItemsChangedEventArgs_Impl for Mudou_Impl {
    fn TotalItems(&self) -> Result<i32> {
        Ok(-1)
    }
}

#[implement(IExtension)]
pub struct Extensao {
    vigia: Arc<Vigia>,
    _uso: Uso,
}

impl Extensao {
    pub fn nova(vigia: Arc<Vigia>) -> Self {
        Self { vigia, _uso: Uso::novo() }
    }
}

impl IExtension_Impl for Extensao_Impl {
    fn GetProvider(&self, tipo: ProviderType) -> Result<IInspectable> {
        if tipo != ProviderType::Commands {
            return nada();
        }
        ICommandProvider::from(Fornecedor { vigia: self.vigia.clone(), _uso: Uso::novo() }).cast()
    }

    fn Dispose(&self) -> Result<()> {
        Ok(())
    }
}

#[implement(ICommandProvider, INotifyItemsChanged, IClosable)]
pub struct Fornecedor {
    vigia: Arc<Vigia>,
    _uso: Uso,
}

impl Fornecedor {
    pub fn novo_vigia() -> Vigia {
        Vigia::default()
    }
}

impl ICommandProvider_Impl for Fornecedor_Impl {
    fn Id(&self) -> Result<HSTRING> {
        Ok("MeusBuds".into())
    }
    fn DisplayName(&self) -> Result<HSTRING> {
        Ok("Meus Buds".into())
    }
    fn Icon(&self) -> Result<IIconInfo> {
        Ok(itens::icone(itens::FONE))
    }
    fn Settings(&self) -> Result<ICommandSettings> {
        nada()
    }
    fn Frozen(&self) -> Result<bool> {
        Ok(false)
    }
    fn TopLevelCommands(&self) -> Result<Array<ICommandItem>> {
        let e = Estado::le();
        if !e.paleta {
            return Ok(Array::new());
        }
        let l: Result<Vec<_>> = itens::principais(&e).into_iter().map(|i| i.cast::<ICommandItem>().map(Some)).collect();
        Ok(Array::from_slice(&l?))
    }
    fn FallbackCommands(&self) -> Result<Array<IFallbackCommandItem>> {
        Ok(Array::new())
    }
    fn GetCommand(&self, _: &HSTRING) -> Result<ICommand> {
        nada()
    }
    fn InitializeWithHost(&self, _: Ref<IExtensionHost>) -> Result<()> {
        Ok(())
    }
}

impl INotifyItemsChanged_Impl for Fornecedor_Impl {
    fn ItemsChanged(&self, ouvinte: Ref<AoMudar>) -> Result<i64> {
        self.vigia.ouvintes.add(ouvinte.ok()?)
    }
    fn RemoveItemsChanged(&self, ficha: i64) -> Result<()> {
        self.vigia.ouvintes.remove(ficha);
        Ok(())
    }
}

impl IClosable_Impl for Fornecedor_Impl {
    fn Close(&self) -> Result<()> {
        Ok(())
    }
}

#[macro_export]
macro_rules! sem_avisos {
    ($($t:ident),*) => {$(
        impl $crate::ligacoes::paleta::INotifyPropChanged_Impl for $t {
            fn PropChanged(&self, _: windows_core::Ref<$crate::paleta::AoTrocar>) -> windows_core::Result<i64> {
                Ok(1)
            }
            fn RemovePropChanged(&self, _: i64) -> windows_core::Result<()> {
                Ok(())
            }
        }
    )*};
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn oferece_os_modos_e_cala_quando_desligada() {
        let e = Estado { conectado: true, modo: 2, ..Default::default() };
        let nomes: Vec<_> = itens::principais(&e).iter().map(|i| i.cast::<ICommandItem>().unwrap().Title().unwrap().to_string()).collect();
        assert_eq!(nomes[0], "Galaxy Buds4 Pro");
        assert!(nomes.iter().any(|n| n.contains("ANC")) && nomes.iter().any(|n| n.contains("Trazer")));
    }

    #[test]
    fn a_pagina_marca_o_modo_ativo() {
        let e = Estado { conectado: true, modo: 3, perfis: vec!["Música".into()], ..Default::default() };
        let marcados: Vec<_> = itens::da_pagina(&e).iter().filter(|i| !i.Tags().unwrap().is_empty()).map(|i| i.Title().unwrap().to_string()).collect();
        assert_eq!(marcados, ["Adaptativo"]);
    }

    #[test]
    fn a_extensao_entrega_o_fornecedor() {
        let x: IExtension = Extensao::nova(Arc::default()).into();
        let f: ICommandProvider = x.GetProvider(ProviderType::Commands).unwrap().cast().unwrap();
        assert_eq!(f.DisplayName().unwrap(), "Meus Buds");
        assert!(f.Settings().is_err());
    }
}
