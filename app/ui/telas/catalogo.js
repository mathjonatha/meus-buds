import '../sistema/sistema.js';
import '../sistema/componentes/fone3d/fone3d.js';
import '../nucleo/aparencia.js';
import { $ } from '../nucleo/dom.js';

$('#cores').innerHTML = ['fundo', 'alto', 'toque', 'fio', 'tinta', 'apagado', 'cor', 'sobre-cor', 'alerta'].map(c => `<div><i style="background:var(--${c})"></i><code>--${c}</code></div>`).join('');

const PECAS = [
  ['Menu principal', '<b4-abas itens="inicio som ia ajustes"></b4-abas>'],
  ['Escolha principal', '<b4-segmento campo="modo" opcoes="modos" grande aria-label="Modo de ruído"></b4-segmento>'],
  ['Escolha de uma opção', '<b4-menu config="tema" opcoes="temas" titulo="Tema"></b4-menu>'],
  ['Escolha com pesquisa', '<b4-procura titulo="Fone" dica="Procurar"></b4-procura>'],
  ['Escolha de cor', '<b4-menu amostra config="cor" opcoes="cores" titulo="Cor de destaque"></b4-menu>'],
  ['Pausar depois de um tempo', '<b4-pausa opcoes="pausas" titulo="Pausar depois de"></b4-pausa>'],
  ['Nível', '<b4-nivel campo="nivel_anc" titulo="Intensidade do ANC"></b4-nivel>'],
  ['Nível com centro', '<b4-nivel campo="balanco" min="0" max="32" formato="lados" titulo="Balanço"></b4-nivel>'],
  ['Ligar e desligar', '<b4-chave campo="sirene" titulo="Detectar sirenes" descricao="Deixa passar alarmes e sirenes"></b4-chave>'],
  ['Marcar várias opções', '<b4-marcas config="economia_itens" opcoes="economia" titulo="O que desligar"></b4-marcas>'],
  ['Marcar uma opção à mostra', '<b4-marcas unica config="alcance" opcoes="alcances" titulo="Distância"></b4-marcas>'],
  ['Lista de opções', '<b4-menu config="posicao_cartao" opcoes="posicoes" titulo="Lugar do cartão"></b4-menu>'],
  ['Conjunto de modos', '<b4-ciclo campo="ciclo_e" titulo="Alternar entre"></b4-ciclo>'],
  ['Escolha de ação', '<b4-acao config="gesto_sim" titulo="Ao fazer sim"></b4-acao>'],
  ['Atalho do teclado', '<b4-atalho acao="ruido" titulo="Alternar ruído"></b4-atalho>'],
  ['Bateria', '<b4-bateria lado="e"></b4-bateria>'],
  ['Bateria pequena', '<b4-bateria lado="c" pequena></b4-bateria>'],
  ['Equalizador', '<b4-equalizador></b4-equalizador>'],
  ['Áudio entre aparelhos', '<b4-rota></b4-rota>'],
  ['Histórico de bateria', '<b4-grafico horas="24"></b4-grafico>'],
  ['Campo sonoro', '<b4-campo></b4-campo>', 'cx'],
  ['Fones em 3D', '<b4-fone3d></b4-fone3d>', 'cx'],
];
for (const [nome, html, classe = ''] of PECAS) {
  const a = document.createElement('article');
  a.innerHTML = `<h1>${nome}</h1><code></code><div class="${classe}">${html}</div>`;
  $('code', a).textContent = html;
  const f = $('b4-fone3d', a); if (f) f.style.height = '100%';
  $('main').append(a);
}
