import { Vinculado } from '../vinculado.js';
import { $, $$, calmo, novoId, seguro } from '../../../nucleo/dom.js';
import { ajusta, configura } from '../../../nucleo/loja.js';
import { EQ, minhaCurva } from '../../../nucleo/textos.js';
import { opcoesHtml } from '../menu/menu.js';
import { bandasDe, FREQ, traco } from './curva.js';
import { enviaCurva, recebeCurva, salvaCurva } from '../../../telas/curva.js';
import { tr } from '../../../nucleo/idioma.js';

const ALTO = 280, FUNDO = 244, MARGEM = 34, Y = v => 122 - v * 10.6;

class Equalizador extends Vinculado {
  get campo() { return 'eq'; }

  get largura() { return this.w ?? 860; }
  x(i) { return MARGEM + i * (this.largura - MARGEM * 2) / 8; }

  monta() {
    this.curva = Array(9).fill(0);
    this.mini = this.hasAttribute('mini');
    if (this.mini) { this.innerHTML = '<svg viewBox="0 0 200 44" preserveAspectRatio="none" aria-hidden="true"><path/></svg>'; return; }
    const linha = (v, c = '') => `<line ${c} x1="0" y1="${Y(v)}" y2="${Y(v)}"/>`;
    const tinta = novoId();
    this.innerHTML = `<label class="linha"><span class="rotulo">${tr('Curva')}</span><select>${opcoesHtml(EQ)}</select></label>
      <svg class="curva-area" role="group" aria-label="${tr('Curva do equalizador de 9 bandas')}"><linearGradient id="${tinta}" x2="0" y2="1"><stop/><stop offset="1"/></linearGradient>${[8, 4, -4, -8].map(v => linha(v)).join('')}${linha(0, 'class="zero"')}<path class="area" fill="url(#${tinta})"/><path class="curva"/>
      ${FREQ.map((f, i) => `<g class="banda" tabindex="0" role="slider" aria-label="${tr('{0} hertz', f)}" aria-valuemin="-10" aria-valuemax="10" data-b="${i}"><rect height="${FUNDO}"/><circle r="7"/><text class="v"></text><text class="hz" y="${ALTO - 8}">${f}</text></g>`).join('')}</svg>
      <div class="salvos"></div>`;
    this.svg = $('.curva-area', this);
    this.pronta = $('select', this);
    this.pronta.onchange = () => ajusta('eq', +this.pronta.value);
    this.ligaArraste();
    new ResizeObserver(() => this.mede()).observe(this.svg);
    this.svg.onkeydown = e => {
      const g = e.target.closest('.banda'), d = { ArrowUp: 1, ArrowRight: 1, ArrowDown: -1, ArrowLeft: -1 }[e.key];
      if (g && d) { e.preventDefault(); this.muda(+g.dataset.b, this.curva[g.dataset.b] + d); this.manda(); }
    };
    this.ligaSalvos();
  }
  mede() {
    const w = this.svg.clientWidth;
    if (!w || w === this.w) return;
    this.w = w;
    this.svg.setAttribute('viewBox', `0 0 ${w} ${ALTO}`);
    $$('line', this.svg).forEach(l => l.setAttribute('x2', w));
    const vao = (w - MARGEM * 2) / 8;
    $$('.banda', this).forEach((g, i) => {
      const x = this.x(i), r = $('rect', g);
      r.setAttribute('x', x - vao / 2); r.setAttribute('width', vao);
      $('circle', g).setAttribute('cx', x);
      $$('text', g).forEach(t => t.setAttribute('x', x));
    });
    this.pinta();
  }
  ligaArraste() {
    let g = null;
    const move = e => { const r = this.svg.getBoundingClientRect(); this.muda(+g.dataset.b, (122 - (e.clientY - r.top)) / 10.6); };
    this.svg.onpointerdown = e => {
      g = e.target.closest('.banda');
      if (!g) return;
      e.preventDefault(); this.svg.setPointerCapture(e.pointerId); g.classList.add('pega'); this.arrasta = true;
      g.focus({ focusVisible: false }); move(e);
    };
    this.svg.onpointermove = e => { if (g) move(e); };
    this.svg.onpointerup = this.svg.onpointercancel = () => { if (!g) return; g.classList.remove('pega'); g = null; this.arrasta = false; this.manda(); };
  }
  ligaSalvos() {
    const area = $('.salvos', this);
    area.onclick = e => {
      const { usa, apaga, salva, envia, recebe } = e.target.closest('button')?.dataset ?? {}, l = this.visao.config.eq_salvos;
      if (usa) ajusta('eq_bandas', l[usa].bandas);
      if (apaga) configura({ eq_salvos: l.filter((_, i) => i !== +apaga) });
      if (envia) enviaCurva(l[envia]);
      if (recebe != null) recebeCurva();
      if (salva != null) this.nomeia(area);
    };
  }
  nomeia(area) {
    area.innerHTML = `<input type="text" maxlength="24" placeholder="${tr('Nome desta curva')}" aria-label="${tr('Nome desta curva')}">`;
    const i = $('input', area); let feito = false;
    i.focus();
    const fim = ok => {
      if (feito) return; feito = true;
      const nome = i.value.trim();
      this.salvosAntes = null;
      i.remove();
      if (ok && nome) salvaCurva({ nome, bandas: this.curva.map(Math.round) });
      else this.pintaSalvos(this.visao);
    };
    i.onkeydown = e => { if (e.key === 'Enter') fim(true); if (e.key === 'Escape') fim(false); };
    i.onblur = () => fim(false);
  }
  muda(i, v) {
    cancelAnimationFrame(this.quadro);
    this.curva = this.curva.map(Math.round);
    this.curva[i] = Math.max(-10, Math.min(10, Math.round(v)));
    this.pinta();
  }
  manda() { ajusta('eq_bandas', this.curva.map(Math.round)); }

