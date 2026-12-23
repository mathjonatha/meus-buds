import { grava, le } from './guarda.js';

export const PADRAO = {
  tema: 'dark', cor: 'pessego', cor_fone: 'auto', cartao_ao_conectar: true, avisos_do_navegador: false, icone_bateria: true, alerta_bateria: 15, aviso_de_carga: true,
  postura: false, postura_graus: 25, gestos_cabeca: false, gesto_sim: 'ruido', gesto_nao: 'eq', segurar_e: 'ruido', segurar_d: 'ruido', bixby_acao: 'nada',
  daqui_ligado: false, daqui_modo: null, daqui_eq: null,
  atalhos: {}, perfis_voltam: true, eq_salvos: [], escuta_microfone: '', escuta_volume: 100, eixo_sim: null, eixo_nao: null,
  perfis: [
    { nome: 'Reunião', programas: [], quando: 'na_frente', ativo: false, ajustes: { modo: 2, propria_voz: true } },
    { nome: 'Música', programas: [], quando: 'na_frente', ativo: false, ajustes: { modo: 1 } },
    { nome: 'Jogo', programas: [], quando: 'na_frente', ativo: false, ajustes: { modo: 1, baixa_latencia: true } },
  ],
};
const entre = (n, a, b) => Math.max(a, Math.min(b, n));

export const config = { ...PADRAO, ...le('config') };

export function junta(partes) {
  for (const k of Object.keys(partes)) if (!(k in PADRAO)) throw new Error(`preferência desconhecida: ${k}`);
  Object.assign(config, partes);
  config.alerta_bateria = entre(config.alerta_bateria, 5, 50);
  config.postura_graus = entre(config.postura_graus, 10, 60);
  config.escuta_volume = entre(config.escuta_volume, 50, 800);
  grava('config', config);
}
