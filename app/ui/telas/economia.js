import { $ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age } from '../nucleo/ponte.js';
import { tr } from '../nucleo/idioma.js';

export const ECONOMIA = `<section><h2 class="parte">${tr('Economia de bateria')}</h2>
    <div class="linha" id="economizando" hidden><span class="rotulo">${tr('Economizando bateria')}<small></small></span><button type="button" class="botao">${tr('Desligar por agora')}</button></div>
    <b4-chave config="economia_ligada" titulo="${tr('Economizar bateria')}" descricao="${tr('Com pouca carga, desliga o que gasta mais. Tudo volta quando a carga sobe')}"></b4-chave>
    <b4-nivel config="economia_nivel" quando="config.economia_ligada" min="10" max="50" passo="5" formato="%" titulo="${tr('Economizar a partir de')}"></b4-nivel>
    <b4-marcas config="economia_itens" quando="config.economia_ligada" opcoes="economia" titulo="${tr('O que desligar')}"></b4-marcas></section>`;

export function ligaEconomia(el) {
  const aviso = $('#economizando', el);
  $('button', aviso).onclick = () => age('economia:nao');
  return ouve(v => {
    aviso.hidden = !v.economia.ativa || !v.fone.sincronizado;
    $('small', aviso).textContent = v.economia.itens && tr('Desligado: {0}', v.economia.itens);
  });
}
