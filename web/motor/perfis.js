import { config } from './config.js';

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
    const igual = (a, b) => JSON.stringify(a) === JSON.stringify(b);
    for (const m of this.mudancas.splice(0)) if (config.perfis_voltam && igual(this.valor(m.chave), m.posto)) this.ajusta(m.chave, m.antes);
    const p = config.perfis.find(p => p.nome === nome);
    for (const [chave, posto] of Object.entries(p?.ajustes ?? {})) {
      const antes = this.valor(chave);
      if (igual(antes, posto)) continue;
      this.ajusta(chave, posto);
      this.mudancas.push({ chave, antes, posto });
    }
    this.ativo = p?.nome ?? null;
  }
}
