import { grava, le } from './guarda.js';

async function traz(a) {
  for (const cache of ['default', 'reload']) try {
    const r = await fetch(new URL(`../sons/${a}.json`, import.meta.url), { cache });
    if (r.ok) return await r.json();
  } catch {}
  return null;
}
const [catalogo, prontas] = await Promise.all([traz('catalogo'), traz('perfis')]);
export const SONS = catalogo && new Set(catalogo.map(s => s.id));
export const GERADOS = new Set((catalogo ?? []).filter(s => !s.bytes).map(s => s.id));

export const PADRAO = {
  tema: 'dark', cor: 'pessego', cor_fone: 'auto', cartao_ao_conectar: true, avisos_do_navegador: false, icone_bateria: true, alerta_bateria: 15, aviso_de_carga: true,
  postura: false, postura_graus: 25, gestos_cabeca: false, gesto_sim: 'ruido', gesto_nao: 'eq', segurar_e: 'ruido', segurar_d: 'ruido', bixby_acao: 'nada',
  daqui_ligado: false, daqui_modo: null, daqui_eq: null,
  ambiente_sons: ['chuva_telhado'], ambiente_perfis: prontas ?? [], ambiente_minutos: 0, ambiente_volume: 40,
  atalhos: {}, perfis_voltam: true, eq_salvos: [], escuta_microfone: '', escuta_volume: 100, eixo_sim: null, eixo_nao: null,
  perfis: [
    { nome: 'Reunião', programas: [], quando: 'na_frente', ativo: false, ajustes: { modo: 2, propria_voz: true } },
    { nome: 'Música', programas: [], quando: 'na_frente', ativo: false, ajustes: { modo: 1 } },
    { nome: 'Jogo', programas: [], quando: 'na_frente', ativo: false, ajustes: { modo: 1, baixa_latencia: true } },
  ],
};
const certos = l => [...new Set(l)].filter(s => !SONS || SONS.has(s)).slice(0, 5);
const entre = (n, a, b) => Math.max(a, Math.min(b, n));

const guardada = le('config'), faltamProntas = !prontas && !guardada?.ambiente_perfis;
export const config = { ...PADRAO, ...guardada };

export function junta(partes, passando) {
  for (const k of Object.keys(partes)) if (!(k in PADRAO)) throw new Error(`preferência desconhecida: ${k}`);
  Object.assign(config, partes);
  config.alerta_bateria = entre(config.alerta_bateria, 5, 50);
  config.postura_graus = entre(config.postura_graus, 10, 60);
  config.escuta_volume = entre(config.escuta_volume, 50, 800);
  config.ambiente_sons = certos(config.ambiente_sons);
  config.ambiente_perfis = config.ambiente_perfis.map(p => ({ nome: p.nome.trim().slice(0, 30), sons: certos(p.sons) })).filter((p, i, l) => p.nome && p.sons.length && l.findIndex(x => x.nome === p.nome) === i).slice(0, 40);
  config.ambiente_minutos = entre(config.ambiente_minutos, 0, 720);
  config.ambiente_volume = entre(config.ambiente_volume, 0, 100);
  if (!passando) grava('config', faltamProntas && !config.ambiente_perfis.length ? { ...config, ambiente_perfis: undefined } : config);
}
