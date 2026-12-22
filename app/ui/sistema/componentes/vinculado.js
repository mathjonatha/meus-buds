import { ajusta, conectado, configura, ouve, ouveEnvio } from '../../nucleo/loja.js';

function busca(v, nome) {
  return nome.startsWith('config.') ? v.config[nome.slice(7)] : v.fone.ajustes[nome];
}
export function vale(regra, v) {
  return regra.split('&').every(parte => {
    const [nome, lista] = parte.split('='), x = busca(v, nome);
    return lista ? lista.split(',').includes(String(x)) : Boolean(x);
  });
}

export class Vinculado extends HTMLElement {
  connectedCallback() {
    if (!this.pronto) { this.pronto = true; this.monta(); }
    this.solta = [ouve(v => this.recebe(v)), ouveEnvio((c, t) => { if (c && c === this.campo) this.andamento(t); })];
  }
  disconnectedCallback() { this.solta?.forEach(f => f()); }

  get campo() { return this.getAttribute('campo'); }
  get titulo() { return this.getAttribute('titulo') ?? ''; }
  get descricao() { return this.getAttribute('descricao') ?? ''; }

  recebe(v) {
    this.visao = v;
    const regra = this.getAttribute('quando');
    if (regra) this.hidden = !vale(regra, v);
    const falta = Boolean(this.campo) && !conectado(v);
    this.classList.toggle('indisponivel', falta);
    this.inert = falta;
    const c = this.getAttribute('config');
    this.mostra(this.campo ? v.fone.ajustes[this.campo] : c ? v.config[c] : undefined, v);
  }
  define(valor) {
    if (this.campo) ajusta(this.campo, valor);
    else if (this.hasAttribute('config')) configura({ [this.getAttribute('config')]: valor });
  }
  andamento(t) {
    clearTimeout(this.tempo);
    this.dataset.envio = t;
    if (t !== 'enviando') this.tempo = setTimeout(() => delete this.dataset.envio, 1300);
  }
  monta() {}
  mostra() {}
}