  mostra(_, v) {
    const a = v.fone.ajustes;
    if (!this.mini) {
      this.pronta.options[EQ.findIndex(([k]) => k === 7)].textContent = minhaCurva(v);
      if (!this.pronta.matches(':open')) this.pronta.value = a.eq;
      this.pintaSalvos(v);
    }
    const alvo = bandasDe(a);
    if (this.arrasta || String(alvo) === this.alvo) return;
    const primeira = this.alvo == null;
    this.alvo = String(alvo);
    this.vai(alvo, primeira);
  }
  vai(para, direto) {
    cancelAnimationFrame(this.quadro);
    const de = [...this.curva], t0 = performance.now(), dur = direto || calmo.matches ? 1 : 420;
    const passo = t => {
      const k = Math.min(1, Math.max(0, (t - t0) / dur)), s = 1 - (1 - k) ** 4;
      this.curva = de.map((v, i) => v + (para[i] - v) * s);
      this.pinta();
      if (k < 1) this.quadro = requestAnimationFrame(passo);
    };
    this.quadro = requestAnimationFrame(passo);
  }
  pinta() {
    if (this.mini) return $('path', this).setAttribute('d', traco(this.curva, i => 3 + i * 24.25, v => 22 - v * 1.9));
    const d = traco(this.curva, i => this.x(i), Y);
    $('.curva', this).setAttribute('d', d); $('.area', this).setAttribute('d', `${d}L${this.x(8)} ${FUNDO}L${this.x(0)} ${FUNDO}Z`);
    $$('.banda', this).forEach((g, i) => {
      const v = this.curva[i], r = Math.round(v), t = $('.v', g);
      $('circle', g).setAttribute('cy', Y(v)); t.setAttribute('y', Y(v) + (v > 8 ? 30 : -18));
      t.textContent = (r > 0 ? '+' : '') + r;
      g.setAttribute('aria-valuenow', r); g.setAttribute('aria-valuetext', tr('{0} decibéis', r));
    });
  }
  pintaSalvos(v) {
    const l = v.config.eq_salvos, meu = v.fone.ajustes.eq === 7, chave = JSON.stringify(l) + meu;
    if (chave === this.salvosAntes || $('.salvos input', this)) return;
    this.salvosAntes = chave;
    $('.salvos', this).innerHTML = l.map((s, i) => `<span class="ficha"><button type="button" data-usa="${i}">${seguro(s.nome)}</button><button type="button" data-envia="${i}" title="${tr('Copiar link')}" aria-label="${tr('Copiar o link de {0}', seguro(s.nome))}"><svg viewBox="0 0 24 24"><path d="M10 14a4 4 0 0 0 5.700 0l3-3a4 4 0 0 0-5.700-5.700l-1 1M14 10a4 4 0 0 0-5.700 0l-3 3a4 4 0 0 0 5.700 5.700l1-1"/></svg></button><button type="button" data-apaga="${i}" aria-label="${tr('Apagar {0}', seguro(s.nome))}">✕</button></span>`).join('') + (meu ? `<button type="button" class="elo" data-salva>${tr('Salvar esta curva')}</button>` : '') + `<button type="button" class="elo" data-recebe>${tr('Adicionar por link')}</button>`;
  }
}
customElements.define('b4-equalizador', Equalizador);
