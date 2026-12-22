use windows::core::{Interface, Result, HSTRING};
use windows::Win32::Storage::EnhancedStorage::PKEY_Title;
use windows::Win32::System::Com::StructuredStorage::PROPVARIANT;
use windows::Win32::System::Com::{CoCreateInstance, CLSCTX_INPROC_SERVER};
use windows::Win32::UI::Shell::Common::{IObjectArray, IObjectCollection};
use windows::Win32::UI::Shell::PropertiesSystem::IPropertyStore;
use windows::Win32::UI::Shell::{DestinationList, EnumerableObjectCollection, ICustomDestinationList, IShellLinkW, ShellLink};

pub struct ItemDeAtalho<'a> {
    pub titulo: &'a str,
    pub argumentos: &'a str,
}

pub fn define_lista_de_atalhos(id: &str, itens: &[ItemDeAtalho]) -> Result<()> {
    let exe = std::env::current_exe().map(|p| p.display().to_string()).unwrap_or_default();
    unsafe {
        let l: ICustomDestinationList = CoCreateInstance(&DestinationList, None, CLSCTX_INPROC_SERVER)?;
        l.SetAppID(&HSTRING::from(id))?;
        let mut n = 0;
        let _: IObjectArray = l.BeginList(&mut n)?;
        let c: IObjectCollection = CoCreateInstance(&EnumerableObjectCollection, None, CLSCTX_INPROC_SERVER)?;
        for i in itens {
            let a: IShellLinkW = CoCreateInstance(&ShellLink, None, CLSCTX_INPROC_SERVER)?;
            a.SetPath(&HSTRING::from(&exe))?;
            a.SetArguments(&HSTRING::from(i.argumentos))?;
            a.SetIconLocation(&HSTRING::from(&exe), 0)?;
            let p: IPropertyStore = a.cast()?;
            p.SetValue(&PKEY_Title, &PROPVARIANT::from(i.titulo))?;
            p.Commit()?;
            c.AddObject(&a)?;
        }
        l.AddUserTasks(&c.cast::<IObjectArray>()?)?;
        l.CommitList()
    }
}
