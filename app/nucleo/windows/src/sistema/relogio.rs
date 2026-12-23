use windows::Win32::System::SystemInformation::GetLocalTime;

pub fn mes_local() -> String {
    let t = unsafe { GetLocalTime() };
    format!("{:04}-{:02}", t.wYear, t.wMonth)
}
