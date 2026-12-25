import { Vinculado } from '../vinculado.js';
import { AMOSTRAS, LISTAS, minhaCurva } from '../../../nucleo/textos.js';
import { $, seguro } from '../../../nucleo/dom.js';

export const opcoesHtml = lista => lista.map(([v, t]) => `<option value="${seguro(v)}">${seguro(t)}</option>`).join('');

export class Menu extends Vinculado {
  monta() {
    this.lista = LISTAS[this.getAttribute('opcoes')];
    const rotulo = seguro(this.titulo || this.getAttribute('aria-label')), tons = this.hasAttribute('amostra') && AMOSTRAS;
    const opcoes = tons ? this.lista.map(([v, t]) => `<option value="${v}" style="--tom:${tons[v]}">${seguro(t)}</option>`).join('') : opcoesHtml(this.lista);
    const s = `${tons ? '<i class="amostra"></i>' : ''}<select aria-label="${rotulo}">${opcoes}</select>`;
    this.innerHTML = this.titulo ? `<div class="linha"><span class="rotulo">${rotulo}${this.descricao ? `<small>${seguro(this.descricao)}</small>` : ''}</span>${s}</div>` : s;
    this.selecao = this.querySelector('select');
    this.selecao.onchange = () => this.define(this.lista[this.selecao.selectedIndex][0]);
  }
  mostra(v, visao) {
    if (this.getAttribute('opcoes') === 'eq') this.selecao.options[this.lista.findIndex(([k]) => k === 7)].textContent = minhaCurva(visao);
    $('.amostra', this)?.style.setProperty('--tom', AMOSTRAS[v]);
    if (!this.selecao.matches(':open')) this.selecao.selectedIndex = this.lista.findIndex(([k]) => k === v);
  }
}
customElements.define('b4-menu', Menu);
