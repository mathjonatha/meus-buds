import { grava, le } from './guarda.js';
import { emite } from './sinais.js';

const DIAS = 7 * 86_400, INTERVALO = 30 * 60;
const lista = le('bateria') ?? [];

export const historico = () => lista;
export function anota(f) {
  if (!f.sincronizado || f.bateria_e == null && f.bateria_d == null) return;
  const t = Math.floor(Date.now() / 1000), a = { t, e: f.bateria_e, d: f.bateria_d, c: f.bateria_estojo }, u = lista.at(-1);
  if (u && u.e === a.e && u.d === a.d && u.c === a.c && t - u.t < INTERVALO) return;
  lista.push(a);
  while (t - lista[0].t > DIAS) lista.shift();
  grava('bateria', lista);
  emite('historico', lista);
}
