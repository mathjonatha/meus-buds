const w = new Worker(new URL('./relogio.js', import.meta.url)), esperas = new Map();
let vez = 0;
w.onmessage = ({ data }) => { esperas.get(data)?.(); esperas.delete(data); };

export const espera = ms => new Promise(pronto => { esperas.set(++vez, pronto); w.postMessage([vez, ms]); });
export const agora = () => performance.now();
export async function cada(ms, f) { for (;;) { await espera(ms); f(); } }
