import { Vinculado } from '../vinculado.js';
import { LISTAS } from '../../../nucleo/textos.js';
import { $$, seguro } from '../../../nucleo/dom.js';

export class Segmento extends Vinculado {
  monta() {
    this.lista = LISTAS[this.getAttribute('opcoes')];
    const rotulo = seguro(this.titulo || this.getAttribute('aria-label'));
    const trilho = `<div class="trilho nenhum" role="radiogroup" aria-label="${rotulo}" style="--n:${this.lista.length};--i:0">${this.lista.map(([, t]) => `<button type="button" role="radio" tabindex="-1">${seguro(t)}</button>`).join('')}</div>`;
    this.innerHTML = this.titulo ? `<div class="linha"><span class="rotulo">${rotulo}</span>${trilho}</div>` : trilho;
    this.trilho = this.querySelector('.trilho');
    this.botoes = $$('button', this);
    this.botoes.forEach((b, i) => { b.onclick = () => { this.marca(i); this.define(this.lista[i][0]); }; });
    this.trilho.onkeydown = e => {
      const d = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[e.key];
      if (!d) return;
      e.preventDefault();
      const n = this.botoes.length, b = this.botoes[(this.botoes.indexOf(document.activeElement) + d + n) % n];
      b.focus(); b.click();
    };
  }
  marca(i) {
    this.trilho.classList.toggle('nenhum', i < 0);
    if (i >= 0) this.trilho.style.setProperty('--i', i);
    this.botoes.forEach((b, k) => { b.setAttribute('aria-checked', k === i); b.tabIndex = k === Math.max(i, 0) ? 0 : -1; });
  }
  mostra(v) { this.marca(this.lista.findIndex(([k]) => k === v)); }
}
customElements.define('b4-segmento', Segmento);
