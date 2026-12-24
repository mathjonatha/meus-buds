use std::path::PathBuf;
use std::{env, fs};

fn main() {
    println!("cargo:rerun-if-env-changed=CARGA");
    println!("cargo:rerun-if-env-changed=TAMANHO");
    let destino = PathBuf::from(env::var("OUT_DIR").unwrap()).join("carga.exe");
    match env::var("CARGA") {
        Ok(de) => {
            println!("cargo:rerun-if-changed={de}");
            fs::copy(&de, &destino).unwrap_or_else(|e| panic!("{de}: {e}"));
        }
        Err(_) => fs::write(&destino, []).unwrap(),
    }
    println!("cargo:rustc-env=TAMANHO={}", env::var("TAMANHO").unwrap_or_else(|_| "1".into()));
    tauri_build::build()
}
