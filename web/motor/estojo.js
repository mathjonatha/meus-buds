export const noEstojo = l => l === 'no_estojo' || l === 'estojo_fechado';

export class Estojo {
  avisou = false;

  confere(f, limite) {
    const n = f.bateria_estojo || null;
    if (f.carregando_estojo || (n !== null && n > limite + 5)) return this.avisou = false;
    if (this.avisou || n === null || n > limite || !f.sincronizado || ![f.lugar_e, f.lugar_d].some(noEstojo)) return false;
    return this.avisou = true;
  }
}
