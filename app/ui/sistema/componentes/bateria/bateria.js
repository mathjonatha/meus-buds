import { Vinculado } from '../vinculado.js';
import { calmo } from '../../../nucleo/dom.js';
import { LUGARES } from '../../../nucleo/textos.js';
import { tr } from '../../../nucleo/idioma.js';

const NOMES = { e: tr('Esquerdo'), d: tr('Direito'), c: tr('Estojo') };
const CAMPOS = { e: ['bateria_e', 'carregando_e', 'lugar_e'], d: ['bateria_d', 'carregando_d', 'lugar_d'], c: ['bateria_estojo', 'carregando_estojo'] };

export const cargaHtml = (n, classe = '') => `<span class="carga ${n == null ? 'vazio' : ''} ${classe}" style="--n:${n ?? 0}"><i></i></span>`;
export const numero = n => n == null ? '–' : `${n}<small>%</small>`;

class Bateria extends Vinculado {
  monta() {
    this.lado = this.getAttribute('lado');
    this.innerHTML = `<div class="corpo">${cargaHtml(null)}<div><strong></strong><small class="nome"></small><small class="lugar"></small></div></div>`;
    [this.carga, this.numero, this.lugar] = ['.carga', 'strong', '.lugar'].map(s => this.querySelector(s));
    this.querySelector('.nome').textContent = NOMES[this.lado];
  }
  mostra(_, v) {
    const [b, c, l] = CAMPOS[this.lado], f = v.fone, n = f[b], carrega = f.sincronizado && f[c];
    this.carga.classList.toggle('vazio', n == null);
    this.carga.classList.toggle('baixa', n != null && n <= v.config.alerta_bateria && !carrega);
    this.carga.classList.toggle('carrega', Boolean(carrega));
    this.carga.style.setProperty('--n', n ?? 0);
    this.lugar.textContent = carrega ? tr('Carregando') : l ? (f.sincronizado ? LUGARES[f[l]] : tr('Desconectado')) : n == null ? tr('Abra o estojo para ler') : f.lugar_e.includes('estojo') || f.lugar_d.includes('estojo') ? tr('Aberto') : tr('Última leitura');
    if (n !== this.antes) this.conta(this.antes, n);
    this.antes = n;
  }
  conta(de, para) {
    cancelAnimationFrame(this.quadro);
    if (para == null || calmo.matches) { this.numero.innerHTML = numero(para); return; }
    const ini = de ?? 0, t0 = performance.now(), passo = t => {
      const k = Math.min(1, Math.max(0, (t - t0) / 1000));
      this.numero.innerHTML = numero(Math.round(ini + (para - ini) * (1 - (1 - k) ** 3)));
      if (k < 1) this.quadro = requestAnimationFrame(passo);
    };
    this.quadro = requestAnimationFrame(passo);
  }
}
customElements.define('b4-bateria', Bateria);
