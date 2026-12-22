import { $, $$ } from '../nucleo/dom.js';
import { ligaEnsino } from './ensino.js';
import { ouve } from '../nucleo/loja.js';
import { FORA_DAS_ACOES, NOTA_DOS_ATALHOS } from '../nucleo/plataforma.js';
import { nomeDaAcao } from '../nucleo/textos.js';
import { age, escuta } from '../nucleo/ponte.js';

const toque = (campo, titulo, descricao, gesto) => `<b4-chave campo="${campo}" titulo="${titulo}" descricao="${descricao}" data-gesto="${gesto}"></b4-chave>`;
const LEGENDAS = { 1: 'Aperte as laterais uma vez', 2: 'Aperte as laterais duas vezes', 3: 'Aperte as laterais três vezes', segura: 'Aperte as laterais e segure', desliza: 'Deslize o dedo pela lateral' };
const ATALHOS = [['ruido', 'Alternar ruído'], ['modo:1', 'Ligar ANC'], ['modo:2', 'Ligar som ambiente'], ['trazer', 'Trazer áudio para cá'], ['microfone', 'Silenciar microfone'], ['ouvir', 'Ouvir pelo microfone'], ['eq', 'Próximo equalizador'], ['conversa', 'Detectar minha voz'], ['painel', 'Abrir painel rápido']].filter(([a]) => !FORA_DAS_ACOES.includes(a)).map(([a, t]) => [a, nomeDaAcao(a) || t]);

export const html = `
<div class="toques">
  <figure><b4-fone3d cena="gesto"></b4-fone3d><figcaption class="nota">Aperte as laterais da haste</figcaption><div class="demonstra">${[[1, '1×'], [2, '2×'], [3, '3×'], ['segura', 'Segurar'], ['desliza', 'Deslizar']].map(([g, t]) => `<button type="button" data-faz="${g}" aria-label="${LEGENDAS[g]}">${t}</button>`).join('')}<button type="button" class="elo" data-faz="todos">Demonstrar todos</button></div></figure>
  <section><h1>Toques na haste</h1>
    ${toque('toque_um', 'Apertar uma vez', 'Tocar ou pausar', 1)}
    ${toque('toque_dois', 'Apertar duas vezes', 'Próxima faixa', 2)}
    ${toque('toque_tres', 'Apertar três vezes', 'Faixa anterior', 3)}
    ${toque('toque_deslizar', 'Deslizar na haste', 'Para cima e para baixo, muda o volume', 'desliza')}
    ${toque('toque_dois_chamada', 'Apertar duas vezes em chamadas', 'Atender ou encerrar', 2)}
    ${toque('toque_segurar_chamada', 'Segurar em chamadas', 'Recusar', 'segura')}
  </section>
</div>
<section><h1>Apertar e segurar</h1>
  <b4-chave campo="toque_segurar" titulo="Apertar e segurar" data-gesto="segura"></b4-chave>
  <div class="duas">
    <div><b4-menu campo="acao_e" quando="toque_segurar" opcoes="segurar_e" titulo="Lado esquerdo"></b4-menu>
      <b4-ciclo campo="ciclo_e" quando="acao_e=2" titulo="Alternar entre"></b4-ciclo>
      <b4-acao config="segurar_e" quando="acao_e=5" titulo="Ação do lado esquerdo"></b4-acao></div>
    <div><b4-menu campo="acao_d" quando="toque_segurar" opcoes="segurar_d" titulo="Lado direito"></b4-menu>
      <b4-ciclo campo="ciclo_d" quando="acao_d=2" titulo="Alternar entre"></b4-ciclo>
      <b4-acao config="segurar_d" quando="acao_d=6" titulo="Ação do lado direito"></b4-acao></div>
  </div>
</section>
<div class="duas">
  <section><h1>Gestos de cabeça</h1>
    <b4-chave config="gestos_cabeca" titulo="Usar sim e não" descricao="Liga o sensor de movimento, que gasta um pouco mais de bateria"></b4-chave>
    <div class="cabecas">
      <div data-g="sim"><svg viewBox="0 0 120 120" class="sim" aria-hidden="true"><path d="M44 104V88c-14-6-20-18-20-32 0-22 15-36 35-36 21 0 33 14 33 30l8 16c1 3-1 4-4 4h-4v10c0 6-4 8-9 8h-9v16Z"/><path class="on" d="M53 50v22a4 4 0 0 0 8 0V50a4 4 0 0 0-8 0Z"/></svg><b>Sim</b><b4-acao solto config="gesto_sim" titulo="Ação do sim"></b4-acao></div>
      <div data-g="nao"><svg viewBox="0 0 120 120" class="nao" aria-hidden="true"><path d="M48 104V90c-12-5-19-17-19-34 0-22 13-36 31-36s31 14 31 36c0 17-7 29-19 34v14Z"/><path class="on" d="M25 52v18a3.500 3.500 0 0 0 7 0V52a3.500 3.500 0 0 0-7 0ZM88 52v18a3.500 3.500 0 0 0 7 0V52a3.500 3.500 0 0 0-7 0Z"/></svg><b>Não</b><b4-acao solto config="gesto_nao" titulo="Ação do não"></b4-acao></div>
    </div>
    <div class="linha"><span class="rotulo nota" id="teste-texto">Teste sem executar nada</span><button class="botao" id="teste">Testar gestos</button></div>
    <div class="linha"><span class="rotulo">Ensinar meus movimentos<small id="ensino-texto"></small></span><button class="elo" id="esquecer">Voltar ao padrão</button><button class="botao" id="ensinar">Ensinar</button></div>
  </section>
  <section><h1>Voz</h1>
    <b4-chave campo="comandos_voz" titulo="Comandos de voz" descricao="Reconhecidos pelo próprio fone, no idioma instalado nele"></b4-chave>
    <b4-chave campo="bixby" titulo="Oi, Bixby como gatilho" descricao="Executa a ação abaixo em vez de abrir a Bixby"></b4-chave>
    <b4-menu campo="bixby_idioma" quando="bixby" opcoes="bixby" titulo="Idioma"></b4-menu>
    <b4-acao config="bixby_acao" quando="bixby" titulo="Ação"></b4-acao>
  </section>
</div>
<section><h1>Atalhos do teclado</h1>${NOTA_DOS_ATALHOS && `<p class="nota">${NOTA_DOS_ATALHOS}</p>`}<div class="duas"><div>${ATALHOS.slice(0, Math.ceil(ATALHOS.length / 2)).map(a => `<b4-atalho acao="${a[0]}" titulo="${a[1]}"></b4-atalho>`).join('')}</div><div>${ATALHOS.slice(Math.ceil(ATALHOS.length / 2)).map(a => `<b4-atalho acao="${a[0]}" titulo="${a[1]}"></b4-atalho>`).join('')}</div></div></section>`;

