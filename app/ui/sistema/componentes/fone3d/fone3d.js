import { Vinculado } from '../vinculado.js';
import { corDoFone } from '../../../nucleo/aparencia.js';
import { calmo } from '../../../nucleo/dom.js';
import { devolve, pega } from './palco.js';

const DESCANSO = 12_000, EMBALO = 1000 / 30;

class Fone3d extends Vinculado {
  monta() {
    const cena = this.getAttribute('cena');
    this.deLado = cena === 'gesto';
    this.livre = cena === 'livre' || this.deLado;
    this.tempo = 0;
  }
  connectedCallback() {
    super.connectedCallback();
    this.fim = new AbortController();
    this.pronta = this.prepara(this.fim.signal).catch(e => this.semTresD(e));
  }
  disconnectedCallback() {
    super.disconnectedCallback();
    this.fim.abort(); this.observa?.disconnect(); this.carregada = false; this.cor = this.arranjo = undefined;
    if (this.cena) devolve(this.cena);
    this.cena = null;
  }
  async prepara(signal) {
    const cena = await pega();
    if (signal.aborted) return devolve(cena);
    this.cena = cena; cena.voltou = () => this.acorda();
    this.replaceChildren(cena.tela);
    this.carregada = true;
    cena.deLado(this.deLado ? 'e' : null);
    this.observa = new ResizeObserver(() => this.mede()); this.observa.observe(this);
    this.mede();
    addEventListener('pointermove', e => { this.ponteiro = e; this.acorda(); }, { signal, passive: true });
    addEventListener('focus', () => this.acorda(), { signal });
    if (this.visao) this.mostra(undefined, this.visao);
    if (!this.livre) { cena.instala(); this.gira(); }
    this.classList.add('pronta');
    this.acorda();
  }
  semTresD(e) {
    console.warn('sem 3D:', e);
    this.innerHTML = `<img alt="Seus fones" src="img/${this.visao ? corDoFone(this.visao) : 'Black'}-e.png">`;
  }
  mede() {
    const { clientWidth: w, clientHeight: h } = this;
    this.visivel = Boolean(w && h);
    if (this.visivel) { this.cena.tamanho(w, h); this.acorda(); }
  }
  gira(n = 1) { if (this.carregada && !calmo.matches) { this.cena.gira(n); this.acorda(); } }
  gesto(tipo) {
    if (!this.carregada) return;
    this.cena.gesto.cor(getComputedStyle(this).color);
    this.cena.gesto.faz(tipo); this.acorda();
  }
  olha({ clientX, clientY }) {
    const r = this.getBoundingClientRect(), entre = n => Math.max(-1, Math.min(1, n));
    this.cena.olhar = { x: entre((clientX - r.x - r.width / 2) / innerWidth * 2), y: entre((clientY - r.y - r.height / 2) / innerHeight * 2) };
    this.ponteiro = null;
  }
  acorda() {
    this.ate = performance.now() + DESCANSO;
    if (!this.rodando && this.carregada && this.visivel) { this.rodando = true; this.ult = performance.now(); requestAnimationFrame(t => this.quadro(t)); }
  }
  quadro(t) {
    if (!this.carregada || !this.visivel) { this.rodando = false; return; }
    if (this.ponteiro) { this.olha(this.ponteiro); this.mexe = true; }
    if (this.mexe || t - this.ult > EMBALO - 4) {
      const dt = Math.min(.05, Math.max(0, (t - this.ult) / 1000));
      if (!calmo.matches) this.tempo += dt;
      this.mexe = this.cena.passo(dt, this.tempo);
      this.ult = t;
      if (this.mexe) this.ate = Math.max(this.ate, t + 500);
    }
    if (t < this.ate && !document.hidden) requestAnimationFrame(x => this.quadro(x)); else this.rodando = false;
  }
  mostra(_, v) {
    if (!this.carregada) return;
    const c = corDoFone(v), f = v.fone;
    if (c !== this.cor) { this.cor = c; this.cena.cor(c); this.acorda(); }
    if (this.livre) return;
    const dentro = l => l === 'no_estojo' || l === 'estojo_fechado', e = f.sincronizado && dentro(f.lugar_e), d = f.sincronizado && dentro(f.lugar_d);
    const agora = [e, d, f.sincronizado].join();
    if (agora === this.arranjo) return;
    const conectou = this.arranjo && !this.arranjo.endsWith('true') && f.sincronizado;
    this.arranjo = agora;
    this.cena.arruma({ e: !e, d: !d, estojo: e || d, aberto: e || d });
    if (conectou) this.gira();
    this.acorda();
  }
}
customElements.define('b4-fone3d', Fone3d);
