import { Vinculado } from '../vinculado.js';
import { $$, seguro } from '../../../nucleo/dom.js';
import { tr } from '../../../nucleo/idioma.js';

const BITS = [[8, 'ANC'], [1, tr('Ambiente')], [2, tr('Adaptativo')], [4, tr('Desligado')]];

class Ciclo extends Vinculado {
  monta() {
    this.innerHTML = `<div class="linha"><span class="rotulo">${seguro(this.titulo)}<small>${tr('Pelo menos dois')}</small></span><div class="fichas">${BITS.map(([b, t]) => `<button type="button" data-b="${b}">${t}</button>`).join('')}</div></div>`;
    $$('button', this).forEach(b => {
      b.onclick = () => {
        const n = this.valor ^ b.dataset.b;
        if (BITS.filter(([x]) => n & x).length >= 2) this.define(n); else this.andamento('falhou');
      };
    });
  }
  mostra(v) {
    this.valor = v;
    $$('button', this).forEach(b => b.setAttribute('aria-pressed', Boolean(v & b.dataset.b)));
  }
}
customElements.define('b4-ciclo', Ciclo);
