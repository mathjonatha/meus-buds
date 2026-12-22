import { $ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age } from '../nucleo/ponte.js';
import { notaDoLugar, ondeEsta } from '../sistema/componentes/rota/rota.js';
import { AUSENTE_PROPRIO } from '../nucleo/plataforma.js';
import { abreBusca } from './buscar.js';

export const classe = 'inicio';
export const html = `
<div class="palco">
  <b4-campo></b4-campo>
  <b4-bateria lado="e"></b4-bateria>
  <b4-fone3d></b4-fone3d>
  <b4-bateria lado="d"></b4-bateria>
  <div class="comando">
    <b4-segmento campo="modo" opcoes="modos" grande aria-label="Modo de ruído"></b4-segmento>
    <div class="pilha"><b4-nivel solto campo="nivel_anc" quando="modo=1" titulo="Intensidade do ANC"></b4-nivel>
    <b4-nivel solto campo="volume_ambiente" quando="modo=2" titulo="Volume do ambiente"></b4-nivel>
    <b4-nivel solto campo="nivel_adaptativo" quando="modo=3" titulo="Resposta adaptativa"></b4-nivel></div>
  </div>
  <div class="ausente" hidden><h1></h1><p class="apagado"></p><div class="acoes"></div></div>
</div>
<div class="rodape">
  <section><h2>Áudio em</h2><div><p class="valor" id="host"></p><p class="nota" id="host-nota"></p></div><button class="elo" id="trazer"></button></section>
  <section><h2>Equalizador</h2><b4-equalizador mini></b4-equalizador><b4-menu campo="eq" opcoes="eq" aria-label="Equalizador"></b4-menu></section>
  <section><h2>Perfil ativo</h2><p class="valor" id="perfil"></p><button class="elo" data-ir="automacao">Ver perfis</button></section>
  <section><h2>Estojo</h2><b4-bateria lado="c" pequena></b4-bateria><button class="elo" id="buscar">Achar meus fones</button></section>
</div>`;

const AUSENTE = {
  sem_bluetooth: ['O Bluetooth está desligado', 'Ligue para encontrar seus fones.', [['ligar_bluetooth', 'Ligar Bluetooth']]],
  nao_pareado: ['Pareie os fones primeiro', 'Com os fones no estojo aberto, segure o botão de trás por 3 segundos e adicione nas configurações do Windows.', [['abrir:ms-settings:bluetooth', 'Abrir configurações'], ['tentar', 'Procurar de novo']]],
  desconectado: ['Fones desconectados', 'Tire-os do estojo perto do computador.', [['conectar', 'Conectar agora']]],
  ocupado: ['Outro programa está usando os fones', 'Feche o GalaxyBudsClient ou o app da Samsung. O app tenta de novo sozinho.', [['tentar', 'Tentar agora']]],
  ...AUSENTE_PROPRIO,
};

export function liga(el) {
  $('#trazer', el).onclick = () => age('trazer');
  $('#buscar', el).onclick = abreBusca;
  const aus = $('.ausente', el);
  aus.onclick = e => { const a = e.target.dataset.acao; if (a) age(a); };
  let antes;
  return ouve(v => {
    const onde = ondeEsta(v), aqui = onde === 'Este computador', t = $('#trazer', el);
    $('#host', el).textContent = onde;
    $('#host-nota', el).textContent = notaDoLugar(v);
    t.disabled = aqui || v.chamando || onde === 'Nenhum' && v.situacao !== 'desconectado';
    t.textContent = v.chamando ? 'Conectando…' : aqui ? 'Já está aqui' : 'Trazer para cá';
    $('#perfil', el).textContent = v.perfil ?? 'Nenhum';
    $('#buscar', el).disabled = !v.fone.sincronizado;
    let a = AUSENTE[v.situacao];
    if (v.situacao === 'desconectado' && v.perto) a = ['Seus fones estão por perto', v.perto.em_uso ? 'Em uso em outro aparelho.' : 'Prontos para conectar.', a[2]];
    aus.hidden = !a;
    const chave = JSON.stringify(a) + v.chamando;
    if (a && chave !== antes) {
      $('h1', aus).textContent = a[0]; $('p', aus).textContent = a[1];
      $('.acoes', aus).replaceChildren(...a[2].map(([acao, texto], i) => Object.assign(document.createElement('button'), { className: 'botao' + (i ? '' : ' cheio'), textContent: v.chamando ? 'Conectando…' : texto, disabled: v.chamando })));
      [...$('.acoes', aus).children].forEach((b, i) => { b.dataset.acao = a[2][i][0]; });
    }
    antes = chave;
  });
}
