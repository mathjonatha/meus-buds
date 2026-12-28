import { $ } from '../nucleo/dom.js';
import { chama, escuta, janela } from '../nucleo/ponte.js';
import { IDIOMA, IDIOMAS, tr, trocaIdioma } from '../nucleo/idioma.js';
import { opcoesHtml } from '../sistema/componentes/menu/menu.js';
import { botao, chega, espera, fase, progresso, tresD } from './janela_de_instalar.js';

const lingua = $('main > select'), MINIMO = 2200;
let versao = '';

const FASES = {
  inicio: () => [tr('Versão {0}', versao), tr('Instalar')],
  instala: () => [tr('Instalando…')],
  atualiza: () => [tr('Atualizando para a {0}', versao)],
  volta: () => [tr('Abrindo o Meus Buds…')],
  pronto: () => [tr('Tudo pronto'), tr('Abrir')],
  erro: como => [como === 'preso' ? tr('O Meus Buds ainda está aberto. Feche pelo ícone perto do relógio e tente de novo.') : tr('Não foi possível instalar.'), tr('Tentar de novo')],
};
function vai(nome, como) { fase(nome, ...FASES[nome](como)); lingua.hidden = nome !== 'inicio'; }

async function instala(atualiza) {
  progresso(atualiza ? pedido.porcento ?? 0 : 0); vai(atualiza ? 'atualiza' : 'instala');
  if (!atualiza) tresD.gira();
  const [como] = await Promise.all([chama('instalar'), espera(atualiza ? 900 : MINIMO)]);
  if (como !== 'certo') { vai('erro', como); botao.onclick = () => instala(atualiza); return; }
  progresso(100); await espera(520);
  vai(atualiza ? 'volta' : 'pronto'); tresD.gira();
  if (atualiza) { await espera(1400); chama('abrir'); } else botao.onclick = () => chama('abrir');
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
if (!pedido.atualiza) vai('inicio');
chega(voltou);
janela('pronta');
if (pedido.atualiza) instala(true);
