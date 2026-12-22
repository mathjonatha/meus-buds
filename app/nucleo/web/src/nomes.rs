use b4_protocolo::{Comando, Confirmacao, Consulta};
use serde_json::Value;

pub fn comando(nome: &str, dados: &Value) -> Result<Comando, String> {
    let sim = |i: usize| dados[i].as_bool().unwrap_or(false);
    Ok(match nome {
        "identifica" => Comando::Identifica,
        "ler_eq" => Comando::LerEq,
        "sku" => Comando::Consulta(Consulta::Sku),
        "serie" => Comando::Consulta(Consulta::Serie),
        "estojo" => Comando::Consulta(Consulta::Estojo),
        "ciclos" => Comando::Consulta(Consulta::Ciclos),
        "tipo_bateria" => Comando::Consulta(Consulta::TipoBateria),
        "diagnostico" => Comando::Consulta(Consulta::Diagnostico),
        "multiponto" => Comando::Consulta(Consulta::Multiponto),
        "sensor_liga" => Comando::SensorLiga,
        "sensor_mantem" => Comando::SensorMantem,
        "sensor_desliga" => Comando::SensorDesliga,
        "espacial" => Comando::Espacial { audio: sim(0), rastreio: sim(1) },
        "busca" => Comando::BuscaInicia,
        "para_busca" => Comando::BuscaPara,
        "mudo" => Comando::Mudo(sim(0), sim(1)),
        "encaixe" => Comando::Encaixe(sim(0)),
        "autoteste" => Comando::Autoteste,
        "pareamento" => Comando::Pareamento,
        "traz_audio" => Comando::TrazAudioPelosAjustes,
        "fabrica" => {
            let prova = dados[0].as_str().and_then(Confirmacao::digitada).ok_or("Digite RESTAURAR para confirmar.")?;
            Comando::RestauraFabrica(prova)
        }
        _ => return Err(format!("comando desconhecido: {nome}")),
    })
}
