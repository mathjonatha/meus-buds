import { tr } from '../nucleo/idioma.js';

export const DAQUI = `<section><h2 class="parte">${tr('Ajustes deste computador')}</h2>
  <b4-chave config="daqui_ligado" titulo="${tr('Usar ajustes próprios aqui')}" descricao="${tr('Entram quando o som vem para este computador. Cada aparelho guarda os seus')}"></b4-chave>
  <b4-menu config="daqui_modo" quando="config.daqui_ligado" opcoes="daqui_modo" titulo="${tr('Modo de ruído')}"></b4-menu>
  <b4-menu config="daqui_eq" quando="config.daqui_ligado" opcoes="daqui_eq" titulo="${tr('Equalizador')}"></b4-menu></section>`;
