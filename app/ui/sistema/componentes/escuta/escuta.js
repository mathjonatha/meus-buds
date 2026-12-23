import { Vinculado } from '../vinculado.js';
import { configura } from '../../../nucleo/loja.js';
import { age, chama } from '../../../nucleo/ponte.js';
import { PADRAO_DO_MICROFONE } from '../../../nucleo/plataforma.js';
import { opcoesHtml } from '../menu/menu.js';
import { tr } from '../../../nucleo/idioma.js';

class Escuta extends Vinculado {
  monta() {
    this.innerHTML = `<label class="linha"><span class="rotulo">${tr('Ouvir pelo microfone')}<small></small></span><input type="checkbox" role="switch" class="chave"></label>
      <div class="linha"><span class="rotulo">${tr('Microfone')}<small>${tr('O do próprio fone não entra: ele piora o som')}</small></span><select aria-label="${tr('Microfone')}"></select></div>
      <b4-nivel solto config="escuta_volume" min="50" max="800" passo="50" formato="%" titulo="${tr('Volume da escuta')}"></b4-nivel>`;
    [this.texto, this.chave, this.lista] = ['small', 'input', 'select'].map(s => this.querySelector(s));
    this.chave.onchange = () => age(this.chave.checked ? 'ouvir:sim' : 'ouvir:nao');
    this.lista.onchange = () => configura({ escuta_microfone: this.lista.value });
    this.atualiza = () => this.procura();
  }
  connectedCallback() { super.connectedCallback(); addEventListener('focus', this.atualiza); this.procura(); }
  disconnectedCallback() { super.disconnectedCallback(); removeEventListener('focus', this.atualiza); }

  async procura() {
    const achados = await chama('microfones') ?? [];
    this.lista.innerHTML = opcoesHtml([['', PADRAO_DO_MICROFONE], ...achados.map(m => [m.id, m.nome])]);
    this.escolhe();
  }
  escolhe() {
    const id = this.visao?.config.escuta_microfone ?? '';
    if (![...this.lista.options].some(o => o.value === id)) this.lista.add(new Option(tr('Desligado no momento'), id));
    this.lista.value = id;
  }
  mostra(_, v) {
    this.chave.checked = v.ouvindo;
    this.chave.disabled = !v.fone.sincronizado;
    this.texto.textContent = v.ouvindo ? tr('Ouvindo agora. O som chega com um pequeno atraso') : tr('Deixe o computador perto do som e ouça de longe, pelo fone');
    if (!this.lista.matches(':open')) this.escolhe();
  }
}
customElements.define('b4-escuta', Escuta);
