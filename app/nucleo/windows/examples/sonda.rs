use b4_protocolo::{Canal, Comando, Consulta, Estado, Leitor};
use b4_windows::{audio, bluetooth as bt, inicia_com, midia, sistema};
use std::sync::mpsc::channel;
use std::time::{Duration, Instant};

fn main() {
    inicia_com();
    println!("bluetooth ligado: {:?}", bt::bluetooth_ligado());
    println!("programa na frente: {:?}", sistema::em_primeiro_plano());
    println!("programas abertos: {}", sistema::programas_abertos().len());
    println!("cor do Windows: {:?}", sistema::cor_do_windows(true));
    println!("não incomodar: {}  sbc forçado: {}", sistema::nao_incomodar(), sistema::sbc_forcado());
    println!("microfone mudo: {:?}", audio::microfone());
    println!("usando o microfone: {:?}", audio::usando_o_microfone());
    println!("mídia: {}", midia::Midia::abre().and_then(|m| m.atual()).map_or("nada", |t| if t.tocando { "tocando" } else { "pausada" }));

    let (tx, rx) = channel();
    let escuta = bt::Escuta::inicia(move |a| drop(tx.send(a)));
    println!("escuta: {:?}", escuta.as_ref().map(|e| e.ativa()));

    let Some(f) = bt::procura_fone(None) else { return println!("fone não pareado") };
    println!("fone: {} conectado={}", f.nome, f.conectado);
    println!("saída de áudio: som={:?}", audio::SaidaDoFone::acha(f.endereco).map(|s| s.tem_som()));

    if f.conectado {
        let (tx, rx) = channel();
        match bt::Ligacao::abre(f.endereco, Canal::Ajustes, None, move |c| drop(tx.send(c))) {
            Err(bt::CANAL_OCUPADO) => println!("canal ocupado: feche o GalaxyBudsClient"),
            Err(e) => println!("não abriu o canal: erro {e}"),
            Ok(l) => {
                let (mut leitor, mut est) = (Leitor::novo(Canal::Ajustes), Estado::default());
                for c in [Consulta::Diagnostico, Consulta::Estojo, Consulta::Ciclos, Consulta::Multiponto] {
                    l.envia(&Comando::Consulta(c).quadro());
                }
                l.envia(&Comando::LerEq.quadro());
                let fim = Instant::now() + Duration::from_secs(5);
                while let Ok(c) = rx.recv_timeout(fim.saturating_duration_since(Instant::now())) {
                    let bt::Chegada::Dados(d) = c else { break };
                    for q in leitor.alimenta(&d) {
                        let mostra = !matches!(q.id, 0x22 | 0x29 | 0xCD | 0x26);
                        println!("  id {:02X} {:3} bytes{} {}", q.id, q.dados.len(), if q.fragmento { " fragmento" } else { "" },
                            if mostra { q.dados.iter().map(|b| format!("{b:02X}")).collect::<String>() } else { "(oculto)".into() });
                        est.aplica(&q);
                    }
                }
                est.info.serie_e = None;
                est.info.serie_d = None;
                est.info.estojo_serie = None;
                est.info.sku_e = None;
                est.info.sku_d = None;
                println!("{est:#?}");
            }
        }
    }
    let fim = Instant::now() + Duration::from_secs(12);
    let mut n = 0;
    while let Ok(a) = rx.recv_timeout(fim.saturating_duration_since(Instant::now())) {
        n += 1;
        if n <= 5 {
            println!("anúncio {} dBm convida={} fechado={} {:02X?}", a.sinal, a.convida, a.no_estojo_fechado, a.bruto);
        }
    }
    println!("anúncios ouvidos: {n}");
}
