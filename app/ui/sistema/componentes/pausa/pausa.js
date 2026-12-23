import { Segmento } from '../segmento/segmento.js';
import { age } from '../../../nucleo/ponte.js';
import { $ } from '../../../nucleo/dom.js';
import { REGIAO, tr } from '../../../nucleo/idioma.js';

class Pausa extends Segmento {
  monta() {
    super.monta();
    this.insertAdjacentHTML('beforeend', '<p class="nota"></p>');
    this.nota = $('.nota', this);
  }
  define(minutos) { age(`pausar_em:${minutos}`); }
  mostra(_, v) {
    super.mostra(v.pausa?.minutos ?? 0);
    this.nota.textContent = v.pausa
      ? tr('Pausa às {0}', new Date(v.pausa.fim * 1000).toLocaleTimeString(REGIAO, { hour: '2-digit', minute: '2-digit' }))
      : tr('Para dormir ouvindo algo. Pausa o que estiver tocando aqui');
  }
}
customElements.define('b4-pausa', Pausa);
