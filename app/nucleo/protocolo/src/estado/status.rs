use super::{ajuda::carga, Ajustes, Estado};

impl Estado {
    pub(super) fn status_completo(&mut self, p: &[u8]) {
        let liga = |i: usize| p.get(i) == Some(&1);
        self.revisao = p[0];
        self.bateria_e = carga(p[2]);
        self.bateria_d = carga(p[3]);
        self.lugares(p[6]);
        self.estojo(p[7]);
        self.carregamento(p[43]);
        self.cor = Some(u16::from_le_bytes([p[14], p[15]]));
        let bandas = self.ajustes.eq_bandas;
        self.ajustes = Ajustes {
            modo: p[12].min(3),
            nivel_anc: p[24].min(4),
            volume_ambiente: p[23].min(4),
            nivel_adaptativo: (p.len() >= 62).then(|| p[61]),
            sons_altos: p.len() >= 62 && p[60] == 1,
            conversa: liga(26),
            conversa_tempo: p[27].min(2),
            sirene: liga(52),
            um_fone: liga(28),
            volume_adaptativo: liga(50),
            pausa_auto: liga(46),
            amb_ligado: liga(29),
            amb_e: p[30] >> 4,
            amb_d: p[30] & 0x0F,
            amb_feixe: p[36],
            amb_voz: liga(40),
            amb_reducao: p[37],
            amb_extra: liga(45),
            eq: p[9],
            eq_bandas: bandas,
            eq_adaptativo: liga(49),
            balanco: p[25].min(32),
            toque_segurar: p[10] & 1 != 0,
            toque_tres: p[10] & 2 != 0,
            toque_dois: p[10] & 4 != 0,
            toque_um: p[10] & 8 != 0,
            toque_dois_chamada: p[10] & 16 != 0,
            toque_segurar_chamada: p[10] & 32 != 0,
            toque_deslizar: p[10] & 64 != 0,
            acao_e: p[11] >> 4,
            acao_d: p[11] & 0x0F,
            ciclo_e: p[21] >> 4,
            ciclo_d: p[21] & 0x0F,
            conexao_continua: p[19] == 0,
            propria_voz: liga(33),
            caminho_chamada: p[34] == 0,
            chamada_nitida: liga(44),
            baixa_latencia: liga(8),
            falar_sem_parar: liga(22),
            comandos_voz: liga(47),
            bixby: liga(13),
            bixby_idioma: p[18],
            espacial: liga(35),
            rastreio: liga(42),
        };
        self.info.idioma_voz = Some(p[48]);
        if p.len() > 56 {
            self.info.versao_voz = Some(format!("{}.{}.{}", p[54], p[55], p[56]));
        }
        self.sincronizado = true;
    }
}
