import { guardaLingua, lingua } from './lingua.js';

export const IDIOMAS = [['pt', 'Português', 'pt-BR'], ['en', 'English', 'en-US'], ['es', 'Español', 'es-419']];
const pedida = await lingua().catch(() => null);
const existe = id => IDIOMAS.some(([x]) => x === id);
export const IDIOMA = [pedida, ...navigator.languages.map(l => l.split('-')[0])].find(existe) ?? 'en';
export const REGIAO = IDIOMAS.find(([id]) => id === IDIOMA)[2];
const traz = () => fetch(new URL(`../idiomas/${IDIOMA}.json`, import.meta.url)).then(r => r.json());
const frases = IDIOMA === 'pt' ? {} : await traz().catch(traz).catch(() => ({}));

export const tr = (frase, ...partes) => partes.reduce((s, p, i) => s.replaceAll(`{${i}}`, p), frases[frase] ?? frase);
export async function trocaIdioma(id) {
  await guardaLingua(id);
  sessionStorage.setItem('volta', 'ajustes');
  location.reload();
}

const ATRIBUTOS = ['aria-label', 'titulo', 'descricao', 'title', 'placeholder'];
document.documentElement.lang = REGIAO;
if (IDIOMA !== 'pt') {
  document.title = tr(document.title);
  const fim = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT | NodeFilter.SHOW_ELEMENT);
  for (let n = fim.nextNode(); n; n = fim.nextNode()) {
    if (n.nodeType === 3) { const s = n.data.trim(); if (frases[s]) n.data = n.data.replace(s, frases[s]); continue; }
    for (const a of ATRIBUTOS) if (n.hasAttribute(a)) n.setAttribute(a, tr(n.getAttribute(a)));
  }
}
