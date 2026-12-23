use b4_idioma::{com, tr};
use super::comando::Comando;
use super::{nada, pagina::Pagina};
use crate::estado::{Estado, MODOS};
use crate::ligacoes::paleta::*;
use windows::Storage::Streams::IRandomAccessStreamReference;
use windows_core::{implement, Array, Interface, Result, HSTRING};

pub const FONE: &str = "\u{E7F6}";
const TRAZER: &str = "\u{E702}";
const MICROFONE: &str = "\u{E720}";
const TOCAR: &str = "\u{E768}";
const PROXIMA: &str = "\u{E893}";
const PERFIL: &str = "\u{E77B}";
const BATERIA: &str = "\u{E83F}";
const ABRIR: &str = "\u{E8A7}";
const RUIDO: [&str; 4] = ["\u{E74F}", "\u{E7F6}", "\u{E767}", "\u{E9E9}"];

#[implement(IIconInfo)]
struct Icone(&'static str);

impl IIconInfo_Impl for Icone_Impl {
    fn Light(&self) -> Result<IIconData> {
        Ok(Simbolo(self.0).into())
    }
    fn Dark(&self) -> Result<IIconData> {
        Ok(Simbolo(self.0).into())
    }
}

#[implement(IIconData)]
struct Simbolo(&'static str);

impl IIconData_Impl for Simbolo_Impl {
    fn Icon(&self) -> Result<HSTRING> {
        Ok(self.0.into())
    }
    fn Data(&self) -> Result<IRandomAccessStreamReference> {
        nada()
    }
}

pub fn icone(s: &'static str) -> IIconInfo {
    Icone(s).into()
}

#[implement(ITag)]
struct Marca(&'static str);

impl ITag_Impl for Marca_Impl {
    fn Icon(&self) -> Result<IIconInfo> {
        nada()
    }
    fn Text(&self) -> Result<HSTRING> {
        Ok(self.0.into())
    }
    fn Foreground(&self) -> Result<OptionalColor> {
        Ok(OptionalColor::default())
    }
    fn Background(&self) -> Result<OptionalColor> {
        Ok(OptionalColor::default())
    }
    fn ToolTip(&self) -> Result<HSTRING> {
        Ok(HSTRING::new())
    }
}

#[implement(IListItem, ICommandItem, INotifyPropChanged)]
struct Item {
    comando: ICommand,
    icone: &'static str,
    titulo: String,
    detalhe: String,
    ativo: bool,
    grupo: &'static str,
}

crate::sem_avisos!(Item_Impl);

impl ICommandItem_Impl for Item_Impl {
    fn Command(&self) -> Result<ICommand> {
        Ok(self.comando.clone())
    }
    fn MoreCommands(&self) -> Result<Array<IContextItem>> {
        Ok(Array::new())
    }
    fn Icon(&self) -> Result<IIconInfo> {
        Ok(icone(self.icone))
    }
    fn Title(&self) -> Result<HSTRING> {
        Ok(self.titulo.as_str().into())
    }
    fn Subtitle(&self) -> Result<HSTRING> {
        Ok(self.detalhe.as_str().into())
    }
}

impl IListItem_Impl for Item_Impl {
    fn Tags(&self) -> Result<Array<ITag>> {
        Ok(if self.ativo { Array::from_slice(&[Some(Marca(tr("Ativo")).into())]) } else { Array::new() })
    }
    fn Details(&self) -> Result<IDetails> {
        nada()
    }
    fn Section(&self) -> Result<HSTRING> {
        Ok(self.grupo.into())
    }
    fn TextToSuggest(&self) -> Result<HSTRING> {
        Ok(HSTRING::new())
    }
}

fn item(titulo: &str, detalhe: &str, icone: &'static str, acao: impl Into<String>, grupo: &'static str, ativo: bool) -> IListItem {
    let acao = acao.into();
    let nome = if acao.is_empty() { tr("Ver") } else { tr("Executar") };
    let comando = IInvokableCommand::from(Comando { nome, acao, icone });
    let comando = comando.cast().unwrap_or_else(|_| Pagina::nova().into());
    Item { comando, icone, titulo: titulo.into(), detalhe: detalhe.into(), ativo, grupo }.into()
}

pub fn resumo(e: &Estado) -> String {
    if !e.conectado {
        return tr("Fones desconectados").into();
    }
    let onde = if e.aqui { tr("som neste computador") } else { tr("som em outro aparelho") };
    format!("{}, {onde}. {}", e.nome_do_modo(), e.baterias())
}

pub fn principais(e: &Estado) -> Vec<IListItem> {
    let pagina = Item {
        comando: Pagina::nova().into(),
        icone: FONE,
        titulo: "Galaxy Buds4 Pro".into(),
        detalhe: resumo(e),
        ativo: false,
        grupo: "",
    };
    let mut l: Vec<IListItem> = vec![pagina.into()];
    for (m, nome) in MODOS {
        let titulo = if m == 0 { tr("Fones: desligar controle de ruído").into() } else { com(tr("Fones: {0}"), &[&tr(nome)]) };
        l.push(item(&titulo, "Buds4 Pro", RUIDO[usize::from(m)], format!("modo:{m}"), "", false));
    }
    l.push(item(tr("Fones: Trazer áudio para cá"), "Buds4 Pro", TRAZER, "trazer", "", false));
    l.push(item(tr("Fones: Silenciar microfone"), "Buds4 Pro", MICROFONE, "microfone", "", false));
    l
}

pub fn da_pagina(e: &Estado) -> Vec<IListItem> {
    if !e.conectado {
        return vec![
            item(tr("Conectar os fones"), tr("Tire-os do estojo perto do computador"), TRAZER, "conectar", "", false),
            item(tr("Abrir Meus Buds"), "", ABRIR, "janela", "", false),
        ];
    }
    let mut l = vec![item(&e.baterias(), if e.aqui { tr("Som neste computador") } else { tr("Som em outro aparelho") }, BATERIA, "", tr("Agora"), false)];
    for (m, nome) in MODOS {
        let ativo = m == e.modo;
        l.push(item(tr(nome), if ativo { &e.nivel } else { "" }, RUIDO[usize::from(m)], format!("modo:{m}"), tr("Ruído"), ativo));
    }
    if !e.aqui {
        l.push(item(tr("Trazer áudio para cá"), "", TRAZER, "trazer", tr("Som"), false));
    }
    l.push(item(tr("Tocar ou pausar"), e.tocando.as_deref().unwrap_or(""), TOCAR, "tocar", tr("Som"), false));
    l.push(item(tr("Próxima faixa"), "", PROXIMA, "proxima", tr("Som"), false));
    l.push(item(tr("Silenciar microfone"), tr("Liga e desliga"), MICROFONE, "microfone", tr("Som"), false));
    for p in &e.perfis {
        l.push(item(&com(tr("Perfil {0}"), &[&p]), "", PERFIL, format!("perfil:{p}"), tr("Perfis"), e.perfil.as_ref() == Some(p)));
    }
    l.push(item(tr("Perfil automático"), tr("O app escolhe pelo programa em uso"), PERFIL, "perfil:", tr("Perfis"), false));
    l.push(item(tr("Abrir Meus Buds"), "", ABRIR, "janela", tr("Aplicativo"), false));
    l
}
