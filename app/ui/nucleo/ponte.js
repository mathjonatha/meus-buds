import './cara_de_app.js';

const T = window.__TAURI__;
const sim = T ? null : await import('./simulador.js');

export const noApp = Boolean(T);
export const chama = (nome, dados = {}) => T ? T.core.invoke(nome, dados) : sim.chama(nome, dados);
export const escuta = (nome, f) => T ? T.event.listen(nome, e => f(e.payload)) : sim.escuta(nome, f);

export const age = acao => chama('agir', { acao });
export const janela = acao => chama('janela', { acao });
