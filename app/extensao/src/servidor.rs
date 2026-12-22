use windows::Win32::Foundation::CLASS_E_NOAGGREGATION;
use windows::Win32::System::Com::{
    CoInitializeEx, CoRegisterClassObject, CoRevokeClassObject, CoUninitialize, IClassFactory, IClassFactory_Impl, CLSCTX_LOCAL_SERVER,
    COINIT_MULTITHREADED, REGCLS_MULTIPLEUSE,
};
use windows_core::{implement, IUnknown, Interface, Ref, Result, BOOL, GUID};

pub struct Com;

impl Com {
    pub fn inicia() -> Result<Self> {
        unsafe { CoInitializeEx(None, COINIT_MULTITHREADED).ok()? };
        Ok(Self)
    }
}

impl Drop for Com {
    fn drop(&mut self) {
        unsafe { CoUninitialize() }
    }
}

type Cria = Box<dyn Fn() -> Result<IUnknown> + Send + Sync>;

#[implement(IClassFactory)]
struct Fabrica(Cria);

impl IClassFactory_Impl for Fabrica_Impl {
    fn CreateInstance(&self, fora: Ref<IUnknown>, iid: *const GUID, saida: *mut *mut core::ffi::c_void) -> Result<()> {
        if fora.is_some() {
            return Err(CLASS_E_NOAGGREGATION.into());
        }
        unsafe { (self.0)()?.query(iid, saida).ok() }
    }

    fn LockServer(&self, _: BOOL) -> Result<()> {
        Ok(())
    }
}

pub struct Registro(u32);

impl Drop for Registro {
    fn drop(&mut self) {
        unsafe {
            let _ = CoRevokeClassObject(self.0);
        }
    }
}

pub fn registra(classe: GUID, cria: impl Fn() -> Result<IUnknown> + Send + Sync + 'static) -> Result<Registro> {
    let f: IClassFactory = Fabrica(Box::new(cria)).into();
    unsafe { CoRegisterClassObject(&classe, &f, CLSCTX_LOCAL_SERVER, REGCLS_MULTIPLEUSE).map(Registro) }
}
