import { config, junta } from './config.js';
import { comando, pede } from './nucleo.js';
import { emite, erro } from './sinais.js';
import { agora } from './tempo.js';
import { tr } from '../nucleo/idioma.js';

const MANTER = 2000, AULA = 6000, DESISTE = 12_000, TESTE = 10_000, CURVADO = 180_000;

export class Cabeca {
  constructor({ envia, age, aviso, mudou }) { Object.assign(this, { envia, age, aviso, mudou }); this.desligou(); }
  desligou() { Object.assign(this, { inicio: 0, mantido: 0, ensino: null, testando: 0, curvado: 0 }); }
  prepara() { pede('cabeca_inicia', { sim: config.eixo_sim, nao: config.eixo_nao }); }

  tique(f, usando) {
    this.confere();
    const t = agora(), quer = f.sincronizado && usando && (t < this.testando || this.ensino || config.gestos_cabeca || config.postura);
    if (quer && !this.inicio) {
      this.prepara();
      this.antes = f.ajustes.rastreio; this.inicio = this.mantido = t;
      this.envia(comando('espacial', f.ajustes.espacial, true)); this.envia(comando('sensor_liga'));
    } else if (quer && t - this.mantido >= MANTER) {
      this.mantido = t; this.envia(comando('sensor_mantem'));
    } else if (!quer && this.inicio) {
      this.inicio = this.curvado = 0;
      this.envia(comando('sensor_desliga')); this.envia(comando('espacial', f.ajustes.espacial, this.antes));
    }
  }
  moveu(q) {
    if (!this.inicio) return;
    const t = agora();
    if (this.ensino) { this.ensino.fim ??= t + AULA; this.ensino.leituras.push(q); return; }
    const { sim, inclinacao } = pede('cabeca_passo', { q, t: (t - this.inicio) / 1000 });
    if (sim !== null) {
      emite('gesto', { sim });
      if (config.gestos_cabeca && t >= this.testando) this.age(sim ? config.gesto_sim : config.gesto_nao);
    }
    if (!config.postura || inclinacao === null || inclinacao < config.postura_graus) { this.curvado = 0; return; }
    this.curvado ||= t;
    if (t - this.curvado >= CURVADO) { this.curvado = t; this.aviso(); }
  }
  testa() { this.testando = agora() + TESTE; }
  ensina(sim, usando) {
    if (!usando) return erro('ensinar', tr('Coloque os fones no ouvido primeiro.'));
    this.ensino = { sim, desiste: agora() + DESISTE, leituras: [] };
  }
  confere() {
    const e = this.ensino;
    if (!e || agora() < (e.fim ?? e.desiste)) return;
    this.ensino = null;
    const eixo = pede('cabeca_aprende', { leituras: e.leituras });
    if (eixo) { junta({ [e.sim ? 'eixo_sim' : 'eixo_nao']: eixo }); this.prepara(); }
    emite('ensinou', { sim: e.sim, ok: Boolean(eixo) });
    this.mudou();
  }
  centraliza() { pede('cabeca_centraliza'); this.curvado = 0; }
}
