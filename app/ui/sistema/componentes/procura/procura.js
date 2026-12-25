import { $, $$, novoId, seguro } from '../../../nucleo/dom.js';
import { tr } from '../../../nucleo/idioma.js';

const simples = t => t.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^\p{L}\p{N}]+/gu, ' ').trim();
export const acha = (nome, texto) => {
  const n = simples(nome), junto = n.replaceAll(' ', '');
  return simples(texto).split(' ').every(p => n.includes(p) || junto.includes(p)) || junto.includes(simples(texto).replaceAll(' ', ''));
};

export class Procura extends HTMLElement {
  #opcoes = []; #valor = ''; #ativa = 0; #vistas = [];
  connectedCallback() {
    if (this.firstChild) return;
    const id = novoId(), rotulo = seguro(this.getAttribute('titulo')), dica = seguro(this.getAttribute('dica'));
    this.innerHTML = `<button type="button" popovertarget="${id}" aria-haspopup="dialog" aria-label="${rotulo}"><span></span></button>
      <div popover id="${id}" role="dialog" aria-label="${rotulo}"><label><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.500" cy="10.500" r="6"/><path d="m15 15 5 5"/></svg><input type="text" autofocus role="combobox" autocomplete="off" spellcheck="false" aria-expanded="true" aria-autocomplete="list" aria-controls="${id}l" aria-label="${dica}" placeholder="${dica}"></label>
      <ul role="listbox" id="${id}l" aria-label="${rotulo}"></ul><p class="nota" role="status"></p></div>`;
    [this.botao, this.caixa] = this.children;
    this.campo = $('input', this); this.lista = $('ul', this); this.nota = $('p', this);
    this.caixa.addEventListener('beforetoggle', e => { if (e.newState === 'open') { this.caixa.style.minHeight = ''; this.campo.value = ''; this.#filtra(); } });
    this.caixa.addEventListener('toggle', e => { if (e.newState === 'open') { this.caixa.style.minHeight = `${this.caixa.offsetHeight}px`; this.#marca(this.#ativa, 'center'); } });
    this.campo.oninput = () => this.#filtra();
    this.campo.onkeydown = e => this.#tecla(e);
    this.lista.onpointerdown = e => e.preventDefault();
    this.lista.onclick = e => { const o = e.target.closest('[role=option]'); if (o) this.#escolhe(+o.dataset.i); };
    this.#mostra();
  }
  set opcoes(l) { this.#opcoes = l; this.#mostra(); }
  get opcoes() { return this.#opcoes; }
  set valor(v) { if (v !== this.#valor) { this.#valor = v; this.#mostra(); } }
  get valor() { return this.#valor; }
  set disabled(sim) { this.botao.disabled = sim; if (sim && this.caixa.matches(':popover-open')) this.caixa.hidePopover(); }
  get disabled() { return this.botao.disabled; }
  #mostra() { if (this.botao) $('span', this.botao).textContent = this.#opcoes.find(([v]) => v === this.#valor)?.[1] ?? this.#opcoes[0]?.[1] ?? ''; }
  #filtra() {
    const texto = this.campo.value.trim();
    this.#vistas = texto ? this.#opcoes.filter(([v, t]) => v !== '' && acha(t, texto)) : this.#opcoes;
    this.lista.innerHTML = this.#vistas.map(([v, t], i) => `<li role="option" id="${this.lista.id}${i}" data-i="${i}" aria-selected="${v === this.#valor}">${seguro(t)}</li>`).join('');
    this.lista.hidden = !this.#vistas.length;
    this.nota.textContent = this.#vistas.length ? '' : tr('Nada encontrado');
    this.#marca(texto ? 0 : Math.max(0, this.#vistas.findIndex(([v]) => v === this.#valor)));
  }
  #marca(i, bloco = 'nearest') {
    this.#ativa = Math.min(Math.max(i, 0), this.#vistas.length - 1);
    $$('.ativa', this.lista).forEach(o => o.classList.remove('ativa'));
    const o = this.lista.children[this.#ativa];
    if (!o) return this.campo.removeAttribute('aria-activedescendant');
    o.classList.add('ativa');
    o.scrollIntoView({ block: bloco });
    this.campo.setAttribute('aria-activedescendant', o.id);
  }
  #tecla(e) {
    const vai = { ArrowDown: this.#ativa + 1, ArrowUp: this.#ativa - 1, PageDown: this.#ativa + 8, PageUp: this.#ativa - 8 }[e.key];
    if (vai != null) { e.preventDefault(); this.#marca(vai); }
    if (e.key === 'Enter') { e.preventDefault(); this.#escolhe(this.#ativa); }
    if (e.key === 'Tab') this.caixa.hidePopover();
  }
  #escolhe(i) {
    const o = this.#vistas[i];
    if (!o) return;
    this.valor = o[0];
    this.caixa.hidePopover();
    this.botao.focus();
    this.dispatchEvent(new Event('change'));
  }
}
customElements.define('b4-procura', Procura);
