import { Vinculado } from '../vinculado.js';
import { seguro } from '../../../nucleo/dom.js';

class Chave extends Vinculado {
  monta() {
    this.innerHTML = `<label class="linha"><span class="rotulo">${seguro(this.titulo)}${this.descricao ? `<small>${seguro(this.descricao)}</small>` : ''}</span><input type="checkbox" role="switch"></label>`;
    this.entrada = this.querySelector('input');
    this.entrada.onchange = () => this.define(this.entrada.checked);
  }
  mostra(v) { this.entrada.checked = Boolean(v); }
}
customElements.define('b4-chave', Chave);
