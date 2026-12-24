import { $ } from '../nucleo/dom.js';
import { chama } from '../nucleo/ponte.js';
import { WEB } from '../nucleo/plataforma.js';
import { ligaPreferencias, PREFERENCIAS } from './preferencias.js';
import { IDIOMA, IDIOMAS, tr, trocaIdioma } from '../nucleo/idioma.js';

export const APLICATIVO = {
  titulo: tr('Aplicativo'), resumo: () => tr('Aparência, idioma e preferências'),
  html: `<section>
    <b4-menu config="tema" opcoes="temas" titulo="${tr('Tema')}"></b4-menu>
    <b4-menu amostra config="cor" opcoes="cores" titulo="${tr('Cor de destaque')}"></b4-menu>
    <b4-menu config="cor_fone" opcoes="cores_fone" titulo="${tr('Cor do fone')}"></b4-menu>
    <label class="linha idioma"><span class="rotulo">${tr('Idioma')}</span><select>${IDIOMAS.map(([id, nome]) => `<option value="${id}" lang="${id}">${nome}</option>`).join('')}</select></label></section>
  ${WEB ? '' : `<section><h2 class="parte">${tr('Funcionamento')}</h2>
    <b4-chave config="iniciar_com_windows" titulo="${tr('Iniciar com o Windows')}" descricao="${tr('Abre direto na bandeja')}"></b4-chave>
    <b4-chave config="fechar_para_bandeja" titulo="${tr('Continuar na bandeja ao fechar')}" descricao="${tr('Necessário para avisos, perfis e atalhos')}"></b4-chave></section>`}
  <section><h2 class="parte">${tr('Exportar e importar')}</h2>${PREFERENCIAS}</section>`,
  liga(el) {
    const idioma = $('.idioma select', el);
    idioma.value = IDIOMA;
    idioma.onchange = () => { idioma.disabled = true; trocaIdioma(idioma.value); };
    if (!WEB) chama('cor_do_windows', { escuro: true }).then(x => { if (x) el.style.setProperty('--cor-do-windows', x); });
    ligaPreferencias(el);
  },
};
