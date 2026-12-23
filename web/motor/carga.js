import { noEstojo } from './estojo.js';

export class Carga {
  constructor() { this.desligou(); }
  desligou() { Object.assign(this, { faltava: [false, false], avisou: false }); }

  confere(f) {
    const lugares = [f.lugar_e, f.lugar_d], dentro = [f.bateria_e, f.bateria_d].map((b, i) => noEstojo(lugares[i]) ? b : null);
    this.faltava = lugares.map((l, i) => noEstojo(l) && (this.faltava[i] || (dentro[i] !== null && dentro[i] < 100)));
    const niveis = dentro.filter(n => n !== null);
    if (niveis.some(n => n < 95)) this.avisou = false;
    if (this.avisou || niveis.some(n => n < 100) || !dentro.some((n, i) => n !== null && this.faltava[i])) return null;
    this.avisou = true;
    return dentro;
  }
}
