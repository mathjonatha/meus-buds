import { agora } from './tempo.js';

const EMENDA = 2.5, DESPEDIDA = 30, SILENCIO = 2000, CAIXA = 'sons-dos-buds';
const ganho = v => (v / 100) ** 2 * 4;

function gera(c, id) {
  const taxa = c.sampleRate, n = Math.floor(taxa * (45 + EMENDA)), b = c.createBuffer(2, n, taxa);
  const canal = () => {
    const v = new Float32Array(n), p = [0, 0, 0, 0, 0, 0];
    let m = 0, g = 0, soma = 0;
    for (let i = 0; i < n; i++) {
      const x = Math.random() * 2 - 1;
      if (id === 'branco') v[i] = x;
      else if (id === 'rosa') {
        p[0] = .99886 * p[0] + x * .0555179; p[1] = .99332 * p[1] + x * .0750759; p[2] = .969 * p[2] + x * .153852; p[3] = .8665 * p[3] + x * .3104856; p[4] = .55 * p[4] + x * .5329522; p[5] = -.7616 * p[5] - x * .016898;
        v[i] = p[0] + p[1] + p[2] + p[3] + p[4] + p[5] + x * .5362;
      } else if (id === 'marrom') { m = .998 * m + .02 * x; v[i] = m; } else { m = .985 * m + .02 * x; g = .9985 * g + .004 * x; v[i] = m + g * 2 + x * .012; }
      soma += v[i] * v[i];
    }
    const k = ({ branco: .035, rosa: .055 }[id] ?? .08) / Math.sqrt(soma / n);
    return v.map(x => x * k);
  };
  const e = canal(), d = canal();
  b.copyToChannel(e, 0); b.copyToChannel(d.map((x, i) => x * .94 + e[i] * .35), 1);
  return b;
}
export function emenda(b) {
  const n = Math.min(Math.floor(EMENDA * b.sampleRate), Math.floor(b.length / 3)), fim = b.length - n;
  for (let k = 0; k < b.numberOfChannels; k++) {
    const v = b.getChannelData(k);
    for (let i = 0; i < n; i++) { const a = (i + .5) / n * Math.PI / 2; v[fim + i] = v[i] * Math.sin(a) + v[fim + i] * Math.cos(a); }
  }
  return { som: b, volta: n / b.sampleRate };
}
async function arquivo(id) {
  const url = new URL(`../sons/${id}.m4a`, import.meta.url), caixa = await globalThis.caches?.open(CAIXA).catch(() => null);
  const tem = await caixa?.match(url);
  if (tem) return tem.arrayBuffer();
  const r = await fetch(url);
  if (!r.ok) throw new Error(r.status);
  await caixa?.put(url, r.clone()).catch(() => {});
  return r.arrayBuffer();
}

