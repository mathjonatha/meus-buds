import { FORA_DAS_ACOES, LISTAS_PROPRIAS } from './plataforma.js';

export const MODOS = [[0, 'Desligado'], [1, 'ANC'], [2, 'Ambiente'], [3, 'Adaptativo']];
export const EQ = [[0, 'Equilibrado'], [1, 'Mais graves'], [2, 'Suave'], [3, 'Dinâmico'], [4, 'Nítido'], [5, 'Mais agudos'], [7, 'Meu']];
export const TEMPOS = [[0, '5 s'], [1, '10 s'], [2, '15 s']];
export const LUGARES = { no_ouvido: 'No ouvido', fora: 'Fora do ouvido', no_estojo: 'No estojo', estojo_fechado: 'Estojo fechado', desconhecido: 'Sem sinal' };
const SEGURAR = [[2, 'Alternar ruído'], [1, 'Assistente de voz'], [3, 'Volume'], [4, 'Spotify']];
export const LISTAS = {
  modos: MODOS, eq: EQ, tempos: TEMPOS,
  segurar_e: [...SEGURAR, [5, 'Ação deste app']],
  segurar_d: [...SEGURAR, [6, 'Ação deste app']],
  temas: [['dark', 'Escuro'], ['light', 'Claro'], ['', 'Sistema']],
  cores_fone: [['auto', 'Automática'], ['Black', 'Preto'], ['White', 'Branco'], ['Apricot', 'Pêssego']],
  avisos: [['cartao', 'Cartão animado'], ['windows', 'Notificação do Windows']],
  posicoes: [['baixo_direita', 'Embaixo, à direita'], ['cima_direita', 'Em cima, à direita'], ['cima_centro', 'Em cima, no centro'], ['baixo_centro', 'Embaixo, no centro'], ['baixo_esquerda', 'Embaixo, à esquerda']],
  alcances: [['perto', 'Ao lado'], ['sala', 'Na sala'], ['longe', 'Em toda a casa']],
  quando: [['na_frente', 'Está em uso'], ['aberto', 'Está aberto']],
  bixby: [[7, 'Português'], [2, 'Inglês (EUA)'], [1, 'Inglês (Reino Unido)'], [3, 'Espanhol'], [4, 'Francês'], [0, 'Alemão'], [5, 'Italiano'], [6, 'Coreano'], [8, 'Chinês'], [9, 'Húngaro']],
  ...LISTAS_PROPRIAS,
};
export const ACOES = [
  ['nada', 'Nada'], ['ruido', 'Alternar ruído'], ['modo:1', 'Ligar ANC'], ['modo:2', 'Ligar som ambiente'], ['conversa', 'Detectar minha voz'],
  ['eq', 'Próximo equalizador'], ['microfone', 'Silenciar microfone'], ['ouvir', 'Ouvir pelo microfone'], ['tocar', 'Tocar ou pausar'], ['proxima', 'Próxima faixa'],
  ['anterior', 'Faixa anterior'], ['trazer', 'Trazer áudio para cá'], ['painel', 'Abrir painel rápido'], ['janela', 'Abrir o app'], ['bloquear', 'Bloquear a tela'],
].filter(([a]) => !FORA_DAS_ACOES.includes(a));
export const nomeDe = (lista, v) => lista.find(([k]) => String(k) === String(v))?.[1] ?? '';
export function nomeDaAcao(a) {
  if (a?.startsWith('abrir:')) return 'Abrir ' + a.slice(6).split('\\').pop();
  if (a?.startsWith('teclas:')) return 'Teclas ' + a.slice(7).replaceAll('+', ' + ');
  return nomeDe(ACOES, a) || 'Nada';
}
