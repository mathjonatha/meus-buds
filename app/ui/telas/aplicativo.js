import { chama } from '../nucleo/ponte.js';
import { WEB } from '../nucleo/plataforma.js';
import { ligaPreferencias, PREFERENCIAS } from './preferencias.js';
import { tr } from '../nucleo/idioma.js';

export const APLICATIVO = {
  titulo: tr('Aplicativo'), resumo: () => tr('Aparência e preferências'),
  html: `<section>
    <b4-menu config="tema" opcoes="temas" titulo="${tr('Tema')}"></b4-menu>
    <b4-menu amostra config="cor" opcoes="cores" titulo="${tr('Cor de destaque')}"></b4-menu>
    <b4-menu config="cor_fone" opcoes="cores_fone" titulo="${tr('Cor do fone')}"></b4-menu></section>
  ${WEB ? '' : `<section><h2 class="parte">${tr('Funcionamento')}</h2>
    <b4-chave config="iniciar_com_windows" titulo="${tr('Iniciar com o Windows')}" descricao="${tr('Abre direto na bandeja')}"></b4-chave>
    <b4-chave config="fechar_para_bandeja" titulo="${tr('Continuar na bandeja ao fechar')}" descricao="${tr('Necessário para avisos, perfis e atalhos')}"></b4-chave></section>`}
  <section><h2 class="parte">${tr('Exportar e importar')}</h2>${PREFERENCIAS}</section>`,
  liga(el) {
    if (!WEB) chama('cor_do_windows', { escuro: true }).then(x => { if (x) el.style.setProperty('--cor-do-windows', x); });
    ligaPreferencias(el);
  },
};
