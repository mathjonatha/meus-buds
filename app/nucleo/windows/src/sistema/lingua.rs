use windows::Win32::Globalization::GetUserDefaultUILanguage;

pub fn lingua_do_windows() -> &'static str {
    match unsafe { GetUserDefaultUILanguage() } & 0x3FF {
        0x16 => "pt",
        0x0A => "es",
        _ => "en",
    }
}
