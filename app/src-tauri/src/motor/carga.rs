use super::{Cartao, Motor};
use b4_protocolo::Estado;

#[derive(Default)]
pub struct Carga {
    faltava: [bool; 2],
    avisou: bool,
}

impl Carga {
    pub fn confere(&mut self, e: &Estado) -> Option<[Option<u8>; 2]> {
        let lados = [(e.bateria_e, e.lugar_e), (e.bateria_d, e.lugar_d)];
        let dentro = lados.map(|(b, l)| b.filter(|_| l.no_estojo()));
        for (i, (_, l)) in lados.iter().enumerate() {
            self.faltava[i] = l.no_estojo() && (self.faltava[i] || dentro[i].is_some_and(|n| n < 100));
        }
        if dentro.iter().flatten().any(|&n| n < 95) {
            self.avisou = false;
        }
        let todos = dentro.iter().flatten().all(|&n| n == 100);
        let chegou = dentro.iter().zip(self.faltava).any(|(n, faltava)| n.is_some() && faltava);
        if self.avisou || !todos || !chegou {
            return None;
        }
        self.avisou = true;
        Some(dentro)
    }
}

impl Motor {
    pub(super) fn confere_carga(&mut self) {
        let Some([e, d]) = self.carga.confere(&self.estado) else { return };
        if self.config.aviso_de_carga {
            self.fila.poe(Cartao::Carregado { e, d });
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;
    use b4_protocolo::Lugar::{self, Fora, NoEstojo, NoOuvido};

    fn fone(e: (u8, Lugar), d: (u8, Lugar)) -> Estado {
        Estado { bateria_e: Some(e.0), lugar_e: e.1, bateria_d: Some(d.0), lugar_d: d.1, ..Default::default() }
    }

    fn so_esquerdo(n: u8) -> Estado {
        fone((n, NoEstojo), (80, NoOuvido))
    }

    fn dois(e: u8, d: u8) -> Estado {
        fone((e, NoEstojo), (d, NoEstojo))
    }

    const ESQUERDO: Option<[Option<u8>; 2]> = Some([Some(100), None]);
    const OS_DOIS: Option<[Option<u8>; 2]> = Some([Some(100), Some(100)]);

    #[test]
    fn um_fone() {
        let mut c = Carga::default();
        assert_eq!(c.confere(&so_esquerdo(90)), None);
        assert_eq!(c.confere(&so_esquerdo(100)), ESQUERDO);
        assert_eq!(c.confere(&so_esquerdo(100)), None, "uma vez só");
    }

    #[test]
    fn os_dois_avisam_quando_o_ultimo_chega() {
        let mut c = Carga::default();
        assert_eq!(c.confere(&dois(97, 80)), None);
        assert_eq!(c.confere(&dois(100, 90)), None);
        assert_eq!(c.confere(&dois(100, 100)), OS_DOIS);
    }

    #[test]
    fn ja_cheio_ao_abrir_nao_avisa() {
        let mut c = Carga::default();
        assert_eq!(c.confere(&dois(100, 100)), None);
        assert_eq!(c.confere(&fone((100, NoEstojo), (100, Fora))), None);
    }

    #[test]
    fn saiu_antes_de_encher_e_esquecido() {
        let mut c = Carga::default();
        assert_eq!(c.confere(&so_esquerdo(90)), None);
        assert_eq!(c.confere(&fone((99, NoOuvido), (80, NoOuvido))), None);
        assert_eq!(c.confere(&so_esquerdo(100)), None);
    }

    #[test]
    fn oscilar_no_fim_nao_repete_e_outra_carga_avisa() {
        let mut c = Carga::default();
        c.confere(&so_esquerdo(99));
        assert_eq!(c.confere(&so_esquerdo(100)), ESQUERDO);
        assert_eq!(c.confere(&so_esquerdo(99)), None);
        assert_eq!(c.confere(&so_esquerdo(100)), None);
        assert_eq!(c.confere(&so_esquerdo(94)), None);
        assert_eq!(c.confere(&so_esquerdo(100)), ESQUERDO);
    }
}
