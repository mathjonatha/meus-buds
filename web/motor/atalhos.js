import { config } from './config.js';
import { combinacao } from '../nucleo/teclas.js';

export function ligaAtalhos(age, alvo = window) {
  alvo.addEventListener('keydown', e => {
    if (e.repeat || e.target.closest?.('input[type=text]')) return;
    const c = combinacao(e), acao = c && Object.keys(config.atalhos).find(a => config.atalhos[a] === c);
    if (acao) { e.preventDefault(); age(acao); }
  });
}
