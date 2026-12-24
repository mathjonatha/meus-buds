import { $, $$ } from '../nucleo/dom.js';
import { ligaEnsino } from './ensino.js';
import { ouve } from '../nucleo/loja.js';
import { FORA_DAS_ACOES, NOTA_DOS_ATALHOS } from '../nucleo/plataforma.js';
import { nomeDaAcao } from '../nucleo/textos.js';
import { age, escuta } from '../nucleo/ponte.js';
import { tr } from '../nucleo/idioma.js';

const toque = (campo, titulo, descricao, gesto) => `<b4-chave campo="${campo}" titulo="${titulo}" descricao="${descricao}" data-gesto="${gesto}"></b4-chave>`;
const LEGENDAS = { 1: tr('Aperte as laterais uma vez'), 2: tr('Aperte as laterais duas vezes'), 3: tr('Aperte as laterais três vezes'), segura: tr('Aperte as laterais e segure'), desliza: tr('Deslize o dedo pela lateral') };
const ATALHOS = [['ruido', tr('Alternar ruído')], ['modo:1', tr('Ligar ANC')], ['modo:2', tr('Ligar som ambiente')], ['trazer', tr('Trazer áudio para cá')], ['microfone', tr('Silenciar microfone')], ['ouvir', tr('Ouvir pelo microfone')], ['eq', tr('Próximo equalizador')], ['conversa', tr('Detectar minha voz')], ['painel', tr('Abrir painel rápido')]].filter(([a]) => !FORA_DAS_ACOES.includes(a)).map(([a, t]) => [a, nomeDaAcao(a) || t]);

const DEMONSTRA = `<div class="toques">
  <figure><b4-fone3d cena="gesto"></b4-fone3d><figcaption class="nota">${tr('Aperte as laterais da haste')}</figcaption><div class="demonstra">${[[1, '1×'], [2, '2×'], [3, '3×'], ['segura', tr('Segurar')], ['desliza', tr('Deslizar')]].map(([g, t]) => `<button type="button" data-faz="${g}" aria-label="${LEGENDAS[g]}">${t}</button>`).join('')}<button type="button" class="elo" data-faz="todos">${tr('Demonstrar todos')}</button></div></figure>
  <section>
    ${toque('toque_um', tr('Apertar uma vez'), tr('Tocar ou pausar'), 1)}
    ${toque('toque_dois', tr('Apertar duas vezes'), tr('Próxima faixa'), 2)}
    ${toque('toque_tres', tr('Apertar três vezes'), tr('Faixa anterior'), 3)}
    ${toque('toque_deslizar', tr('Deslizar na haste'), tr('Para cima e para baixo, muda o volume'), 'desliza')}
    ${toque('toque_dois_chamada', tr('Apertar duas vezes em chamadas'), tr('Atender ou encerrar'), 2)}
    ${toque('toque_segurar_chamada', tr('Segurar em chamadas'), tr('Recusar'), 'segura')}
  </section>
</div>
<section>
  <b4-chave campo="toque_segurar" titulo="${tr('Apertar e segurar')}" data-gesto="segura"></b4-chave>
  <div class="duas">
    <div><b4-menu campo="acao_e" quando="toque_segurar" opcoes="segurar_e" titulo="${tr('Lado esquerdo')}"></b4-menu>
      <b4-ciclo campo="ciclo_e" quando="acao_e=2" titulo="${tr('Alternar entre')}"></b4-ciclo>
      <b4-acao config="segurar_e" quando="acao_e=5" titulo="${tr('Ação do lado esquerdo')}"></b4-acao></div>
    <div><b4-menu campo="acao_d" quando="toque_segurar" opcoes="segurar_d" titulo="${tr('Lado direito')}"></b4-menu>
      <b4-ciclo campo="ciclo_d" quando="acao_d=2" titulo="${tr('Alternar entre')}"></b4-ciclo>
      <b4-acao config="segurar_d" quando="acao_d=6" titulo="${tr('Ação do lado direito')}"></b4-acao></div>
  </div>
</section>`;
const CABECA = `<section>
    <b4-chave config="gestos_cabeca" titulo="${tr('Usar sim e não')}" descricao="${tr('Liga o sensor de movimento, que gasta um pouco mais de bateria')}"></b4-chave>
    <div class="cabecas">
      <div data-g="sim"><svg viewBox="0 0 120 120" class="sim" aria-hidden="true"><path d="M44 104V88c-14-6-20-18-20-32 0-22 15-36 35-36 21 0 33 14 33 30l8 16c1 3-1 4-4 4h-4v10c0 6-4 8-9 8h-9v16Z"/><path class="on" d="M53 50v22a4 4 0 0 0 8 0V50a4 4 0 0 0-8 0Z"/></svg><b>${tr('Sim')}</b><b4-acao solto config="gesto_sim" titulo="${tr('Ação do sim')}"></b4-acao></div>
      <div data-g="nao"><svg viewBox="0 0 120 120" class="nao" aria-hidden="true"><path d="M48 104V90c-12-5-19-17-19-34 0-22 13-36 31-36s31 14 31 36c0 17-7 29-19 34v14Z"/><path class="on" d="M25 52v18a3.500 3.500 0 0 0 7 0V52a3.500 3.500 0 0 0-7 0ZM88 52v18a3.500 3.500 0 0 0 7 0V52a3.500 3.500 0 0 0-7 0Z"/></svg><b>${tr('Não')}</b><b4-acao solto config="gesto_nao" titulo="${tr('Ação do não')}"></b4-acao></div>
    </div>
    <div class="linha"><span class="rotulo nota" id="teste-texto">${tr('Teste sem executar nada')}</span><button class="botao" id="teste">${tr('Testar gestos')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Ensinar meus movimentos')}<small id="ensino-texto"></small></span><button class="elo" id="esquecer">${tr('Voltar ao padrão')}</button><button class="botao" id="ensinar">${tr('Ensinar')}</button></div>
  </section>
  <section><h2 class="parte">${tr('Voz')}</h2>
    <b4-chave campo="comandos_voz" titulo="${tr('Comandos de voz')}" descricao="${tr('Reconhecidos pelo próprio fone, no idioma instalado nele')}"></b4-chave>
    <b4-chave campo="falar_sem_parar" titulo="${tr('Falar sem interrupção')}" descricao="${tr('Recurso de voz da Samsung. Pode não ter efeito no computador')}"></b4-chave>
    <b4-chave campo="bixby" titulo="${tr('Oi, Bixby como gatilho')}" descricao="${tr('Executa a ação abaixo em vez de abrir a Bixby')}"></b4-chave>
    <b4-menu campo="bixby_idioma" quando="bixby" opcoes="bixby" titulo="${tr('Idioma')}"></b4-menu>
    <b4-acao config="bixby_acao" quando="bixby" titulo="${tr('Ação')}"></b4-acao>
  </section>`;

