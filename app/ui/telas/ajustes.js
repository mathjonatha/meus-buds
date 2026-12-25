import { PAGINAS_PROPRIAS, WEB } from '../nucleo/plataforma.js';
import { $ } from '../nucleo/dom.js';
import { IDIOMA, IDIOMAS, tr, trocaIdioma } from '../nucleo/idioma.js';
import { APLICATIVO } from './aplicativo.js';
import { AVISOS } from './avisos.js';
import { CABECA_E_VOZ, HASTE, TECLADO } from './controles.js';
import { CUIDADOS } from './cuidados.js';
import { abaDePaginas } from './paginas.js';
import { SOBRE } from './sobre.js';

const ACESSO = WEB ? {} : { acesso: (await import('./acesso.js')).ACESSO };

const LINGUA = {
  html: `<label class="linha idioma"><span class="rotulo">${tr('Idioma')}</span><select>${IDIOMAS.map(([id, nome]) => `<option value="${id}" lang="${id}">${nome}</option>`).join('')}</select></label>`,
  liga(el) {
    const lista = $('.idioma select', el);
    lista.value = IDIOMA;
    lista.onchange = () => { lista.disabled = true; trocaIdioma(lista.value); };
  },
};

export const { classe, html, liga } = abaDePaginas(tr('Ajustes'), [
  [tr('Controles'), ['haste', 'cabeca', 'atalhos']],
  [tr('Geral'), ['avisos', ...WEB ? ['navegador'] : [], 'aplicativo', ...Object.keys(ACESSO), 'cuidados', 'sobre']],
], { haste: HASTE, cabeca: CABECA_E_VOZ, atalhos: TECLADO, avisos: AVISOS, aplicativo: APLICATIVO, ...ACESSO, cuidados: CUIDADOS, sobre: SOBRE, ...PAGINAS_PROPRIAS }, LINGUA);
