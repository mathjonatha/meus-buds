import { Cena } from './cena.js';
import { tr } from '../../../nucleo/idioma.js';

const livres = [], todas = [];

export async function pega() {
  const pronta = livres.pop();
  if (pronta) return pronta;
  const tela = document.createElement('canvas');
  tela.setAttribute('role', 'img'); tela.setAttribute('aria-label', tr('Seus fones em 3D'));
  const c = new Cena(tela);
  tela.addEventListener('webglcontextrestored', () => { c.ilumina(); c.voltou?.(); });
  await c.abre();
  todas.push(c);
  return c;
}
export function devolve(c) { c.voltou = null; livres.push(c); }
export const aquece = () => Promise.all(todas.map(c => c.aquece()));
