import '../sistema/sistema.js';
import '../sistema/componentes/fone3d/fone3d.js';
import '../nucleo/aparencia.js';
import { $ } from '../nucleo/dom.js';
import { chama, escuta, janela } from '../nucleo/ponte.js';
import { IDIOMA, IDIOMAS, tr, trocaIdioma } from '../nucleo/idioma.js';
import { opcoesHtml } from '../sistema/componentes/menu/menu.js';

const casa = $('main'), tresD = $('b4-fone3d'), nota = $('p'), botao = $('.botao'), barra = $('.barra-luz'), lingua = $('select');
const espera = ms => new Promise(r => setTimeout(r, ms));
const DENTRO = { e: false, d: false, estojo: true }, FORA = { e: true, d: true, estojo: true, aberto: true };
const MINIMO = 2200;
let versao = '';

const FASES = {
  inicio: () => [tr('Versão {0}', versao), tr('Instalar')],
  instala: () => [tr('Instalando…')],
  atualiza: () => [tr('Atualizando para a {0}', versao)],
  volta: () => [tr('Abrindo o Meus Buds…')],
  pronto: () => [tr('Tudo pronto'), tr('Abrir')],
  erro: () => [tr('Não foi possível instalar.'), tr('Tentar de novo')],
};
function fase(nome) {
  const [texto, acao] = FASES[nome]();
  casa.dataset.fase = nome; nota.textContent = texto;
  if (acao) botao.textContent = acao;
  botao.inert = !acao; lingua.hidden = nome !== 'inicio';
}
function progresso(n) {
  barra.style.setProperty('--p', n); barra.setAttribute('aria-valuenow', n);
}
async function chega(direto) {
  await tresD.pronta;
  if (!tresD.carregada) return;
  const arruma = p => { tresD.cena.arruma(p); tresD.acorda(); };
  if (direto) { arruma(FORA); tresD.cena.instala(); return tresD.gira(); }
  arruma({ ...DENTRO, aberto: false }); tresD.cena.instala(); tresD.gira();
  await espera(520); arruma({ ...DENTRO, aberto: true });
  await espera(420); arruma(FORA); tresD.gira();
}
async function instala(atualiza) {
  progresso(0); fase(atualiza ? 'atualiza' : 'instala');
  if (!atualiza) tresD.gira();
  const [ok] = await Promise.all([chama('instalar'), espera(MINIMO)]);
  if (!ok) { fase('erro'); botao.onclick = () => instala(atualiza); return; }
  progresso(100); await espera(520);
  fase(atualiza ? 'volta' : 'pronto'); tresD.gira();
  if (atualiza) { await espera(1100); chama('abrir'); } else botao.onclick = () => chama('abrir');
}

lingua.innerHTML = opcoesHtml(IDIOMAS);
lingua.value = IDIOMA;
lingua.onchange = () => { lingua.disabled = true; trocaIdioma(lingua.value); };
$('.fecha').onclick = () => janela('fechar');
botao.onclick = () => instala(false);
await escuta('progresso', progresso);
const pedido = await chama('comeca');
versao = pedido.versao;
const voltou = sessionStorage.getItem('volta') !== null;
sessionStorage.removeItem('volta');
if (!pedido.atualiza) fase('inicio');
const chegada = chega(voltou);
janela('pronta');
if (pedido.atualiza) { fase('atualiza'); await Promise.race([chegada, espera(1500)]); instala(true); }
