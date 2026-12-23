import { $ } from '../nucleo/dom.js';
import { recado } from '../sistema/componentes/recado/recado.js';
import { tr } from '../nucleo/idioma.js';

const chama = async (nome, dados) => (await import('../nucleo/ponte.js')).chama(nome, dados);

export const PREFERENCIAS = `<div class="linha"><span class="rotulo">${tr('Exportar preferências')}<small>${tr('Salva em um arquivo as curvas, os perfis e as escolhas do app')}</small></span><button class="botao" id="exportar">${tr('Exportar')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Importar preferências')}<small>${tr('Traz de um arquivo feito aqui ou em outro aparelho')}</small></span><button class="botao" id="importar">${tr('Importar')}</button></div>`;

function confirma(tipo) {
  const d = document.createElement('dialog');
  d.className = 'importa';
  d.innerHTML = `<h1>${tr('Importar estas preferências?')}</h1><p>${tipo === 'curvas' ? tr('Este arquivo veio de outro tipo de aparelho. Só as curvas serão trazidas.') : tr('As escolhas deste app serão trocadas pelas do arquivo, e as curvas serão somadas às suas. Use só um arquivo que você mesmo exportou.')}</p>
    <div class="fim"><button type="button" class="botao" id="i-nao">${tr('Cancelar')}</button><button type="button" class="botao cheio" id="i-sim">${tr('Importar')}</button></div>`;
  document.body.append(d);
  let sim = false;
  $('#i-nao', d).onclick = () => d.close();
  $('#i-sim', d).onclick = () => { sim = true; d.close(); };
  d.onclose = async () => {
    d.remove();
    if (!sim) return chama('descartar_preferencias');
    await chama('importar_preferencias');
    recado(tr('Preferências importadas'));
  };
  d.showModal();
}

export function ligaPreferencias(el) {
  $('#exportar', el).onclick = async () => {
    const salvou = await chama('exportar_preferencias', { nome: `meus-buds-${new Date().toLocaleDateString('sv')}.json` });
    if (salvou === true) recado(tr('Preferências exportadas'));
    else if (salvou === false) recado(tr('Não foi possível salvar o arquivo.'), { erro: true });
  };
  $('#importar', el).onclick = async () => {
    const tipo = await chama('escolher_preferencias');
    if (tipo === 'invalido') recado(tr('Este arquivo não é do Meus Buds.'), { erro: true });
    else if (tipo) confirma(tipo);
  };
}
