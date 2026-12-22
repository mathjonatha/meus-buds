#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod acao;
mod estado;
mod ligacoes;
mod paleta;
mod servidor;
mod vida;
mod widget;

use ligacoes::paleta::IExtension;
use ligacoes::widgets::IWidgetProvider;
use windows_core::Interface;

const PALETA: windows_core::GUID = windows_core::GUID::from_u128(0x6f0d1c52_8f0e_4c0b_9a53_4b1f27d4a901);
const WIDGET: windows_core::GUID = windows_core::GUID::from_u128(0x6f0d1c52_8f0e_4c0b_9a53_4b1f27d4a902);

fn main() -> windows_core::Result<()> {
    let _com = servidor::Com::inicia()?;
    let central = std::sync::Arc::new(paleta::Fornecedor::novo_vigia());
    let c = central.clone();
    let _p = servidor::registra(PALETA, move || Ok(IExtension::from(paleta::Extensao::nova(c.clone())).cast()?))?;
    let _w = servidor::registra(WIDGET, || Ok(IWidgetProvider::from(widget::Provedor::novo()).cast()?))?;
    let mut visto = estado::Estado::le();
    vida::enquanto_houver_uso(|| {
        let agora = estado::Estado::le();
        if agora != visto {
            widget::atualiza_todos(&agora);
            central.avisa();
            visto = agora;
        }
    });
    Ok(())
}
