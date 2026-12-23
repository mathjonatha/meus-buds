use super::{itens, nada};
use crate::acao;
use crate::ligacoes::paleta::*;
use windows_core::{implement, IInspectable, Ref, Result, HSTRING};

#[implement(IInvokableCommand, ICommand, INotifyPropChanged)]
pub struct Comando {
    pub nome: &'static str,
    pub acao: String,
    pub icone: &'static str,
}

crate::sem_avisos!(Comando_Impl);

impl ICommand_Impl for Comando_Impl {
    fn Name(&self) -> Result<HSTRING> {
        Ok(self.nome.into())
    }
    fn Id(&self) -> Result<HSTRING> {
        Ok(format!("meusbuds.{}", self.acao).into())
    }
    fn Icon(&self) -> Result<IIconInfo> {
        Ok(itens::icone(self.icone))
    }
}

impl IInvokableCommand_Impl for Comando_Impl {
    fn Invoke(&self, _: Ref<IInspectable>) -> Result<ICommandResult> {
        if self.acao.is_empty() {
            return Ok(Fim(CommandResultKind::KeepOpen, None).into());
        }
        if acao::pede(&self.acao) {
            return Ok(Fim(CommandResultKind::Dismiss, None).into());
        }
        Ok(Fim(CommandResultKind::ShowToast, Some(b4_idioma::tr("Abra o Meus Buds uma vez e tente de novo."))).into())
    }
}

#[implement(ICommandResult)]
struct Fim(CommandResultKind, Option<&'static str>);

impl ICommandResult_Impl for Fim_Impl {
    fn Kind(&self) -> Result<CommandResultKind> {
        Ok(self.0)
    }
    fn Args(&self) -> Result<ICommandResultArgs> {
        match self.1 {
            Some(texto) => windows_core::Interface::cast(&IToastArgs::from(Recado(texto))),
            None => nada(),
        }
    }
}

#[implement(IToastArgs, ICommandResultArgs)]
struct Recado(&'static str);

impl ICommandResultArgs_Impl for Recado_Impl {}
impl IToastArgs_Impl for Recado_Impl {
    fn Message(&self) -> Result<HSTRING> {
        Ok(self.0.into())
    }
    fn Result(&self) -> Result<ICommandResult> {
        Ok(Fim(CommandResultKind::Dismiss, None).into())
    }
}
