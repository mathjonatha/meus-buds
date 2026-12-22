import { Vinculado } from '../vinculado.js';
import { seguro } from '../../../nucleo/dom.js';
import { configura } from '../../../nucleo/loja.js';
import { escuta } from '../../../nucleo/ponte.js';

export function combinacao(e) {
  const m = [e.ctrlKey && 'Ctrl', e.altKey && 'Alt', e.shiftKey && 'Shift', e.metaKey && 'Super'].filter(Boolean);
  const t = /^Key(\w)$|^Digit(\d)$|^(F\d+)$/.exec(e.code), tecla = t ? t[1] ?? t[2] ?? t[3] : { Space: 'Space', ArrowUp: 'Up', ArrowDown: 'Down', ArrowLeft: 'Left', ArrowRight: 'Right' }[e.code];
  return tecla && (m.length || t?.[3]) ? [...m, tecla].join('+') : '';
}
export function grava(botao, pronto) {
  botao.classList.add('grava');
  const antes = botao.textContent;
  botao.textContent = 'Pressione as teclas';
  const fim = c => {
    removeEventListener('keydown', tecla, true); removeEventListener('pointerdown', fora, true);
    botao.classList.remove('grava'); botao.textContent = antes;
    if (c) pronto(c);
  };
  const tecla = e => { e.preventDefault(); e.stopPropagation(); if (e.key === 'Escape') return fim(); const c = combinacao(e); if (c) fim(c); };
  const fora = () => fim();
  addEventListener('keydown', tecla, true); addEventListener('pointerdown', fora, true);
}

class Atalho extends Vinculado {
  monta() {
    this.acao = this.getAttribute('acao');
    this.innerHTML = `<div class="linha"><span class="rotulo">${seguro(this.titulo)}<small></small></span><button type="button" class="tira" aria-label="Remover atalho">✕</button><button type="button" class="tecla"></button></div>`;
    [this.tecla, this.tira, this.aviso] = ['.tecla', '.tira', 'small'].map(s => this.querySelector(s));
    this.tecla.onclick = () => grava(this.tecla, c => this.guarda(c));
    this.tira.onclick = () => this.guarda(null);
    escuta('atalhos', d => { const r = d.recusados.includes(this.acao); this.classList.toggle('recusado', r); this.aviso.textContent = r ? 'Outro programa já usa esta combinação' : ''; });
  }
  guarda(c) {
    const a = { ...this.visao.config.atalhos };
    for (const k in a) if (a[k] === c) delete a[k];
    if (c) a[this.acao] = c; else delete a[this.acao];
    configura({ atalhos: a });
  }
  mostra(_, v) {
    const c = v.config.atalhos[this.acao];
    if (!this.tecla.classList.contains('grava')) this.tecla.textContent = c ? c.replaceAll('+', ' + ') : 'Definir';
    this.tecla.classList.toggle('tem', Boolean(c));
    this.tira.hidden = !c;
  }
}
customElements.define('b4-atalho', Atalho);
