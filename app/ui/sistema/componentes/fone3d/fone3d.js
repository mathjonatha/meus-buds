import { Vinculado } from '../vinculado.js';
import { corDoFone } from '../../../nucleo/aparencia.js';
import { calmo } from '../../../nucleo/dom.js';
import { Cena } from './cena.js';

const DESCANSO = 12_000;

class Fone3d extends Vinculado {
  monta() {
    this.innerHTML = '<canvas role="img" aria-label="Seus fones"></canvas>';
    this.tela = this.firstChild;
    const cena = this.getAttribute('cena');
    this.deLado = cena === 'gesto';
    this.livre = cena === 'livre' || this.deLado;
    this.pronta = this.prepara().catch(e => this.semTresD(e));
  }
  disconnectedCallback() {
    super.disconnectedCallback();
    this.fim.abort(); this.carregada = false; this.cena?.fecha();
  }
  async prepara() {
    this.fim = new AbortController();
    const opcoes = { signal: this.fim.signal };
    this.cena = new Cena(this.tela);
    await this.cena.abre();
    if (!this.isConnected) return;
    this.carregada = true;
    this.classList.add('pronta');
    new ResizeObserver(() => this.mede()).observe(this);
    this.mede();
    addEventListener('pointermove', e => {
      const r = this.getBoundingClientRect();
      this.cena.olhar = { x: Math.max(-1, Math.min(1, (e.clientX - r.x - r.width / 2) / innerWidth * 2)), y: Math.max(-1, Math.min(1, (e.clientY - r.y - r.height / 2) / innerHeight * 2)) };
      this.acorda();
    }, opcoes);
    addEventListener('focus', () => this.acorda(), opcoes);
    if (this.visao) this.mostra(undefined, this.visao);
    if (this.deLado) { this.cena.deLado('e'); this.mede(); }
    if (!this.livre) { this.cena.instala(); this.gira(); }
    this.acorda();
  }
  semTresD(e) {
    console.warn('sem 3D:', e);
    this.innerHTML = `<img alt="Seus fones" src="img/${this.visao ? corDoFone(this.visao) : 'Black'}-e.png">`;
  }
  mede() { const { clientWidth: w, clientHeight: h } = this; if (w && h) { this.cena.tamanho(w, h); this.acorda(); } }
  gira(n = 1) { if (this.carregada && !calmo.matches) { this.cena.gira(n); this.acorda(); } }
  gesto(tipo) {
    if (!this.carregada) return;
    this.cena.gesto.cor(getComputedStyle(this).color);
    this.cena.gesto.faz(tipo); this.acorda();
  }
  acorda() {
    this.ate = performance.now() + DESCANSO;
    if (!this.rodando && this.carregada) { this.rodando = true; this.ult = performance.now(); requestAnimationFrame(t => this.quadro(t)); }
  }
  quadro(t) {
    if (!this.carregada) { this.rodando = false; return; }
    const mexe = this.cena.passo(Math.min(.05, Math.max(0, (t - this.ult) / 1000)), calmo.matches ? 0 : t / 1000);
    this.ult = t;
    if (mexe) this.ate = Math.max(this.ate, t + 500);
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
