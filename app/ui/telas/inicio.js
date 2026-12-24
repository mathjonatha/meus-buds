import { $ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age } from '../nucleo/ponte.js';
import { AQUI, NENHUM, nomeDoLugar, notaDoLugar, ondeEsta } from '../sistema/componentes/rota/rota.js';
import { AUSENTE_PROPRIO } from '../nucleo/plataforma.js';
import { abreBusca } from './buscar.js';
import { ligaPerfil } from './perfil_rapido.js';
import { tr } from '../nucleo/idioma.js';

export const classe = 'inicio';
export const html = `
<div class="palco">
  <b4-campo></b4-campo>
  <b4-bateria lado="e"></b4-bateria>
  <b4-fone3d></b4-fone3d>
  <b4-bateria lado="d"></b4-bateria>
  <div class="comando">
    <b4-segmento campo="modo" opcoes="modos" grande aria-label="${tr('Modo de ruído')}"></b4-segmento>
    <div class="pilha"><b4-nivel solto campo="nivel_anc" quando="modo=1" titulo="${tr('Intensidade do ANC')}"></b4-nivel>
    <b4-nivel solto campo="volume_ambiente" quando="modo=2" titulo="${tr('Volume do ambiente')}"></b4-nivel>
    <b4-nivel solto campo="nivel_adaptativo" quando="modo=3" titulo="${tr('Resposta adaptativa')}"></b4-nivel></div>
  </div>
  <div class="ausente" hidden><h1></h1><p class="apagado"></p><div class="acoes"></div></div>
</div>
<div class="rodape">
  <section><h2>${tr('Áudio em')}</h2><div><p class="valor" id="host"></p><p class="nota" id="host-nota"></p></div><button class="elo" id="trazer"></button></section>
  <section><h2>${tr('Equalizador')}</h2><b4-equalizador mini></b4-equalizador><b4-menu campo="eq" opcoes="eq" aria-label="${tr('Equalizador')}"></b4-menu></section>
  <section><h2>${tr('Perfil')}</h2><select id="perfil" aria-label="${tr('Perfil')}"></select><button class="elo" data-ir="som/perfis">${tr('Ver perfis')}</button></section>
  <section><h2>${tr('Estojo')}</h2><b4-bateria lado="c" pequena></b4-bateria><button class="elo" id="buscar">${tr('Achar meus fones')}</button></section>
</div>`;

const AUSENTE = {
  sem_bluetooth: [tr('O Bluetooth está desligado'), tr('Ligue para encontrar seus fones.'), [['ligar_bluetooth', tr('Ligar Bluetooth')]]],
  nao_pareado: [tr('Pareie os fones primeiro'), tr('Com os fones no estojo aberto, segure o botão de trás por 3 segundos e adicione nas configurações do Windows.'), [['abrir:ms-settings:bluetooth', tr('Abrir configurações')], ['tentar', tr('Procurar de novo')]]],
  desconectado: [tr('Fones desconectados'), tr('Tire-os do estojo perto do computador.'), [['conectar', tr('Conectar agora')]]],
  ocupado: [tr('Outro programa está usando os fones'), tr('Feche-o e tente novamente. Pode ser a versão web do Meus Buds, aberta no navegador.'), [['tentar', tr('Tentar agora')]]],
  ...AUSENTE_PROPRIO,
};

export function liga(el) {
  $('#trazer', el).onclick = () => age('trazer');
  $('#buscar', el).onclick = abreBusca;
  const aus = $('.ausente', el), mostraPerfil = ligaPerfil($('#perfil', el));
  aus.onclick = e => { const a = e.target.dataset.acao; if (a) age(a); };
  let antes;
  return ouve(v => {
    const onde = ondeEsta(v), aqui = onde === AQUI, t = $('#trazer', el);
    $('#host', el).textContent = nomeDoLugar(v);
    $('#host-nota', el).textContent = notaDoLugar(v);
    t.disabled = aqui || v.chamando || onde === NENHUM && v.situacao !== 'desconectado';
    t.textContent = v.chamando ? tr('Conectando…') : aqui ? tr('Já está aqui') : tr('Trazer para cá');
    mostraPerfil(v);
    $('#buscar', el).disabled = !v.fone.sincronizado;
    let a = AUSENTE[v.situacao];
    if (v.situacao === 'desconectado' && v.perto) a = [tr('Seus fones estão por perto'), v.perto.em_uso ? tr('Em uso em outro aparelho.') : tr('Prontos para conectar.'), a[2]];
    aus.hidden = !a;
    const chave = JSON.stringify(a) + v.chamando;
    if (a && chave !== antes) {
      $('h1', aus).textContent = a[0]; $('p', aus).textContent = a[1];
      $('.acoes', aus).replaceChildren(...a[2].map(([acao, texto], i) => Object.assign(document.createElement('button'), { className: 'botao' + (i ? '' : ' cheio'), textContent: v.chamando ? tr('Conectando…') : texto, disabled: v.chamando })));
      [...$('.acoes', aus).children].forEach((b, i) => { b.dataset.acao = a[2][i][0]; });
    }
    antes = chave;
  });
}
