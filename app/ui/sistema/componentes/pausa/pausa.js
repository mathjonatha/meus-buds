import { Menu } from '../menu/menu.js';
import { age } from '../../../nucleo/ponte.js';
import { $ } from '../../../nucleo/dom.js';
import { REGIAO, tr } from '../../../nucleo/idioma.js';

export const horaDaPausa = p => tr('Pausa às {0}', new Date(p.fim * 1000).toLocaleTimeString(REGIAO, { hour: '2-digit', minute: '2-digit' }));

class Pausa extends Menu {
  get descricao() { return tr('Para dormir ouvindo algo. Pausa o que estiver tocando aqui'); }
  define(minutos) { age(`pausar_em:${minutos}`); }
  mostra(_, v) {
    super.mostra(v.pausa?.minutos ?? 0);
    $('small', this).textContent = v.pausa ? horaDaPausa(v.pausa) : this.descricao;
  }
}
customElements.define('b4-pausa', Pausa);
