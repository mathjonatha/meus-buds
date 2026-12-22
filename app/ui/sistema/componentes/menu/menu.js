import { Vinculado } from '../vinculado.js';
import { LISTAS } from '../../../nucleo/textos.js';
import { seguro } from '../../../nucleo/dom.js';

export const opcoesHtml = lista => lista.map(([v, t]) => `<option value="${seguro(v)}">${seguro(t)}</option>`).join('');

class Menu extends Vinculado {
  monta() {
    this.lista = LISTAS[this.getAttribute('opcoes')];
    const rotulo = seguro(this.titulo || this.getAttribute('aria-label')), s = `<select aria-label="${rotulo}">${opcoesHtml(this.lista)}</select>`;
    this.innerHTML = this.titulo ? `<div class="linha"><span class="rotulo">${rotulo}${this.descricao ? `<small>${seguro(this.descricao)}</small>` : ''}</span>${s}</div>` : s;
    this.selecao = this.querySelector('select');
    this.selecao.onchange = () => this.define(this.lista[this.selecao.selectedIndex][0]);
  }
  mostra(v) {
    if (!this.selecao.matches(':open')) this.selecao.selectedIndex = this.lista.findIndex(([k]) => k === v);
  }
}
customElements.define('b4-menu', Menu);
