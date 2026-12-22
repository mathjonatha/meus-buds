import { chama, escuta } from '../../../nucleo/ponte.js';

const BURACO = 45 * 60;
class Grafico extends HTMLElement {
  async connectedCallback() {
    if (this.svg) return this.desenha();
    this.innerHTML = '<svg role="img"></svg><div class="legenda"><span><i class="le"></i>Esquerdo</span><span><i></i>Direito</span><span><i class="lc"></i>Estojo</span></div>';
    this.svg = this.querySelector('svg');
    new ResizeObserver(() => this.desenha()).observe(this.svg);
    escuta('historico', l => { this.lista = l; this.desenha(); });
    this.lista = await chama('historico');
    this.desenha();
  }
  desenha() {
    const w = this.svg.clientWidth, h = 170;
    if (!w || !this.lista) return;
    const fim = Date.now() / 1000, ini = fim - 3600 * +(this.getAttribute('horas') ?? 24), L = 38, B = 24;
    const x = t => L + (t - ini) / (fim - ini) * (w - L - 4), y = n => 8 + (100 - n) / 100 * (h - B - 8);
    const l = this.lista.filter(a => a.t >= ini);
    const linha = k => {
      let d = '', u = null;
      for (const a of l) {
        if (a[k] == null) { u = null; continue; }
        d += `${u != null && a.t - u < BURACO ? 'L' : 'M'}${x(a.t).toFixed(1)} ${y(a[k]).toFixed(1)}`;
        u = a.t;
      }
      return `<path class="${k}" d="${d}"/>`;
    };
    const rotulo = d => fim - ini > 172800 ? d.toLocaleDateString('pt-BR', { weekday: 'short', day: 'numeric' }) : d.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
    const horas = [0, .25, .5, .75].map(f => { const t = ini + (fim - ini) * f; return `<text x="${x(t)}" y="${h - 4}">${rotulo(new Date(t * 1000))}</text>`; }).join('');
    this.svg.setAttribute('viewBox', `0 0 ${w} ${h}`);
    const u = l.at(-1);
    this.svg.setAttribute('aria-label', u ? `Última leitura: esquerdo ${u.e ?? 'sem dado'}, direito ${u.d ?? 'sem dado'}, estojo ${u.c ?? 'sem dado'}` : 'Sem leituras');
    this.svg.innerHTML = [0, 50, 100].map(n => `<line x1="${L}" x2="${w}" y1="${y(n)}" y2="${y(n)}"/><text x="0" y="${y(n) + 4}">${n}%</text>`).join('') + horas + linha('c') + linha('d') + linha('e') + (l.length < 2 ? `<text x="${w / 2}" y="${h / 2}" text-anchor="middle">O histórico aparece conforme você usa o fone</text>` : '');
  }
}
customElements.define('b4-grafico', Grafico);
