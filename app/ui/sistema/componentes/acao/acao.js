import { Vinculado } from '../vinculado.js';
import { seguro } from '../../../nucleo/dom.js';
import { chama } from '../../../nucleo/ponte.js';
import { WEB } from '../../../nucleo/plataforma.js';
import { ACOES, nomeDaAcao } from '../../../nucleo/textos.js';
import { opcoesHtml } from '../menu/menu.js';
import { grava } from '../atalho/atalho.js';
import { tr } from '../../../nucleo/idioma.js';

const EXTRAS = WEB ? [] : [['abrir:', tr('Abrir um programa…')], ['teclas:', tr('Pressionar teclas…')]];

class Acao extends Vinculado {
  monta() {
    this.innerHTML = `<div class="linha"><span class="rotulo">${seguro(this.titulo)}${this.descricao ? `<small>${seguro(this.descricao)}</small>` : ''}</span><select aria-label="${seguro(this.titulo)}">${opcoesHtml([...ACOES, ...EXTRAS])}</select></div><div class="detalhe" hidden><span class="nota"></span><button type="button" class="tecla"></button></div>`;
    [this.selecao, this.detalhe, this.nota, this.botao] = ['select', '.detalhe', '.nota', '.tecla'].map(s => this.querySelector(s));
    this.selecao.onchange = () => {
      const v = this.selecao.value;
      if (v.endsWith(':')) { this.abreDetalhe(v); this.pede(v); } else this.define(v);
    };
    this.botao.onclick = () => this.pede(this.selecao.value);
  }
  async pede(tipo) {
    if (tipo === 'teclas:') return grava(this.botao, c => this.define('teclas:' + c));
    const p = await chama('escolher_programa');
    if (p) this.define('abrir:' + p); else this.recebe(this.visao);
  }
  abreDetalhe(tipo) {
    this.detalhe.hidden = false;
    this.botao.textContent = tipo === 'teclas:' ? tr('Gravar teclas') : tr('Escolher programa');
  }
  mostra(v) {
    if (this.selecao.matches(':open') || this.botao.classList.contains('grava')) return;
    const tipo = EXTRAS.find(([k]) => v?.startsWith(k))?.[0];
    this.selecao.value = tipo ?? v;
    this.detalhe.hidden = !tipo;
    if (tipo) { this.abreDetalhe(tipo); this.nota.textContent = nomeDaAcao(v); }
  }
}
customElements.define('b4-acao', Acao);
