use super::Estado;

impl Estado {
    pub(super) fn confirmado(&mut self, id: u8, v: &[u8]) {
        let Some(&b) = v.first() else { return };
        let a = &mut self.ajustes;
        match id {
            0x78 if b <= 3 => a.modo = b,
            0x83 if b <= 4 => a.nivel_anc = b,
            0x84 if b <= 4 => a.volume_ambiente = b,
            0x49 if v.len() >= 2 => {
                a.nivel_adaptativo = Some(b);
                a.sons_altos = v[1] == 1;
            }
            0x7A => a.conversa = b == 1,
            0x7B => a.conversa_tempo = b.min(2),
            0xDE => a.sirene = b == 1,
            0x6F => a.um_fone = b == 1,
            0xD9 => a.volume_adaptativo = b == 1,
            0xDA => a.eq_adaptativo = b == 1,
            0x6C => a.pausa_auto = b == 1,
            0x82 if v.len() >= 6 => {
                a.amb_ligado = b == 1;
                a.amb_e = v[1];
                a.amb_d = v[2];
                a.amb_feixe = v[3];
                a.amb_voz = v[4] == 1;
                a.amb_reducao = v[5];
            }
            0x96 => a.amb_extra = b == 1,
            0x86 => a.eq = b,
            0x8B => a.propria_voz = b == 1,
            0x6E => a.caminho_chamada = b == 0,
            0xAF => a.conexao_continua = b == 0,
            0x48 => a.chamada_nitida = b == 1,
            0x85 => a.baixa_latencia = b == 1,
            0x7D => a.falar_sem_parar = b == 1,
            0x8F => a.balanco = b.min(32),
            0x90 if v.len() >= 8 => {
                [a.toque_um, a.toque_dois, a.toque_tres, a.toque_segurar] = [v[1] == 1, v[2] == 1, v[3] == 1, v[4] == 1];
                [a.toque_dois_chamada, a.toque_segurar_chamada, a.toque_deslizar] = [v[5] == 1, v[6] == 1, v[7] == 1];
            }
            0x7C if v.len() >= 2 => {
                a.espacial = b == 1;
                a.rastreio = v[1] == 1;
            }
            0x64 if v.len() >= 2 && b == 1 => a.comandos_voz = v[1] == 1,
            0x97 => a.bixby = b == 1,
            0x79 if v.len() >= 2 => {
                a.ciclo_e = b;
                a.ciclo_d = v[1];
            }
            0x92 if v.len() >= 2 => {
                a.acao_e = b;
                a.acao_d = v[1];
            }
            0xA2 if v.len() >= 2 => {
                self.mudo_e = b == 1;
                self.mudo_d = v[1] == 1;
            }
            _ => {}
        }
    }
}
