const demonstra = new URLSearchParams(location.search).has('demonstracao');
const fonte = await (demonstra ? import('./simulador.js') : import('../motor/ponte.js'));

export const noApp = !demonstra;
export const escuta = fonte.escuta;
export const chama = fonte.chama;
const PROPRIAS = {
  demonstracao: () => { location.search = '?demonstracao'; },
  sair_demonstracao: () => { location.href = location.pathname; },
};
export const age = acao => {
  if (PROPRIAS[acao]) return PROPRIAS[acao]();
  if (acao.startsWith('abrir:https://')) return void open(acao.slice(6), '_blank', 'noopener');
  if (acao === 'painel') return import('../motor/flutuante.js').then(m => m.alterna(age));
  return chama('agir', { acao });
};
export const janela = () => {};
