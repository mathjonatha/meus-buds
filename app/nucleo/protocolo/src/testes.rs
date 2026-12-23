use crate::*;
use serde_json::json;

const STATUS: &str = "FD410061040D1B64010021000000FF220000680168010300049900040410000000001102000000000000000000000000000000000101000000FF01010000010000011029DD";

fn hex(s: &str) -> Vec<u8> {
    let s: String = s.split_whitespace().collect();
    (0..s.len()).step_by(2).map(|i| u8::from_str_radix(&s[i..i + 2], 16).unwrap()).collect()
}
fn estado() -> Estado {
    let mut e = Estado::default();
    let q = Leitor::novo(Canal::Ajustes).alimenta(&hex(STATUS));
    assert_eq!(q.len(), 1);
    assert_eq!(e.aplica(&q[0]), Novidade::StatusCompleto);
    e
}
fn um(canal: Canal, s: &str) -> Quadro {
    let mut q = Leitor::novo(canal).alimenta(&hex(s));
    assert_eq!(q.len(), 1);
    q.remove(0)
}

#[test]
fn le_status_real_em_pedacos() {
    let b = hex(STATUS);
    let mut l = Leitor::novo(Canal::Ajustes);
    let mut n = 0;
    for p in b.chunks(5) {
        n += l.alimenta(p).len();
    }
    assert_eq!(n, 1);
    let e = estado();
    assert_eq!((e.bateria_e, e.bateria_d), (Some(27), Some(100)));
    assert_eq!((e.lugar_e, e.lugar_d), (Lugar::Fora, Lugar::NoOuvido));
    assert_eq!(e.bateria_estojo, None, "sem fone no estojo não há leitura");
    let a = &e.ajustes;
    assert_eq!((a.modo, a.volume_ambiente, a.nivel_anc, a.balanco), (0, 4, 4, 16));
    assert_eq!((a.acao_e, a.acao_d), (2, 2));
    assert_eq!((a.ciclo_e, a.ciclo_d), (9, 9));
    assert_eq!((a.amb_e, a.amb_d), (1, 1));
    assert!(a.toque_um && a.toque_deslizar && a.toque_segurar_chamada);
    assert_eq!(a.nivel_adaptativo, Some(1));
    assert!(e.sincronizado);
}

#[test]
fn ressincroniza_depois_de_lixo_e_crc_errado() {
    let mut ruim = Comando::Modo(0).quadro();
    let n = ruim.len();
    ruim[n - 3] ^= 0xFF;
    let mut b = vec![0, 0x11, 0xFD];
    b.extend(ruim);
    b.extend(Comando::Modo(1).quadro());
    let q = Leitor::novo(Canal::Ajustes).alimenta(&b);
    assert_eq!(q.last().unwrap().dados, vec![1]);
}

#[test]
fn quadros_da_troca_iguais_aos_capturados() {
    assert_eq!(Comando::TrocaAutomatica.quadro(), hex("FC 0B 00 01 43 04 03 04 00 00 0B 02 1E AF CC"));
    assert_eq!(Comando::TrazAudio.quadro(), hex("FC 05 10 01 71 01 79 1C CC"));
}

#[test]
fn multiponto_real() {
    let mut e = Estado::default();
    let casos = [
        ("FD 0B 10 76 01 01 00 00 01 01 00 00 65 4F DD", (false, true, true, false)),
        ("FD 0B 90 76 01 01 01 00 02 01 00 00 19 91 DD", (true, true, false, true)),
        ("FD 0B 90 76 01 01 01 01 01 02 00 00 C4 F9 DD", (true, false, true, false)),
    ];
    for (h, (dois, aqui, toca, chamada)) in casos {
        e.aplica(&um(Canal::Ajustes, h));
        let m = e.multiponto.unwrap();
        let outro = match (m.aqui, m.dois_aparelhos) {
            (true, false) => None,
            _ => Some(Aparelho::Celular),
        };
        assert_eq!(e.outro, outro);
        assert_eq!((m.dois_aparelhos, m.aqui, m.tocando, m.em_chamada), (dois, aqui, toca, chamada));
    }
}

#[test]
fn estojo_so_atualiza_com_fone_dentro() {
    let mut e = Estado::default();
    let s = |lugar, estojo| Quadro { id: 0x60, dados: vec![4, 80, 70, 1, 1, lugar, estojo, 0x11], fragmento: false };
    e.aplica(&s(0x33, 64));
    assert_eq!(e.bateria_estojo, Some(64));
    assert!(e.carregando_e && e.carregando_estojo && !e.carregando_d);
    e.aplica(&s(0x11, 1));
    assert_eq!(e.bateria_estojo, Some(64));
}