export class Ambiente {
  constructor({ config, gerados, mudou, falhou }) { Object.assign(this, { config, gerados, mudou, falhou, prontos: new Map(), abrindo: new Map(), noFone: false, tocando: new Map(), vez: 0, situacao: { ligado: false, carregando: false, esperando: false, fim: null } }); }
  poe(s) { Object.assign(this.situacao, s); this.mudou(); }
  async liga(noFone = false) {
    if (!this.config.ambiente_sons.length) return;
    clearTimeout(this.sono); this.noFone = noFone;
    this.c ??= new AudioContext(); this.c.resume();
    if (!this.mestre) { this.mestre = this.c.createGain(); this.volume = this.c.createGain(); this.volume.connect(this.mestre).connect(this.c.destination); }
    this.mestre.gain.cancelScheduledValues(0); this.mestre.gain.setValueAtTime(1, this.c.currentTime);
    this.volume.gain.value = ganho(this.config.ambiente_volume);
    this.poe({ ligado: true, esperando: false });
    this.marca();
    await this.troca();
  }
  marca() {
    clearInterval(this.relogio);
    const s = this.config.ambiente_minutos * 60, t = this.c.currentTime, g = this.mestre.gain;
    this.ate = s ? agora() + s * 1000 : null;
    g.cancelScheduledValues(0); g.setValueAtTime(1, t);
    if (s) {
      g.setValueAtTime(1, t + Math.max(0, s - DESPEDIDA)); g.linearRampToValueAtTime(0, t + s);
      this.relogio = setInterval(() => { if (agora() >= this.ate) this.desliga(); }, 1000);
    }
    this.poe({ fim: s ? Math.floor(Date.now() / 1000) + s : null });
  }
  usa(id) { return this.situacao.ligado && this.config.ambiente_sons.includes(id); }
  async traz(id) {
    try {
      if (!this.usa(id)) return true;
      const x = emenda(this.gerados.has(id) ? gera(this.c, id) : await this.c.decodeAudioData(await arquivo(id)));
      if (this.usa(id)) this.prontos.set(id, x);
      return true;
    } catch { return false; } finally { this.abrindo.delete(id); }
  }
  abre(id) {
    if (this.prontos.has(id)) return null;
    if (!this.abrindo.has(id)) this.abrindo.set(id, Promise.resolve().then(() => this.traz(id)));
    return this.abrindo.get(id);
  }
  async troca() {
    const vez = ++this.vez, quer = [...this.config.ambiente_sons];
    this.poe({ carregando: quer.some(id => !this.prontos.has(id)) });
    const abertos = await Promise.all(quer.map(id => this.abre(id)));
    if (vez !== this.vez || !this.situacao.ligado) return;
    if (abertos.includes(false)) this.falhou();
    const tem = quer.filter(id => this.prontos.has(id));
    if (!tem.length) return this.desliga();
    for (const [id, x] of this.tocando) if (!tem.includes(id)) this.cala(id, x);
    if (!this.situacao.esperando) for (const id of tem) this.toca(id, 1 / Math.sqrt(tem.length));
    for (const id of this.prontos.keys()) if (!tem.includes(id)) this.prontos.delete(id);
    this.poe({ carregando: false });
  }
  toca(id, forca) {
    const t = this.c.currentTime;
    let x = this.tocando.get(id);
    if (!x) {
      x = { fonte: this.c.createBufferSource(), ganho: this.c.createGain() };
      const { som, volta } = this.prontos.get(id);
      x.fonte.buffer = som; x.fonte.loop = true; x.fonte.loopStart = volta; x.fonte.loopEnd = som.duration; x.ganho.gain.value = 0;
      x.fonte.connect(x.ganho).connect(this.volume); x.fonte.start();
      this.tocando.set(id, x);
    }
    x.ganho.gain.cancelScheduledValues(t); x.ganho.gain.setTargetAtTime(forca, t, .6);
  }
  cala(id, x, em = .5) {
    const t = this.c.currentTime;
    x.ganho.gain.cancelScheduledValues(t); x.ganho.gain.setTargetAtTime(0, t, em); x.fonte.stop(t + em * 6);
    this.tocando.delete(id);
  }
  perdeuOFone() {
    if (!this.situacao.ligado || !this.noFone || this.situacao.esperando) return;
    for (const [id, x] of this.tocando) this.cala(id, x, .02);
    this.poe({ esperando: true });
  }
  voltouOFone() {
    if (!this.situacao.ligado || !this.situacao.esperando) return;
    this.poe({ esperando: false });
    this.troca();
  }
  desliga() {
    this.vez++; clearInterval(this.relogio); clearTimeout(this.sono);
    for (const [id, x] of this.tocando) this.cala(id, x, .25);
    this.sono = setTimeout(() => { if (!this.situacao.ligado) this.c?.suspend(); }, SILENCIO);
    this.prontos.clear();
    this.poe({ ligado: false, carregando: false, esperando: false, fim: null });
  }
  configurou(partes) {
    if (!this.situacao.ligado) return;
    if (!this.config.ambiente_sons.length) return this.desliga();
    if ('ambiente_volume' in partes) this.volume.gain.setTargetAtTime(ganho(this.config.ambiente_volume), this.c.currentTime, .1);
    if ('ambiente_minutos' in partes) this.marca();
    if ('ambiente_sons' in partes) this.troca();
  }
}
