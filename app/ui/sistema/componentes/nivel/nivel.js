import { Vinculado } from '../vinculado.js';
import { configura } from '../../../nucleo/loja.js';
import { novoId, seguro } from '../../../nucleo/dom.js';
import { tr } from '../../../nucleo/idioma.js';

const RITMO = 60;

class Nivel extends Vinculado {
  monta() {
    const g = (n, p) => this.getAttribute(n) ?? p, id = novoId();
    this.min = +g('min', 0); this.max = +g('max', 4); this.formato = g('formato', 'de');
    this.innerHTML = `<div class="linha"><label class="rotulo" for="${id}">${seguro(this.titulo)}${this.descricao ? `<small>${seguro(this.descricao)}</small>` : ''}</label><input id="${id}" type="range" min="${this.min}" max="${this.max}" step="${g('passo', 1)}"><output></output></div>`;
    this.entrada = this.querySelector('input');
    this.saida = this.querySelector('output');
    if (this.formato === 'de') { this.entrada.classList.add('contado'); this.entrada.style.setProperty('--vaos', this.max - this.min); }
    this.entrada.oninput = () => { this.pinta(); if (this.campo) this.define(+this.entrada.value); else this.passa(); };
    this.entrada.onchange = () => { if (!this.campo) this.para(); };
  }
  passa() {
    if (this.vez) { this.falta = true; return; }
    configura({ [this.getAttribute('config')]: +this.entrada.value }, true);
    this.vez = setTimeout(() => { this.vez = null; if (this.falta) { this.falta = false; this.passa(); } }, RITMO);
  }
  para() {
    clearTimeout(this.vez); this.vez = null; this.falta = false;
    this.define(+this.entrada.value);
  }
  mostra(v) {
    if (!this.entrada.matches(':active')) this.entrada.value = v ?? this.min;
    this.pinta();
  }
  pinta() {
    const v = +this.entrada.value, p = (v - this.min) / (this.max - this.min) * 100, s = this.entrada.style;
    const meio = (this.min + this.max) / 2, lados = this.formato === 'lados';
    const volta = lados && p < 50;
    s.setProperty('--inicio', lados ? Math.min(50, p) : 0);
    s.setProperty('--borda', lados ? '7px' : '0px');
    s.setProperty('--p', lados ? Math.max(50, p) : p);
    s.setProperty('--nasce', volta ? 'var(--cor)' : 'var(--fraca)');
    s.setProperty('--chega', volta ? 'var(--fraca)' : 'var(--cor)');
    this.saida.textContent = lados ? (v === meio ? tr('Centro') : v < meio ? tr('{0} E', meio - v) : tr('{0} D', v - meio))
      : this.formato === 'de' ? tr('{0} de {1}', v - this.min + 1, this.max - this.min + 1) : v + this.formato;
    this.entrada.setAttribute('aria-valuetext', this.saida.textContent);
  }
}
customElements.define('b4-nivel', Nivel);
