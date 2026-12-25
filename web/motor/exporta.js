import { nomeLimpo } from '../nucleo/curva_por_link.js';
import { ACOES } from '../nucleo/textos.js';
import { PADRAO } from './config.js';

const LIMITE = 256 * 1024, CURVAS = 50;
const FORA = ['escuta_microfone', 'avisos_do_navegador', 'eq_salvos'];
const SO_COM_VALOR = ['eixo_sim', 'eixo_nao'];
const PERFIL = { nome: '', programas: [], quando: 'na_frente', ativo: false, ajustes: {} };
const QUANDO = ['na_frente', 'aberto', 'microfone'];

const texto = v => typeof v === 'string';
const objeto = v => v !== null && typeof v === 'object' && !Array.isArray(v);
const byte = v => Number.isInteger(v) && v >= 0 && v <= 255;
const acao = v => ACOES.some(([a]) => a === v);
const escolha = v => v === null || byte(v);
const eixo = v => Array.isArray(v) && v.length === 3 && v.every(Number.isFinite);
const perfil = v => {
  if (!objeto(v)) return false;
  const p = { ...PERFIL, ...v };
  return texto(p.nome) && Array.isArray(p.programas) && p.programas.every(texto) && QUANDO.includes(p.quando) && typeof p.ativo === 'boolean' && objeto(p.ajustes);
};
const REGRAS = {
  cor: v => texto(v) && v !== 'windows', gesto_sim: acao, gesto_nao: acao, segurar_e: acao, segurar_d: acao, bixby_acao: acao,
  ambiente_sons: v => Array.isArray(v) && v.every(texto),
  ambiente_perfis: v => Array.isArray(v) && v.every(p => objeto(p) && texto(p.nome) && Array.isArray(p.sons) && p.sons.every(texto)),
  daqui_modo: escolha, daqui_eq: escolha, eixo_sim: eixo, eixo_nao: eixo,
  atalhos: v => objeto(v) && Object.values(v).every(texto), perfis: v => Array.isArray(v) && v.every(perfil),
};
const AJEITA = {
  atalhos: v => Object.fromEntries(Object.entries(v).filter(([a]) => acao(a))),
  perfis: v => v.map(p => ({ ...PERFIL, ...p })),
};
const mesmoTipo = k => v => typeof v === typeof PADRAO[k] && (typeof v !== 'number' || Number.isInteger(v) && v >= 0);
const vale = ([k, v]) => Object.hasOwn(PADRAO, k) && !FORA.includes(k) && (REGRAS[k] ?? mesmoTipo(k))(v);

function curva(c) {
  if (!objeto(c) || !texto(c.nome) || !Array.isArray(c.bandas) || c.bandas.length !== 9 || !c.bandas.every(b => Number.isInteger(b) && b >= -10 && b <= 10)) return null;
  const nome = nomeLimpo(c.nome);
  return nome ? { nome, bandas: [...c.bandas] } : null;
}

export const escreve = config => JSON.stringify({ app: 'meus-buds', formato: 1, origem: 'web', curvas: config.eq_salvos, preferencias: Object.fromEntries(Object.keys(PADRAO).filter(k => !FORA.includes(k) && !(SO_COM_VALOR.includes(k) && config[k] === null)).map(k => [k, config[k]])) }, null, 2);

export async function le(arquivo) {
  if (arquivo.size > LIMITE) return null;
  let a;
  try { a = JSON.parse(await arquivo.text()); } catch { return null; }
  if (a?.app !== 'meus-buds' || a.formato !== 1) return null;
  const curvas = new Map();
  for (const c of (Array.isArray(a.curvas) ? a.curvas : []).map(curva)) {
    if (!c) continue;
    curvas.delete(c.nome);
    if (curvas.size < CURVAS) curvas.set(c.nome, c);
  }
  const preferencias = ['windows', 'web'].includes(a.origem)
    ? Object.fromEntries(Object.entries(objeto(a.preferencias) ? a.preferencias : {}).filter(vale).map(([k, v]) => [k, AJEITA[k]?.(v) ?? v]))
    : null;
  return { preferencias, curvas: [...curvas.values()] };
}

export const partes = (config, { preferencias, curvas }) => ({ ...preferencias, eq_salvos: [...config.eq_salvos.filter(s => curvas.every(c => c.nome !== s.nome)), ...curvas] });
