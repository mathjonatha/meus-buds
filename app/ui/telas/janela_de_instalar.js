import '../sistema/sistema.js';
import '../sistema/componentes/fone3d/fone3d.js';
import '../nucleo/aparencia.js';
import { $ } from '../nucleo/dom.js';

const DENTRO = { e: false, d: false, estojo: true }, FORA = { e: true, d: true, estojo: true, aberto: true };
export const casa = $('main'), tresD = $('b4-fone3d'), botao = $('.troca .botao');
const nota = $('main > p'), barra = $('.barra-luz');
export const espera = ms => new Promise(r => setTimeout(r, ms));

export function fase(nome, texto, acao) {
  casa.dataset.fase = nome; nota.textContent = texto;
  if (acao) botao.textContent = acao;
  botao.inert = !acao;
}
export function progresso(n) {
  barra.style.setProperty('--p', n); barra.setAttribute('aria-valuenow', n);
}
const arruma = p => { tresD.cena.arruma(p); tresD.acorda(); };
export async function chega(direto) {
  await tresD.pronta;
  if (!tresD.carregada) return;
  if (direto) { arruma(FORA); tresD.cena.instala(); return tresD.gira(); }
  arruma({ ...DENTRO, aberto: false }); tresD.cena.instala(); tresD.gira();
  await espera(520); arruma({ ...DENTRO, aberto: true });
  await espera(420); arruma(FORA); tresD.gira();
}
export async function guarda() {
  await tresD.pronta;
  if (!tresD.carregada) return;
  tresD.gira(); await espera(500);
  arruma({ ...DENTRO, aberto: true }); await espera(1300);
  arruma({ ...DENTRO, aberto: false }); await espera(500); tresD.gira();
}
