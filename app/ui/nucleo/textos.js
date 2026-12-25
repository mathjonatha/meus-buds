import { FORA_DAS_ACOES, LISTAS_PROPRIAS, WEB } from './plataforma.js';
import { tr } from './idioma.js';

export const MODOS = [[0, tr('Desligado')], [1, 'ANC'], [2, tr('Ambiente')], [3, tr('Adaptativo')]];
export const EQ = [[0, tr('Equilibrado')], [1, tr('Mais graves')], [2, tr('Suave')], [3, tr('Dinâmico')], [4, tr('Nítido')], [5, tr('Mais agudos')], [7, tr('Meu')]];
export const DONOS = { ia: tr('IA'), auto: tr('Automático'), estilo: tr('Imitação') };
export const minhaCurva = v => DONOS[v?.ia?.curva] ?? tr('Meu');
export const TEMPOS = [[0, '5 s'], [1, '10 s'], [2, '15 s']];
export const PAUSAS = [[0, tr('Desligado')], [15, '15 min'], [30, '30 min'], [60, '60 min']];
export const LUGARES = { no_ouvido: tr('No ouvido'), fora: tr('Fora do ouvido'), no_estojo: tr('No estojo'), estojo_fechado: tr('Estojo fechado'), desconhecido: tr('Sem sinal') };
const SEGURAR = [[2, tr('Alternar ruído')], [1, tr('Assistente de voz')], [3, tr('Volume')], [4, 'Spotify']];
export const LISTAS = {
  modos: MODOS, eq: EQ, tempos: TEMPOS, pausas: PAUSAS,
  segurar_e: [...SEGURAR, [5, tr('Ação deste app')]],
  segurar_d: [...SEGURAR, [6, tr('Ação deste app')]],
  cores: [['pessego', tr('Pêssego')], ['gelo', tr('Gelo')], ['rosa', tr('Rosa')], ['aco', tr('Aço')], ['windows', tr('Cor do Windows')]].filter(([k]) => !WEB || k !== 'windows'),
  temas: [['dark', tr('Escuro')], ['light', tr('Claro')], ['', tr('Sistema')]],
  cores_fone: [['auto', tr('Automática')], ['Black', tr('Preto')], ['White', tr('Branco')], ['Apricot', tr('Pêssego')]],
  avisos: [['cartao', tr('Cartão animado')], ['windows', tr('Notificação do Windows')]],
  posicoes: [['baixo_direita', tr('Embaixo, à direita')], ['cima_direita', tr('Em cima, à direita')], ['cima_centro', tr('Em cima, no centro')], ['baixo_centro', tr('Embaixo, no centro')], ['baixo_esquerda', tr('Embaixo, à esquerda')]],
  alcances: [['perto', tr('Ao lado')], ['sala', tr('Na sala')], ['longe', tr('Em toda a casa')]],
  quando: [['na_frente', tr('Está em uso')], ['aberto', tr('Está aberto')], ['microfone', tr('Está usando o microfone')]],
  economia: [
    ['ruido', tr('Controle de ruído')], ['voz', tr('Detectar minha voz')], ['volume', tr('Volume adaptativo')], ['espacial', tr('Áudio 360')],
    ['sensor', tr('Gestos de cabeça e postura')], ['sirene', tr('Detectar sirenes'), tr('Por segurança, só desliga se você escolher')],
  ],
  daqui_modo: [[null, tr('Não mudar')], ...MODOS],
  daqui_eq: [[null, tr('Não mudar')], ...EQ],
  bixby: [[7, tr('Português')], [2, tr('Inglês (EUA)')], [1, tr('Inglês (Reino Unido)')], [3, tr('Espanhol')], [4, tr('Francês')], [0, tr('Alemão')], [5, tr('Italiano')], [6, tr('Coreano')], [8, tr('Chinês')], [9, tr('Húngaro')]],
  horas: Array.from({ length: 24 }, (_, h) => [h, `${String(h).padStart(2, '0')}:00`]),
  ia_haste: [['nenhuma', tr('Não usar')], ['e', tr('Lado esquerdo')], ['d', tr('Lado direito')]],
  ia_traduz: [['en', tr('Inglês')], ['es', tr('Espanhol')], ['pt', tr('Português')]],
  ia_gravar_lingua: [['', tr('O mesmo do app')], ['pt', tr('Português')], ['en', tr('Inglês')], ['es', tr('Espanhol')], ['auto', tr('Descobrir sozinho')]],
  ia_minimo: [[0, tr('Qualquer duração')], [60, tr('1 minuto')], [300, tr('5 minutos')], [900, tr('15 minutos')]],
  ...LISTAS_PROPRIAS,
};
export const AMOSTRAS = { pessego: '#f4ad88', gelo: '#a5dbee', rosa: '#f7a8c2', aco: '#aeb5b8', windows: 'var(--cor-do-windows,#888)' };
export const ACOES = [
  ['nada', tr('Nada')], ['ruido', tr('Alternar ruído')], ['modo:1', tr('Ligar ANC')], ['modo:2', tr('Ligar som ambiente')], ['conversa', tr('Detectar minha voz')],
  ['eq', tr('Próximo equalizador')], ['microfone', tr('Silenciar microfone')], ['ouvir', tr('Ouvir pelo microfone')], ['tocar', tr('Tocar ou pausar')], ['proxima', tr('Próxima faixa')],
  ['anterior', tr('Faixa anterior')], ['trazer', tr('Trazer áudio para cá')], ['painel', tr('Abrir painel rápido')], ['janela', tr('Abrir o app')], ['bloquear', tr('Bloquear a tela')], ['ambiente', tr('Som de ambiente')], ['conversar', tr('Conversar com a IA')], ['traduzir', tr('Traduzir o que ouço')], ['foco', tr('Modo foco')], ['gravar', tr('Gravar ou parar de gravar')],
].filter(([a]) => !FORA_DAS_ACOES.includes(a));
export const nomeDe = (lista, v) => lista.find(([k]) => String(k) === String(v))?.[1] ?? '';
export function nomeDaAcao(a) {
  if (a?.startsWith('abrir:')) return tr('Abrir {0}', a.slice(6).split('\\').pop());
  if (a?.startsWith('teclas:')) return tr('Teclas {0}', a.slice(7).replaceAll('+', ' + '));
  return nomeDe(ACOES, a) || tr('Nada');
}
const PERFIS_PRONTOS = { Reunião: tr('Reunião'), Música: tr('Música'), Jogo: tr('Jogo') };
export const nomeDoPerfil = n => PERFIS_PRONTOS[n] ?? n;
