const ouvintes = {};

export function escuta(nome, f) {
  (ouvintes[nome] ??= new Set()).add(f);
  return Promise.resolve(() => ouvintes[nome].delete(f));
}
export const emite = (nome, dado) => ouvintes[nome]?.forEach(f => f(structuredClone(dado)));
export const erro = (chave, texto) => emite('falhou', { chave, texto });
