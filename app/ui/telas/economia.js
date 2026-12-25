import { $, $$ } from '../nucleo/dom.js';
import { atual, configura, ouve } from '../nucleo/loja.js';
import { age } from '../nucleo/ponte.js';
import { tr } from '../nucleo/idioma.js';

const ITENS = [
  ['ruido', tr('Controle de ruído')], ['voz', tr('Detectar minha voz')], ['volume', tr('Volume adaptativo')], ['espacial', tr('Áudio 360')],
  ['sensor', tr('Gestos de cabeça e postura')], ['sirene', tr('Detectar sirenes'), tr('Por segurança, só desliga se você escolher')],
];
const item = ([id, nome, nota]) => `<label class="linha"><span class="rotulo">${nome}${nota ? `<small>${nota}</small>` : ''}</span><input type="checkbox" role="switch" class="chave" data-item="${id}"></label>`;

export const ECONOMIA = `<section><h2 class="parte">${tr('Economia de bateria')}</h2>
    <div class="linha" id="economizando" hidden><span class="rotulo">${tr('Economizando bateria')}<small></small></span><button type="button" class="botao">${tr('Desligar por agora')}</button></div>
    <b4-chave config="economia_ligada" titulo="${tr('Economizar bateria')}" descricao="${tr('Com pouca carga, desliga o que gasta mais. Tudo volta quando a carga sobe')}"></b4-chave>
    <b4-nivel config="economia_nivel" quando="config.economia_ligada" min="10" max="50" passo="5" formato="%" titulo="${tr('Economizar a partir de')}"></b4-nivel>
    <div id="economia-itens" hidden><p class="nota grupo">${tr('O que desligar')}</p>${ITENS.map(item).join('')}</div></section>`;

export function ligaEconomia(el) {
  const aviso = $('#economizando', el), itens = $('#economia-itens', el), chaves = $$('[data-item]', itens);
  $('button', aviso).onclick = () => age('economia:nao');
  chaves.forEach(c => { c.onchange = () => configura({ economia_itens: ITENS.map(([id]) => id).filter(id => id === c.dataset.item ? c.checked : atual().config.economia_itens.includes(id)) }); });
  return ouve(v => {
    aviso.hidden = !v.economia.ativa || !v.fone.sincronizado;
    $('small', aviso).textContent = v.economia.itens && tr('Desligado: {0}', v.economia.itens);
    itens.hidden = !v.config.economia_ligada;
    chaves.forEach(c => { c.checked = v.config.economia_itens.includes(c.dataset.item); });
  });
}
