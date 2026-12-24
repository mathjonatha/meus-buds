import { PAGINAS_PROPRIAS, WEB } from '../nucleo/plataforma.js';
import { tr } from '../nucleo/idioma.js';
import { APLICATIVO } from './aplicativo.js';
import { AVISOS } from './avisos.js';
import { CABECA_E_VOZ, HASTE, TECLADO } from './controles.js';
import { CUIDADOS } from './cuidados.js';
import { abaDePaginas } from './paginas.js';
import { SOBRE } from './sobre.js';

export const { classe, html, liga } = abaDePaginas(tr('Ajustes'), [
  [tr('Controles'), ['haste', 'cabeca', 'atalhos']],
  [tr('Geral'), ['avisos', ...WEB ? ['navegador'] : [], 'aplicativo', 'cuidados', 'sobre']],
], { haste: HASTE, cabeca: CABECA_E_VOZ, atalhos: TECLADO, avisos: AVISOS, aplicativo: APLICATIVO, cuidados: CUIDADOS, sobre: SOBRE, ...PAGINAS_PROPRIAS });
