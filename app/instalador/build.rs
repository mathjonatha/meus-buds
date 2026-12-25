fn main() {
    println!("cargo:rerun-if-env-changed=TAMANHO");
    println!("cargo:rustc-env=TAMANHO={}", std::env::var("TAMANHO").unwrap_or_else(|_| "1".into()));
    tauri_build::build()
}
