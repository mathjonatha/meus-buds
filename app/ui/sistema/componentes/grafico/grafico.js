import { chama, escuta } from '../../../nucleo/ponte.js';
import { REGIAO, tr } from '../../../nucleo/idioma.js';

const BURACO = 45 * 60;
class Grafico extends HTMLElement {
  async connectedCallback() {
    this.ouvindo = escuta('historico', l => { this.lista = l; this.desenha(); });
    if (this.svg) return this.desenha();
    this.innerHTML = `<svg role="img"></svg><div class="legenda"><span><i class="le"></i>${tr('Esquerdo')}</span><span><i></i>${tr('Direito')}</span><span><i class="lc"></i>${tr('Estojo')}</span></div>`;
    this.svg = this.querySelector('svg');
    new ResizeObserver(() => this.desenha()).observe(this.svg);
    this.lista = await chama('historico');
    this.desenha();
  }
  disconnectedCallback() { this.ouvindo.then(f => f()); }
  desenha() {
    const w = this.svg?.clientWidth, h = 170;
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
    const rotulo = d => fim - ini > 172800 ? d.toLocaleDateString(REGIAO, { weekday: 'short', day: 'numeric' }) : d.toLocaleTimeString(REGIAO, { hour: '2-digit', minute: '2-digit' });
    const horas = [0, .25, .5, .75].map(f => { const t = ini + (fim - ini) * f; return `<text x="${x(t)}" y="${h - 4}">${rotulo(new Date(t * 1000))}</text>`; }).join('');
    this.svg.setAttribute('viewBox', `0 0 ${w} ${h}`);
    const u = l.at(-1);
    this.svg.setAttribute('aria-label', u ? tr('Última leitura: esquerdo {0}, direito {1}, estojo {2}', ...[u.e, u.d, u.c].map(n => n ?? '–')) : tr('Sem leituras'));
    this.svg.innerHTML = [0, 50, 100].map(n => `<line x1="${L}" x2="${w}" y1="${y(n)}" y2="${y(n)}"/><text x="0" y="${y(n) + 4}">${n}%</text>`).join('') + horas + linha('c') + linha('d') + linha('e') + (l.length < 2 ? `<text x="${w / 2}" y="${h / 2}" text-anchor="middle">${tr('O histórico aparece conforme você usa o fone')}</text>` : '');
  }
}
customElements.define('b4-grafico', Grafico);
