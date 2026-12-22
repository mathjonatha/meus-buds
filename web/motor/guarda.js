const PREFIXO = 'meus-buds.';

export function le(nome) {
  try { return JSON.parse(localStorage.getItem(PREFIXO + nome)); } catch { return null; }
}
export function grava(nome, valor) {
  try { localStorage.setItem(PREFIXO + nome, JSON.stringify(valor)); } catch (e) { console.warn('não guardou', nome, e); }
}
