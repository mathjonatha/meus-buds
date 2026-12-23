import { config } from './config.js';
import { escreve, le, partes } from './exporta.js';
import { configura } from './motor.js';

let lido = null;

export function exporta({ nome }) {
  try {
    const a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob([escreve(config)], { type: 'application/json' }));
    a.download = nome;
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 10_000);
    return true;
  } catch { return false; }
}
const pede = () => new Promise(pronto => {
  const i = document.createElement('input');
  i.type = 'file'; i.accept = '.json,application/json';
  i.onchange = () => pronto(i.files[0]);
  i.oncancel = () => pronto(null);
  i.click();
});
export async function escolhe() {
  const arquivo = await pede();
  if (!arquivo) return null;
  lido = await le(arquivo);
  return !lido ? 'invalido' : lido.preferencias ? 'tudo' : 'curvas';
}
export function importa() {
  if (lido) configura(partes(config, lido), true);
  lido = null;
}
export function descarta() { lido = null; }
