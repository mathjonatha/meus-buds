import { PAGINA } from './projeto.js';

const ZERO = 'k'.charCodeAt(0), LETRAS = /^[a-u]{9}$/;
export const NOME_MAXIMO = 24;
export const nomeLimpo = t => t.replace(/[\p{C}]/gu, '').trim().slice(0, NOME_MAXIMO);

export const partesDaCurva = ({ nome, bandas }) => `curva=${String.fromCharCode(...bandas.map(b => ZERO + b))}&nome=${encodeURIComponent(nome)}`;
export const linkDaCurva = c => `${PAGINA}#${partesDaCurva(c)}`;
export const linkDoApp = c => `meusbuds:${partesDaCurva(c)}`;

export function leCurva(texto) {
  const achou = /curva=[^\s]*/.exec(texto ?? '');
  if (!achou) return null;
  const p = new URLSearchParams(achou[0]), letras = p.get('curva');
  if (!LETRAS.test(letras)) return null;
  const nome = nomeLimpo(p.get('nome') ?? '');
  return { nome, bandas: [...letras].map(c => c.charCodeAt(0) - ZERO) };
}
