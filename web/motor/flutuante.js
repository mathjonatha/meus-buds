import { corDoFone } from '../nucleo/aparencia.js';
import { atual, ouve } from '../nucleo/loja.js';
import { MODOS } from '../nucleo/textos.js';
import { ligaAtalhos } from './atalhos.js';
import { REGIAO, tr } from '../nucleo/idioma.js';

let janela = null;
export const podeFlutuar = () => 'documentPictureInPicture' in window;

export async function alterna(age) {
  if (janela) return janela.close();
  if (!podeFlutuar()) return;
  janela = await documentPictureInPicture.requestWindow({ width: 360, height: 212 });
  const d = janela.document, raiz = document.documentElement;
  d.title = 'Meus Buds'; d.documentElement.lang = REGIAO;
  for (const f of ['sistema/tokens.css', 'sistema/base.css', 'flutuante.css']) d.head.append(Object.assign(d.createElement('link'), { rel: 'stylesheet', href: new URL(f, document.baseURI).href }));
  d.body.innerHTML = `<main><header><img alt=""><p><b>${tr('Buds4 Pro')}</b><small></small></p></header><div class="cargas"></div><div class="modos" role="radiogroup" aria-label="${tr('Modo de ruído')}">${MODOS.map(([n, t]) => `<button role="radio" data-modo="${n}">${t}</button>`).join('')}</div></main>`;
  d.querySelector('.modos').onclick = e => { const n = e.target.dataset.modo; if (n) age('modo:' + n); };
  ligaAtalhos(age, janela);
  const pinta = v => {
    const f = v.fone;
    d.documentElement.dataset.theme = raiz.dataset.theme ?? ''; d.documentElement.dataset.cor = raiz.dataset.cor ?? '';
    d.querySelector('img').src = new URL(`img/${corDoFone(v)}-e.png`, document.baseURI).href;
    d.querySelector('small').textContent = !f.sincronizado ? tr('Desconectado') : f.multiponto && !f.multiponto.aqui ? tr('Som no outro aparelho') : tr('Som neste computador');
    d.querySelector('.cargas').innerHTML = [['bateria_e', tr('Esquerdo')], ['bateria_estojo', tr('Estojo')], ['bateria_d', tr('Direito')]].map(([k, t]) => `<p style="--n:${f[k] ?? 0}"><strong>${f[k] ?? '–'}${f[k] == null ? '' : '<i>%</i>'}</strong><small>${t}</small></p>`).join('');
    d.querySelectorAll('[data-modo]').forEach(b => { b.disabled = !f.sincronizado; b.setAttribute('aria-checked', f.sincronizado && +b.dataset.modo === f.ajustes.modo); });
  };
  const solta = ouve(pinta);
  pinta(atual());
  janela.addEventListener('pagehide', () => { solta(); janela = null; });
}
