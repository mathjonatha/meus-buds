import '../sistema/sistema.js';
import '../sistema/componentes/fone3d/fone3d.js';
import '../nucleo/aparencia.js';
import { recado } from '../sistema/componentes/recado/recado.js';
import { $, $$, calmo } from '../nucleo/dom.js';
import { ouve, ouveEnvio } from '../nucleo/loja.js';
import { chama, escuta, janela } from '../nucleo/ponte.js';
import { SITUACOES_PROPRIAS } from '../nucleo/plataforma.js';
import * as inicio from './inicio.js';
import * as som from './som.js';
import * as controles from './controles.js';
import * as automacao from './automacao.js';
import * as ajustes from './ajustes.js';
import { recebeCurva } from './curva.js';
import { tr } from '../nucleo/idioma.js';

const TELAS = { inicio, som, controles, automacao, ajustes }, ORDEM = Object.keys(TELAS);
const area = $('#telas');
let onde = null, solta = null;

function troca(nome) {
  solta?.();
  area.innerHTML = `<div class="tela ${TELAS[nome].classe ?? 'rola'}">${TELAS[nome].html}</div>`;
  solta = TELAS[nome].liga?.(area.firstChild) ?? null;
  onde = nome;
  const nova = area.firstChild;
  setTimeout(() => nova.classList.add('assentada'), 500);
  $$('[data-ir]', $('.barra')).forEach(b => b.dataset.ir === nome ? b.setAttribute('aria-current', 'page') : b.removeAttribute('aria-current'));
}
function vai(nome) {
  if (nome === onde) return;
  document.documentElement.style.setProperty('--lado', ORDEM.indexOf(nome) < ORDEM.indexOf(onde) ? -1 : 1);
  if (onde && document.startViewTransition && !calmo.matches) document.startViewTransition(() => troca(nome)); else troca(nome);
}
document.addEventListener('click', e => {
  const b = e.target.closest('[data-ir],[data-janela]');
  if (b?.dataset.ir) vai(b.dataset.ir);
  if (b?.dataset.janela) janela(b.dataset.janela);
});

const SITUACOES = { procurando: tr('Procurando…'), sem_bluetooth: tr('Bluetooth desligado'), nao_pareado: tr('Não pareado'), desconectado: tr('Desconectado'), conectando: tr('Conectando…'), ocupado: tr('Em uso por outro app'), conectado: tr('Conectado'), ...SITUACOES_PROPRIAS };
const sit = $('#situacao');
let tempo, normal = '';
ouve(v => { $('#nome').textContent = v.nome.replace(/^Galaxy /, ''); normal = SITUACOES[v.situacao]; if (!sit.className) sit.textContent = normal; });
ouveEnvio((_, t, texto) => {
  clearTimeout(tempo);
  sit.className = t === 'confirmado' || t === 'enviado' ? 'ok' : t === 'falhou' ? 'erro' : 'espera';
  sit.textContent = t === 'confirmado' ? tr('Confirmado pelo fone') : t === 'enviado' ? tr('Enviado ao fone') : t === 'falhou' ? tr('Não foi possível') : tr('Enviando…');
  if (t === 'falhou') recado(texto, { erro: true });
  tempo = setTimeout(() => { sit.className = ''; sit.textContent = normal; }, t === 'enviando' ? 3500 : 1500);
});
escuta('aviso', d => recado(d.texto));
escuta('microfone', d => recado(d.mudo ? tr('Microfone silenciado') : tr('Microfone ligado')));

escuta('ir', vai);
const curvaPorLink = async () => { const c = await chama('curva'); if (c) { vai('som'); recebeCurva(c); } };
escuta('ir', t => { if (t === 'som') curvaPorLink(); });
escuta('curva', curvaPorLink);
const volta = sessionStorage.getItem('volta');
sessionStorage.removeItem('volta');
troca([volta, window.telaInicial].find(x => TELAS[x]) ?? 'inicio');
setTimeout(() => janela('pronta'));
curvaPorLink();
