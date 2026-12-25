use windows::Win32::System::SystemInformation::GetLocalTime;

pub fn mes_local() -> String {
    let t = unsafe { GetLocalTime() };
    format!("{:04}-{:02}", t.wYear, t.wMonth)
}

pub fn dia_local() -> String {
    let t = unsafe { GetLocalTime() };
    format!("{:04}-{:02}-{:02}", t.wYear, t.wMonth, t.wDay)
}

pub fn carimbo_local() -> String {
    let t = unsafe { GetLocalTime() };
    format!("{:04}{:02}{:02}-{:02}{:02}{:02}", t.wYear, t.wMonth, t.wDay, t.wHour, t.wMinute, t.wSecond)
}

pub fn hora_local() -> u8 {
    unsafe { GetLocalTime() }.wHour as u8
}
