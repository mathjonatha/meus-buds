use super::*;
use b4_protocolo::monta;

fn quadro(corpo: &[u8]) -> Vec<u8> {
    monta(Canal::Ajustes, 0, corpo)
}

#[test]
fn recebe_em_pedacos_e_conta_o_que_mudou() {
    let mut n = Nucleo::default();
    let q = quadro(&[0x77, 2]);
    assert_eq!(n.atende(&json!({ "f": "recebe", "bytes": q[..3] })).unwrap(), json!([]));
    let r = n.atende(&json!({ "f": "recebe", "bytes": q[3..] })).unwrap();
    assert_eq!((&r[0]["tipo"], &r[0]["estado"]["ajustes"]["modo"]), (&json!("modo"), &json!(2)));
}

#[test]
fn ajuste_devolve_o_quadro_pronto() {
    let mut n = Nucleo::default();
    let r = n.atende(&json!({ "f": "ajusta", "chave": "modo", "valor": 1 })).unwrap();
    assert_eq!(r["comandos"][0]["quadro"], json!(quadro(&[0x78, 1])));
    assert_eq!(r["estado"]["ajustes"]["modo"], 1);
}

#[test]
fn ajuste_recusado_nao_muda_nada() {
    let mut n = Nucleo::default();
    assert!(n.atende(&json!({ "f": "ajusta", "chave": "modo", "valor": 9 })).is_err());
    assert_eq!(n.estado, Estado::default());
}

#[test]
fn fabrica_exige_a_palavra() {
    let mut n = Nucleo::default();
    assert!(n.atende(&json!({ "f": "comando", "nome": "fabrica", "dados": ["sim"] })).is_err());
    assert!(n.atende(&json!({ "f": "comando", "nome": "fabrica", "dados": ["restaurar"] })).is_ok());
}

#[test]
fn trazer_o_som_declara_computador_pelo_canal_de_ajustes() {
    let mut n = Nucleo::default();
    let r = n.atende(&json!({ "f": "comando", "nome": "traz_audio" })).unwrap();
    assert_eq!(r["quadro"], json!(quadro(&[0x71, 1])));
}
