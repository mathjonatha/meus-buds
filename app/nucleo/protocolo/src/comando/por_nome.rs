use super::{ambiente, toques, Comando};
use crate::estado::Estado;
use serde_json::Value;

fn num(v: &Value, max: u8) -> Result<u8, String> {
    v.as_u64().filter(|n| *n <= u64::from(max)).map(|n| n as u8).ok_or_else(|| format!("valor fora de 0 a {max}: {v}"))
}
fn sim(v: &Value) -> Result<bool, String> {
    v.as_bool().ok_or_else(|| format!("esperava ligado ou desligado: {v}"))
}

pub fn comando_de(est: &mut Estado, chave: &str, v: &Value) -> Result<Vec<Comando>, String> {
    let a = &mut est.ajustes;
    macro_rules! chave {
        ($campo:ident, $cmd:ident) => {{
            a.$campo = sim(v)?;
            vec![Comando::$cmd(a.$campo)]
        }};
    }
    Ok(match chave {
        "modo" => {
            a.modo = num(v, 3)?;
            vec![Comando::Modo(a.modo)]
        }
        "nivel_anc" => {
            a.nivel_anc = num(v, 4)?;
            vec![Comando::NivelAnc(a.nivel_anc)]
        }
        "volume_ambiente" => {
            a.volume_ambiente = num(v, 4)?;
            vec![Comando::VolumeAmbiente(a.volume_ambiente)]
        }
        "sons_altos" | "nivel_adaptativo" => {
            let atual = a.nivel_adaptativo.ok_or("o fone não informou a resposta adaptativa")?;
            if chave == "sons_altos" {
                a.sons_altos = sim(v)?;
            } else {
                a.nivel_adaptativo = Some(num(v, 4)?);
            }
            vec![Comando::Adaptativo { nivel: a.nivel_adaptativo.unwrap_or(atual), sons_altos: a.sons_altos }]
        }
        "conversa" => chave!(conversa, Conversa),
        "conversa_tempo" => {
            a.conversa_tempo = num(v, 2)?;
            vec![Comando::ConversaTempo(a.conversa_tempo)]
        }
        "sirene" => chave!(sirene, Sirene),
        "um_fone" => chave!(um_fone, UmFone),
        "volume_adaptativo" => chave!(volume_adaptativo, VolumeAdaptativo),
        "pausa_auto" => chave!(pausa_auto, PausaAuto),
        "amb_ligado" | "amb_e" | "amb_d" | "amb_voz" | "amb_reducao" => {
            match chave {
                "amb_ligado" => a.amb_ligado = sim(v)?,
                "amb_e" => a.amb_e = num(v, 4)?,
                "amb_d" => a.amb_d = num(v, 4)?,
                "amb_voz" => a.amb_voz = sim(v)?,
                _ => a.amb_reducao = num(v, 14)?,
            }
            vec![ambiente(a)]
        }
        "amb_extra" => chave!(amb_extra, AmbienteExtra),
        "eq" => {
            let n = num(v, 7)?;
            if n == 6 {
                return Err("equalizador desconhecido".into());
            }
            a.eq = n;
            match (n, a.eq_bandas) {
                (7, Some(b)) => vec![Comando::EqBandas(b), Comando::Eq(7)],
                _ => vec![Comando::Eq(n)],
            }
        }
        "eq_bandas" => {
            let l = v.as_array().filter(|l| l.len() == 9).ok_or("são 9 bandas")?;
            let mut g = [0i8; 9];
            for (d, s) in g.iter_mut().zip(l) {
                *d = s.as_i64().filter(|n| (-10..=10).contains(n)).ok_or("banda fora de -10 a 10")? as i8;
            }
            a.eq_bandas = Some(g);
            a.eq = 7;
            vec![Comando::EqBandas(g), Comando::Eq(7)]
        }
        "eq_adaptativo" => chave!(eq_adaptativo, EqAdaptativo),
        "balanco" => {
            a.balanco = num(v, 32)?;
            vec![Comando::Balanco(a.balanco)]
        }
        "toque_um" | "toque_dois" | "toque_tres" | "toque_segurar" | "toque_deslizar" | "toque_dois_chamada"
        | "toque_segurar_chamada" => {
            let b = sim(v)?;
            *match chave {
                "toque_um" => &mut a.toque_um,
                "toque_dois" => &mut a.toque_dois,
                "toque_tres" => &mut a.toque_tres,
                "toque_segurar" => &mut a.toque_segurar,
                "toque_deslizar" => &mut a.toque_deslizar,
                "toque_dois_chamada" => &mut a.toque_dois_chamada,
                _ => &mut a.toque_segurar_chamada,
            } = b;
            vec![toques(a)]
        }
        "acao_e" | "acao_d" => {
            let n = num(v, 6)?;
            let proibida = if chave == "acao_e" { 6 } else { 5 };
            if n == 0 || n == proibida {
                return Err("ação inválida para este lado".into());
            }
            *if chave == "acao_e" { &mut a.acao_e } else { &mut a.acao_d } = n;
            vec![Comando::AcaoSegurar(a.acao_e, a.acao_d)]
        }
        "ciclo_e" | "ciclo_d" => {
            let n = num(v, 15)?;
            if n.count_ones() < 2 {
                return Err("escolha pelo menos dois modos".into());
            }
            *if chave == "ciclo_e" { &mut a.ciclo_e } else { &mut a.ciclo_d } = n;
            vec![Comando::Ciclo(a.ciclo_e, a.ciclo_d)]
        }
        "conexao_continua" => chave!(conexao_continua, ConexaoContinua),
        "propria_voz" => chave!(propria_voz, PropriaVoz),
        "caminho_chamada" => chave!(caminho_chamada, CaminhoChamada),
        "chamada_nitida" => chave!(chamada_nitida, ChamadaNitida),
        "baixa_latencia" => chave!(baixa_latencia, BaixaLatencia),
        "falar_sem_parar" => chave!(falar_sem_parar, FalarSemParar),
        "comandos_voz" => chave!(comandos_voz, ComandosVoz),
        "bixby" => chave!(bixby, Bixby),
        "bixby_idioma" => {
            a.bixby_idioma = num(v, 9)?;
            vec![Comando::BixbyIdioma(a.bixby_idioma)]
        }
        "espacial" => {
            a.espacial = sim(v)?;
            vec![Comando::Espacial { audio: a.espacial, rastreio: a.rastreio }]
        }
        _ => return Err(format!("ajuste desconhecido: {chave}")),
    })
}