function ligaHaste(el) {
  const fone = $('b4-fone3d', el), legenda = $('figcaption', el);
  el.onpointerover = e => {
    const g = e.target.closest('[data-gesto]');
    if (!g || g.contains(e.relatedTarget)) return;
    const n = g.dataset.gesto;
    if ($('.demonstra .faz', el)) return;
    fone.gesto(+n || n);
    legenda.textContent = LEGENDAS[n];
  };
  let fila;
  const DURA = { 1: 440, 2: 780, 3: 1120, segura: 1700, desliza: 1900 }, passos = Object.keys(LEGENDAS);
  const demonstra = (g, resto = []) => {
    clearTimeout(fila);
    fone.gesto(+g || g); legenda.textContent = LEGENDAS[g];
    $$('[data-faz]', el).forEach(b => b.classList.toggle('faz', b.dataset.faz === g));
    fila = setTimeout(() => resto.length ? demonstra(resto[0], resto.slice(1)) : $$('.faz', el).forEach(b => b.classList.remove('faz')), DURA[g] + (resto.length ? 700 : 250));
  };
  $('.demonstra', el).onclick = e => {
    const g = e.target.dataset.faz;
    if (g === 'todos') demonstra(passos[0], passos.slice(1)); else if (g) demonstra(g);
  };
  return () => { el.onpointerover = null; clearTimeout(fila); };
}
function ligaCabeca(el) {
  const texto = $('#teste-texto', el), botao = $('#teste', el);
  let tempo;
  const mostra = (t, livre) => { texto.textContent = t; botao.disabled = !livre; };
  botao.onclick = () => { age('testar_cabeca'); mostra(tr('Faça sim ou não com a cabeça…'), false); tempo = setTimeout(() => mostra(tr('Nenhum gesto reconhecido. Tente mais amplo.'), true), 10_000); };
  const gesto = escuta('gesto', d => {
    const c = $(`[data-g=${d.sim ? 'sim' : 'nao'}]`, el);
    c.classList.remove('vai'); void c.offsetWidth; c.classList.add('vai');
    if (botao.disabled) { clearTimeout(tempo); mostra(d.sim ? tr('Reconheci um sim') : tr('Reconheci um não'), true); }
  });
  const solta = ouve(v => { if (!v.fone.sincronizado) botao.disabled = true; else if (texto.textContent === tr('Teste sem executar nada')) botao.disabled = false; });
  const ensino = ligaEnsino(el);
  return () => { ensino(); clearTimeout(tempo); solta(); gesto.then(f => f()); };
}

export const HASTE = { titulo: tr('Toques na haste'), resumo: () => tr('Apertar, segurar e deslizar'), html: DEMONSTRA, liga: ligaHaste };
export const CABECA_E_VOZ = { titulo: tr('Cabeça e voz'), resumo: () => tr('Gestos de sim e não, comandos de voz'), html: CABECA, liga: ligaCabeca };
export const TECLADO = {
  titulo: tr('Atalhos do teclado'), resumo: () => tr('As combinações que você escolher'),
  html: `<section>${NOTA_DOS_ATALHOS && `<p class="nota">${NOTA_DOS_ATALHOS}</p>`}<div class="duas"><div>${ATALHOS.slice(0, Math.ceil(ATALHOS.length / 2)).map(a => `<b4-atalho acao="${a[0]}" titulo="${a[1]}"></b4-atalho>`).join('')}</div><div>${ATALHOS.slice(Math.ceil(ATALHOS.length / 2)).map(a => `<b4-atalho acao="${a[0]}" titulo="${a[1]}"></b4-atalho>`).join('')}</div></div></section>`,
};