export function liga(el) {
  const fone = $('b4-fone3d', el), legenda = $('figcaption', el), texto = $('#teste-texto', el), botao = $('#teste', el);
  el.onpointerover = e => {
    const g = e.target.closest('[data-gesto]');
    if (!g || g.contains(e.relatedTarget)) return;
    const n = g.dataset.gesto;
    if ($('.demonstra .faz', el)) return;
    fone.gesto(+n || n);
    legenda.textContent = LEGENDAS[n];
  };
  let tempo, fila;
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
  const mostra = (t, livre) => { texto.textContent = t; botao.disabled = !livre; };
  botao.onclick = () => { age('testar_cabeca'); mostra('Faça sim ou não com a cabeça…', false); tempo = setTimeout(() => mostra('Nenhum gesto reconhecido. Tente mais amplo.', true), 10_000); };
  const gesto = escuta('gesto', d => {
    const c = $(`[data-g=${d.sim ? 'sim' : 'nao'}]`, el);
    c.classList.remove('vai'); void c.offsetWidth; c.classList.add('vai');
    if (botao.disabled) { clearTimeout(tempo); mostra(d.sim ? 'Reconheci um sim' : 'Reconheci um não', true); }
  });
  const solta = ouve(v => { if (!v.fone.sincronizado) botao.disabled = true; else if (texto.textContent.startsWith('Teste')) botao.disabled = false; });
  const ensino = ligaEnsino(el);
  return () => { ensino(); clearTimeout(tempo); clearTimeout(fila); solta(); gesto.then(f => f()); };
}