#[test]
fn bytes_dos_comandos() {
    let c = |c: Comando| {
        let q = c.quadro();
        q[3..q.len() - 3].to_vec()
    };
    assert_eq!(c(Comando::Ambiente { ligado: true, e: 4, d: 0, feixe: 3, voz: true, reducao: 14 }), [0x82, 1, 4, 0, 3, 1, 14]);
    assert_eq!(c(Comando::Toques([true, false, true, true, false, true, true])), [0x90, 1, 1, 0, 1, 1, 0, 1, 1, 1, 1]);
    assert_eq!(c(Comando::EqBandas([-10, 0, 10, 0, 0, 0, 0, 0, -1])), [0x89, 9, 0xF6, 0, 10, 0, 0, 0, 0, 0, 0xFF]);
    assert_eq!(c(Comando::ConexaoContinua(true)), [0xAF, 0]);
    assert_eq!(c(Comando::VolumeAdaptativo(true)), [0xD9, 1]);
}

#[test]
fn nenhum_comando_perigoso() {
    let proibidos: Vec<u8> = (0x0F..=0x15).chain(0x2D..=0x3D).chain([0x52, 0x53, 0x56]).chain(0xB0..=0xBF).collect();
    use comando::Consulta as C;
    let conf = Confirmacao::digitada("restaurar").unwrap();
    let todos = vec![
        Comando::Modo(9), Comando::NivelAnc(9), Comando::VolumeAmbiente(9), Comando::Adaptativo { nivel: 1, sons_altos: true },
        Comando::Conversa(true), Comando::ConversaTempo(9), Comando::Sirene(true), Comando::UmFone(true),
        Comando::VolumeAdaptativo(true), Comando::PausaAuto(true), Comando::AmbienteExtra(true), Comando::Eq(9), Comando::LerEq,
        Comando::EqAdaptativo(true), Comando::Balanco(99), Comando::AcaoSegurar(0, 9), Comando::Ciclo(255, 255),
        Comando::PropriaVoz(true), Comando::CaminhoChamada(true), Comando::ChamadaNitida(true), Comando::BaixaLatencia(true),
        Comando::FalarSemParar(true), Comando::ComandosVoz(true), Comando::Bixby(true), Comando::BixbyIdioma(99),
        Comando::Espacial { audio: true, rastreio: true }, Comando::SensorLiga, Comando::BuscaInicia, Comando::BuscaPara,
        Comando::Mudo(true, false), Comando::Encaixe(true), Comando::Autoteste, Comando::Identifica, Comando::Consulta(C::Sku),
        Comando::Consulta(C::Diagnostico), Comando::Consulta(C::Serie), Comando::Consulta(C::Estojo), Comando::Consulta(C::Ciclos),
        Comando::Consulta(C::TipoBateria), Comando::Pareamento, Comando::RestauraFabrica(conf),
    ];
    for c in todos {
        assert!(!proibidos.contains(&c.id()), "{c:?}");
    }
    assert!(Confirmacao::digitada("sim").is_none());
}

#[test]
fn valores_invalidos_sao_recusados() {
    let mut e = estado();
    let antes = e.clone();
    for (k, v) in [("modo", json!(4)), ("nivel_anc", json!(-1)), ("conversa", json!(1)), ("eq", json!(6)), ("ciclo_e", json!(8)),
        ("eq_bandas", json!([0, 0, 0])), ("eq_bandas", json!([99, 0, 0, 0, 0, 0, 0, 0, 0])), ("acao_e", json!(6)), ("firmware", json!(1))] {
        assert!(comando_de(&mut e, k, &v).is_err(), "{k}");
    }
    assert_eq!(e, antes, "um erro não pode alterar o estado");
}

#[test]
fn confirmacao_atualiza_o_estado() {
    let mut e = estado();
    let q = |d: &[u8]| Quadro { id: 0x42, dados: d.to_vec(), fragmento: false };
    e.aplica(&q(&[0x78, 3]));
    e.aplica(&q(&[0x79, 0x0F, 0x0A]));
    e.aplica(&q(&[0xAF, 1]));
    assert_eq!((e.ajustes.modo, e.ajustes.ciclo_e, e.ajustes.ciclo_d, e.ajustes.conexao_continua), (3, 15, 10, false));
}

