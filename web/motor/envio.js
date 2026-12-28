import { agora, espera } from './tempo.js';

const RESPOSTA = 3000, SILENCIO = 400, PASSO = 60;
const EQ = 0x86, BANDAS = 0x89, SENSOR = 0xC3;

export class Envio {
  constructor({ escreve, venceu, enviado }) { Object.assign(this, { escreve, venceu, enviado, fila: [], pendentes: [], andando: false }); }

  limpa() { this.fila = []; this.pendentes = []; }
  get ocupado() { return this.pendentes.length > 0; }

  poe(c) {
    if (c.confirma && ![EQ, BANDAS, SENSOR].includes(c.id)) this.fila = this.fila.filter(x => x.id !== c.id);
    this.fila.push(c);
    if (c.silencioso) this.fila.push(c);
    this.anda();
  }
  aguarda(chave, c, antes, posto) {
    const i = this.pendentes.findIndex(p => p.chave === chave);
    if (i >= 0) antes = this.pendentes.splice(i, 1)[0].antes;
    this.pendentes.push({ comando: c, id: c.id, silencioso: c.silencioso, chave, antes, posto, prazo: agora() + (c.silencioso ? SILENCIO : RESPOSTA) });
    this.anda();
  }
  confirma(id) {
    const i = this.pendentes.findIndex(p => p.id === id);
    return i < 0 ? null : this.pendentes.splice(i, 1)[0];
  }
  async anda() {
    if (this.andando) return;
    this.andando = true;
    while (this.fila.length || this.pendentes.length) {
      const c = this.fila.shift();
      if (c) c.saiu = await this.escreve(c.quadro) || c.saiu;
      else for (const p of this.pendentes.filter(p => agora() >= p.prazo)) {
        this.pendentes.splice(this.pendentes.indexOf(p), 1);
        if (p.silencioso && p.comando.saiu) this.enviado(p); else this.venceu(p);
      }
      await espera(PASSO);
    }
    this.andando = false;
  }
}
