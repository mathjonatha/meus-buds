import { chama } from './ponte.js';
import { ouve } from './loja.js';
import { calmo } from './dom.js';

const raiz = document.documentElement;
const escuroNoSistema = matchMedia('(prefers-color-scheme:dark)');
let antes = '';

async function aplica(tema, cor) {
  if (tema) raiz.dataset.theme = tema; else delete raiz.dataset.theme;
  raiz.dataset.cor = cor;
  raiz.style.removeProperty('--cor');
  if (cor !== 'windows') return;
  const escuro = tema ? tema === 'dark' : escuroNoSistema.matches;
  const c = await chama('cor_do_windows', { escuro });
  if (c && raiz.dataset.cor === 'windows') raiz.style.setProperty('--cor', c);
}
function confere(v) {
  const { tema, cor } = v.config, agora = tema + '|' + cor;
  if (agora === antes) return;
  const primeira = !antes;
  antes = agora;
  if (primeira || !document.startViewTransition || calmo.matches || document.hidden) { aplica(tema, cor); return; }
  raiz.classList.add('pinta');
  document.startViewTransition(() => aplica(tema, cor)).finished.finally(() => raiz.classList.remove('pinta'));
}
ouve(confere);
escuroNoSistema.addEventListener('change', () => { antes = ''; });

const PELA_COR = { 359: 'Black', 360: 'White', 361: 'Apricot' };
export const corDoFone = v => v.config.cor_fone !== 'auto' ? v.config.cor_fone : PELA_COR[v.fone.cor] ?? 'Black';