#[test]
fn respostas_reais_do_fone() {
    let mut e = estado();
    let mut r = |id: u8, d: &str| {
        let n = e.aplica(&Quadro { id, dados: hex(d), fragmento: false });
        (n, e.ajustes.clone())
    };
    assert_eq!(r(0x42, "8F0E").1.balanco, 14);
    let (_, a) = r(0x42, "9001010100010101010101");
    assert!(!a.toque_tres && a.toque_um && a.toque_dois && a.toque_segurar && a.toque_deslizar);
    assert!(!r(0x42, "9001010101010101000101").1.toque_deslizar);
    let (n, a) = r(0x96, "01");
    assert!(a.amb_extra && matches!(n, Novidade::Confirmado(0x96, _)));
    assert!(r(0x9C, "0101").1.bixby && !r(0x9C, "0001").1.bixby);
    let (_, a) = r(0x42, "820001020000 00");
    assert_eq!((a.amb_ligado, a.amb_e, a.amb_d), (false, 1, 2));
    assert!(!r(0x42, "7C0000").1.espacial);
}

#[test]
fn desfazer_tudo_envia_so_o_que_mudou() {
    let original = estado().ajustes;
    assert!(original.comandos_desde(&original).is_empty());
    let mut e = estado();
    e.ajustes.eq_bandas = Some([1; 9]);
    let base = e.ajustes.clone();
    for (k, v) in [("modo", json!(1)), ("sirene", json!(true)), ("eq_bandas", json!([5, 5, 5, 0, 0, 0, 0, 0, 0])), ("toque_um", json!(false))] {
        comando_de(&mut e, k, &v).unwrap();
    }
    let c = base.comandos_desde(&e.ajustes);
    assert_eq!(c.len(), 5, "{c:?}");
    assert_eq!(c[0], Comando::Sirene(false));
    assert_eq!(c[2..], [Comando::Modo(0), Comando::EqBandas([1; 9]), Comando::Eq(base.eq)]);
}

#[test]
fn le_bandas_do_equalizador() {
    let mut p = vec![7u8, 9];
    p.extend(vec![3u8; 54]);
    p.extend([0xF6, 0, 1, 2, 3, 4, 5, 6, 10]);
    let mut e = Estado::default();
    assert_eq!(e.aplica(&Quadro { id: 0x69, dados: p, fragmento: false }), Novidade::BandasEq);
    assert_eq!(e.ajustes.eq_bandas, Some([-10, 0, 1, 2, 3, 4, 5, 6, 10]));
}

#[test]
fn mensagens_curtas_nao_causam_erro() {
    let mut e = estado();
    for id in 0..=255u8 {
        for n in 0..70 {
            e.aplica(&Quadro { id, dados: vec![0xFF; n], fragmento: false });
        }
    }
}

#[test]
fn ajustes_daqui_so_quando_o_som_chega_de_verdade() {
    let som = |aqui, tocando| Estado {
        sincronizado: true,
        lugar_e: Lugar::NoOuvido,
        multiponto: Some(Multiponto { dois_aparelhos: true, aqui, tocando, em_chamada: false }),
        ..Default::default()
    };
    let mut d = Daqui::default();
    assert!(!d.passo(&som(true, false), 0.0));
    assert!(!d.passo(&som(true, false), 9.0), "sem tocar, o fone só está passeando");
    assert!(!d.passo(&som(true, true), 10.0));
    assert!(d.passo(&som(true, true), 11.5));
    assert!(!d.passo(&som(true, true), 20.0), "uma vez por chegada");
    d.passo(&som(false, false), 21.0);
    d.passo(&som(true, true), 22.0);
    assert!(!d.passo(&som(true, true), 24.0), "o outro não tocou nada");
    d.passo(&som(false, true), 30.0);
    d.passo(&som(true, true), 31.0);
    d.passo(&som(false, true), 32.0);
    assert!(!d.passo(&som(true, true), 33.0), "tomada curta não conta");
    assert!(d.passo(&som(true, true), 35.0));
    d.desligou();
    let fora = Estado { lugar_e: Lugar::Fora, ..som(true, true) };
    d.passo(&fora, 40.0);
    assert!(!d.passo(&fora, 45.0), "fora do ouvido o modo não liga");
}

#[test]
fn com_um_fone_so_o_anc_espera_o_segundo() {
    let e = |d| Estado {
        sincronizado: true,
        lugar_e: Lugar::NoOuvido,
        lugar_d: d,
        multiponto: Some(Multiponto { dois_aparelhos: false, aqui: true, tocando: true, em_chamada: false }),
        ..Default::default()
    };
    let (um, dois) = (e(Lugar::Fora), e(Lugar::NoOuvido));
    assert!(!um.aceita_modo(1) && !um.aceita_modo(3) && um.aceita_modo(2));
    assert!(dois.aceita_modo(1));
    let mut d = Daqui::default();
    d.passo(&um, 0.0);
    assert!(d.passo(&um, 2.0));
    assert!(!d.passo(&um, 3.0));
    assert!(d.passo(&dois, 4.0), "colocou o segundo");
    assert!(!d.passo(&dois, 5.0));
    assert!(!d.passo(&um, 6.0) && !d.passo(&dois, 7.0), "tirar e colocar não repete");
}
