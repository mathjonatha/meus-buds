import { emite } from './sinais.js';
import { espera } from './tempo.js';
import { escolhe, lembrada, Ligacao, presente, suporta, vigia } from './porta.js';
import { tr } from '../nucleo/idioma.js';

const ESPERAS = [1, 2, 4, 8, 15];

export class Conexao {
  constructor({ chegou, abriu, caiu, saiu, mudou }) { Object.assign(this, { chegou, abriu, caiu, saiu, mudou, situacao: 'procurando', porta: null, linha: null, vez: 0 }); }
  get longe() { return this.porta?.connected === false; }
  poe(s) { if (this.situacao !== s) { this.situacao = s; this.mudou(); } }

  async comeca() {
    if (!suporta()) return this.poe('sem_suporte');
    await this.reservaAba();
    vigia(p => { this.porta = p; this.tenta(); }, () => { this.saiu(); this.solta(); });
    addEventListener('pagehide', () => this.linha?.fecha());
    this.porta = await lembrada();
    if (!this.porta) return this.poe('nao_pareado');
    if (this.porta.connected) this.tenta(); else this.poe('desconectado');
  }
  reservaAba() {
    if (!navigator.locks) return;
    return new Promise(pronto => {
      const fica = () => { pronto(); return new Promise(() => {}); };
      navigator.locks.request('meus-buds-fone', { ifAvailable: true }, t => {
        if (t) return fica();
        this.poe('outra_aba');
        navigator.locks.request('meus-buds-fone', fica);
      });
    });
  }
  async pede() {
    if (this.situacao === 'sem_suporte' || this.situacao === 'outra_aba') return;
    if (!this.porta) {
      try { this.porta = await escolhe(); } catch (e) {
        if (e.name !== 'NotFoundError') emite('falhou', { chave: 'conectar', texto: tr('O navegador não liberou a conexão com os fones.') });
        return;
      }
    }
    return this.tenta(true);
  }
  async tenta(insistente = false) {
    if (this.linha || this.abrindo) return;
    this.abrindo = true;
    const vez = ++this.vez;
    this.poe('conectando');
    for (let i = 0; vez === this.vez; i++) {
      try {
        const l = await Ligacao.abre(this.porta, b => this.chegou(b), () => this.perdeu());
        if (vez !== this.vez) { this.abrindo = false; return l.fecha(); }
        this.linha = l; this.abrindo = false;
        this.poe('conectado');
        return this.abriu();
      } catch (e) {
        console.warn('não abriu o canal:', e.name, e.message);
        if (e.name === 'InvalidStateError') { try { await this.porta.close(); } catch {} }
        if (i >= (insistente ? 2 : ESPERAS.length) || !presente(this.porta) && !insistente) break;
        await espera(ESPERAS[i] * 1000);
      }
    }
    if (vez !== this.vez) return;
    this.abrindo = false;
    this.poe(this.porta.connected ? 'ocupado' : 'desconectado');
  }
  perdeu() {
    this.linha = null;
    this.caiu();
    if (this.porta && presente(this.porta) && this.porta.connected) this.tenta(); else this.poe('desconectado');
  }
  async solta() {
    this.vez++; this.abrindo = false;
    const l = this.linha;
    this.linha = null;
    if (l) { await l.fecha(); this.caiu(); }
    this.poe(this.porta ? 'desconectado' : 'nao_pareado');
  }
  async esquece() {
    const p = this.porta;
    this.porta = null;
    await this.solta();
    await p?.forget?.();
  }
  escreve(bytes) { return this.linha?.envia(bytes) ?? false; }
}
