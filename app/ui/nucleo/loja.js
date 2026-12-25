import { chama, escuta } from './ponte.js';

let visao = null;
const ouvintes = new Set();
const envios = new Set();

export const atual = () => visao;
export const conectado = v => Boolean(v?.fone?.sincronizado);

export function ouve(f) {
  ouvintes.add(f);
  if (visao) f(visao);
  return () => ouvintes.delete(f);
}
export function ouveEnvio(f) {
  envios.add(f);
  return () => envios.delete(f);
}

export const ajusta = (chave, valor) => chama('ajustar', { chave, valor });
export const configura = (partes, passando = false) => chama('configurar', { partes, passando });

function recebe(v) {
  if (!v) return;
  visao = v;
  ouvintes.forEach(f => f(v));
}
const avisa = tipo => d => envios.forEach(f => f(d.chave, tipo, d.texto));

await Promise.all([
  escuta('visao', recebe),
  escuta('enviando', avisa('enviando')),
  escuta('confirmado', avisa('confirmado')),
  escuta('enviado', avisa('enviado')),
  escuta('falhou', avisa('falhou')),
]);
recebe(await chama('visao'));
