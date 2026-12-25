import '../sistema/componentes/fone3d/fone3d.js';
import '../nucleo/aparencia.js';
import { cargaHtml, numero } from '../sistema/componentes/bateria/bateria.js';
import { $ } from '../nucleo/dom.js';
import { atual } from '../nucleo/loja.js';
import { age, chama, escuta, janela } from '../nucleo/ponte.js';
import { novidadesDe } from '../nucleo/projeto.js';
import { tr } from '../nucleo/idioma.js';

const espera = ms => new Promise(r => setTimeout(r, ms));
const cx = $('.cartao'), tresD = $('b4-fone3d'), niveis = $('.niveis'), acoes = $('.acoes');
let vez = 0;

const TIPOS = {
  perto: c => ({
    titulo: tr('Seus Buds4 Pro estão por perto'), texto: c.em_uso ? tr('Em uso em outro aparelho. Quer trazer para cá?') : tr('Quer conectar a este computador?'),
    acoes: [['conectar', c.em_uso ? tr('Trazer para cá') : tr('Conectar')], ['agora_nao', tr('Agora não')]], dura: 16_000, cena: 'convite',
  }),
  conectado: c => ({ titulo: tr('Buds4 Pro conectado'), texto: '', niveis: c, dura: 6500, cena: 'chegada' }),
  bateria: c => ({ titulo: tr('Bateria acabando'), texto: c.economia ?? tr('Coloque os fones no estojo quando puder.'), niveis: c, dura: 9000, cena: 'par' }),
  estojo: c => ({ titulo: tr('Estojo com pouca carga'), texto: tr('Carregue o estojo quando puder.'), niveis: c, dura: 9000, cena: 'estojo' }),
  carregado: c => ({
    titulo: c.e == null ? tr('Fone direito carregado') : c.d == null ? tr('Fone esquerdo carregado') : tr('Fones carregados'),
    texto: tr('Já pode voltar a usar.'), niveis: c, dura: 6500, cena: 'carregado',
  }),
  nao_respondeu: () => ({ titulo: tr('Os fones não responderam'), texto: tr('Abra o estojo perto do computador e tente de novo.'), acoes: [['conectar', tr('Tentar de novo')], ['', tr('Fechar')]], dura: 10_000, cena: 'convite' }),
  atualizacao: c => ({ titulo: tr('Versão {0} pronta', c.versao), texto: tr('O app fecha por alguns segundos e volta sozinho.'), acoes: [['atualizar', tr('Atualizar agora')], ['', tr('Depois')]], dura: 16_000, curto: true }),
  atualizado: c => ({ titulo: tr('Meus Buds atualizado'), texto: tr('Agora na versão {0}.', c.versao), acoes: [[novidadesDe(c.versao), tr('Ver novidades')], ['', tr('Fechar')]], dura: 8000, curto: true }),
  ia: c => ({ titulo: c.titulo, texto: c.texto, dura: 9000, curto: true }),
  postura: () => ({ titulo: tr('Hora de endireitar o pescoço'), texto: tr('Sua cabeça está inclinada há alguns minutos.'), acoes: [['centralizar', tr('Estou reto agora')], ['', tr('Certo')]], dura: 12_000, curto: true }),
};

const CENAS = {
  async chegada(c, eu, fora = { e: true, d: true }) {
    c.arruma({ e: false, d: false, estojo: true, aberto: false }); c.instala(); tresD.gira();
    await espera(520); if (eu !== vez) return;
    c.arruma({ e: false, d: false, estojo: true, aberto: true }); tresD.acorda();
    await espera(420); if (eu !== vez) return;
    c.arruma({ ...fora, estojo: true, aberto: true }); tresD.gira();
  },
  async convite(c, eu) {
    c.arruma({ e: false, d: false, estojo: true, aberto: false }); c.instala(); tresD.gira(1);
    await espera(700); if (eu !== vez) return;
    c.arruma({ e: false, d: false, estojo: true, aberto: true }); tresD.acorda();
  },
  async par(c) { c.arruma({ e: true, d: true, estojo: false, aberto: false }); c.instala(); tresD.gira(); },
  carregado(c, eu, { e, d }) { return this.chegada(c, eu, { e: e != null, d: d != null }); },
  async estojo(c) { c.arruma({ e: false, d: false, estojo: true, aberto: false }); c.instala(); tresD.gira(); },
};

async function mostra(dados) {
  if (!dados) return;
  const eu = ++vez, t = TIPOS[dados.tipo]?.(dados);
  if (!t) return;
  cx.classList.remove('sai'); cx.classList.toggle('curto', Boolean(t.curto));
  cx.hidden = true; void cx.offsetWidth; cx.hidden = false;
  $('h1').textContent = t.titulo; $('.cartao > p').textContent = t.texto; $('.cartao > p').hidden = !t.texto;
  niveis.hidden = !t.niveis;
  if (t.niveis) {
    const lim = atual()?.config.alerta_bateria ?? 15;
    niveis.innerHTML = [['e', tr('Esquerdo'), 1500], ['estojo', tr('Estojo'), 1700], ['d', tr('Direito'), 1600]].filter(([k]) => k in t.niveis).map(([k, n, ms]) => {
      const x = t.niveis[k];
      return `<div style="--espera:${t.cena === 'chegada' || t.cena === 'carregado' ? ms : 100}ms">${cargaHtml(x, x != null && x <= lim ? 'baixa' : '')}<span><strong>${numero(x)}</strong><small class="nota">${n}</small></span></div>`;
    }).join('');
  }
  acoes.hidden = !t.acoes;
  acoes.replaceChildren(...(t.acoes ?? []).map(([a, texto], i) => Object.assign(document.createElement('button'), { className: 'botao' + (i ? '' : ' cheio'), textContent: texto, onclick: () => { if (a) age(a); if (i || a !== 'conectar') some(eu); else esperaConexao(eu); } })));
  janela('pronta');
  await tresD.pronta;
  if (tresD.carregada && t.cena) CENAS[t.cena](tresD.cena, eu, dados);
  await espera(t.dura);
  while (eu === vez && cx.matches(':hover')) await espera(400);
  some(eu);
}
function esperaConexao(eu) {
  if (eu !== vez) return;
  const novo = ++vez;
  $('h1').textContent = tr('Conectando…'); $('.cartao > p').textContent = ''; acoes.hidden = true; tresD.gira(2);
  setTimeout(() => some(novo), 17_000);
}
async function some(eu) {
  if (eu !== vez) return;
  cx.classList.add('sai');
  await espera(300);
  if (eu === vez) { cx.hidden = true; janela('fechar'); }
}
$('.fecha').onclick = () => some(vez);
await escuta('cartao', mostra);
mostra(await chama('cartao'));
