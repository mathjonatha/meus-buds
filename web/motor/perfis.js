import { config } from './config.js';

const igual = (a, b) => JSON.stringify(a) === JSON.stringify(b);

export class Perfis {
  constructor(valor, ajusta) { Object.assign(this, { valor, ajusta, ativo: null, mudancas: [] }); }
  desligou() { this.ativo = null; this.mudancas = []; }
  usuarioMudou(chave) { this.mudancas = this.mudancas.filter(m => m.chave !== chave); }

  segura(chave, antes) {
    const m = this.mudancas.find(m => m.chave === chave);
    if (m) m.antes = antes;
    return Boolean(m);
  }
  troca(nome) {
    const p = config.perfis.find(p => p.nome === nome), quer = p?.ajustes ?? {}, base = {};
    for (const m of this.mudancas.splice(0)) if (config.perfis_voltam && igual(this.valor(m.chave), m.posto)) base[m.chave] = m.antes;
    const voltam = Object.keys(base).filter(chave => !(chave in quer));
    for (const chave of [...voltam, ...Object.keys(quer)]) {
      const antes = chave in base ? base[chave] : this.valor(chave), posto = chave in quer ? quer[chave] : antes;
      if (!igual(this.valor(chave), posto)) this.ajusta(chave, posto);
      if (!igual(antes, posto)) this.mudancas.push({ chave, antes, posto });
    }
    this.ativo = p?.nome ?? null;
  }
}
