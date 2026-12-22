import { Vinculado } from '../vinculado.js';
import { calmo } from '../../../nucleo/dom.js';
import { COR, FORCA, mistura, RITMO, sino, suave } from './ondas.js';

const LINHAS = 30, QUADRO = 1000 / 30, PASSO = 7;
const TROCA = 1.25;

class Campo extends Vinculado {
  monta() {
    this.innerHTML = '<canvas aria-hidden="true"></canvas><i hidden></i>';
    this.tela = this.querySelector('canvas'); this.c = this.tela.getContext('2d'); this.amostra = this.querySelector('i');
    this.tempo = 0; this.fase = 0; this.ult = 0; this.nivel = 0; this.ritmo = 1;
    this.modo = 0; this.antes = 0; this.frente = 2;
    new ResizeObserver(() => this.mede()).observe(this.tela);
    this.anda = this.anda.bind(this);
  }
  connectedCallback() { super.connectedCallback(); this.vivo = true; requestAnimationFrame(this.anda); }
  disconnectedCallback() { super.disconnectedCallback(); this.vivo = false; }

  mostra(_, v) {
    const a = v.fone.ajustes, modo = v.fone.sincronizado ? a.modo : 0;
    if (modo !== this.modo) { this.antes = this.modo; this.modo = modo; this.frente = calmo.matches ? 2 : 0; }
    this.alvo = [0, a.nivel_anc, a.volume_ambiente, a.nivel_adaptativo ?? 2][modo] / 4;
    this.mudou = true;
  }
  mede() {
    const r = this.tela.getBoundingClientRect(), k = Math.min(2, devicePixelRatio || 1);
    this.w = r.width; this.h = r.height;
    if (!this.w) return;
    this.tela.width = this.w * k; this.tela.height = this.h * k;
    this.c.setTransform(k, 0, 0, k, 0, 0); this.desenha();
  }
  anda(t) {
    if (!this.vivo) return;
    requestAnimationFrame(this.anda);
    if (t - this.ult < QUADRO - 2 || !this.w || document.hidden) return;
    const dt = Math.min(.05, (t - this.ult) / 1000); this.ult = t;
    const trocando = this.frente < 2 || Math.abs(this.nivel - this.alvo) > .004;
    if (!document.hasFocus() && !trocando) return;
    this.nivel += (this.alvo - this.nivel) * Math.min(1, dt * 5);
    this.ritmo += (RITMO[this.modo] - this.ritmo) * Math.min(1, dt * 2);
    this.frente = Math.min(2, this.frente + dt / TROCA * 1.6);
    if (!calmo.matches) { this.tempo += dt; this.fase += dt * this.ritmo; this.desenha(); } else if (trocando || this.mudou) this.desenha();
    this.mudou = false;
  }
  desenha() {
    const { c, w, h, tempo, fase, nivel, modo, antes, frente } = this, meio = w / 2;
    const tinta = getComputedStyle(this.tela).color, cor = getComputedStyle(this.amostra).color;
    const g = c.createLinearGradient(0, 0, w, 0), some = cor.replace(/^rgb\((.*)\)$/, 'rgba($1, 0)');
    g.addColorStop(0, some); g.addColorStop(.5, cor); g.addColorStop(1, some);
    c.clearRect(0, 0, w, h); c.lineWidth = 1;
    const chegou = Math.min(1, frente);
    for (let l = 0; l < LINHAS; l++) {
      const y0 = h * (l + .5) / LINHAS, a = l / (LINHAS - 1), v = 1 - Math.abs(a - .46) * 1.7;
      if (v <= 0) continue;
      c.beginPath();
      for (let x = 0; x <= w + PASSO; x += PASSO) {
        const d = Math.hypot((x - meio) / meio, .063);
        let amp = FORCA[modo](d, a, tempo, nivel);
        if (frente < 2) {
          const k = suave(d - .12, d + .12, frente);
          amp = mistura(FORCA[antes](d, a, tempo, nivel), amp, k) + sino(d - frente, .09) * 1.3 * (1 - frente / 2);
        }
        amp *= 15 * v;
        const y = y0 + amp * (Math.sin(d * 15 + fase * 1.7 + l * .42) * .6 + Math.sin(d * 31 + fase * 2.6 - l * .8) * .4 * Math.sin(l * 1.3 + tempo * .3));
        if (x) c.lineTo(x, y); else c.moveTo(x, y);
      }
      const k = mistura(COR[antes](a, tempo, nivel), COR[modo](a, tempo, nivel), chegou), forca = .06 + v * .3;
      c.strokeStyle = tinta; c.globalAlpha = forca * (1 - k * .45); c.stroke();
      if (k > .02) { c.strokeStyle = g; c.globalAlpha = Math.min(1, forca * 2.2 * k); c.stroke(); }
    }
    c.globalAlpha = 1;
  }
}
customElements.define('b4-campo', Campo);
