import { Vinculado } from '../vinculado.js';
import { LISTAS } from '../../../nucleo/textos.js';
import { $$, novoId, seguro } from '../../../nucleo/dom.js';

class Marcas extends Vinculado {
  get unica() { return this.hasAttribute('unica'); }
  monta() {
    const lista = LISTAS[this.getAttribute('opcoes')], tipo = this.unica ? `type="radio" name="${novoId()}" class="marcador unico"` : 'type="checkbox" class="marcador"';
    this.innerHTML = `${this.titulo ? `<p class="nota">${seguro(this.titulo)}</p>` : ''}${lista.map(([v, t, nota]) => `<label class="linha"><span class="rotulo">${seguro(t)}${nota ? `<small>${seguro(nota)}</small>` : ''}</span><input ${tipo} value="${seguro(v)}"></label>`).join('')}`;
    this.setAttribute('role', this.unica ? 'radiogroup' : 'group');
    this.setAttribute('aria-label', this.titulo);
    this.entradas = $$('input', this);
    this.valores = lista.map(([v]) => v);
    this.onchange = () => { const l = this.valores.filter((_, i) => this.entradas[i].checked); this.define(this.unica ? l[0] : l); };
  }
  mostra(v) { this.entradas.forEach((e, i) => { e.checked = this.unica ? this.valores[i] === v : Boolean(v?.includes(this.valores[i])); }); }
}
customElements.define('b4-marcas', Marcas);
