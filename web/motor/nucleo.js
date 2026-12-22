const { instance } = await WebAssembly.instantiateStreaming(fetch(new URL('../protocolo.wasm', import.meta.url)))
  .catch(async () => WebAssembly.instantiate(await (await fetch(new URL('../protocolo.wasm', import.meta.url))).arrayBuffer()));
const m = instance.exports, escreve = new TextEncoder(), le = new TextDecoder();

export function pede(f, dados = {}) {
  const b = escreve.encode(JSON.stringify({ f, ...dados }));
  const onde = m.reserva(b.length);
  new Uint8Array(m.memory.buffer, onde, b.length).set(b);
  const n = m.atende();
  const r = JSON.parse(le.decode(new Uint8Array(m.memory.buffer, m.resposta(), n)));
  if (r.erro) throw new Error(r.erro);
  return r.ok;
}
export const comando = (nome, ...dados) => pede('comando', { nome, dados });
