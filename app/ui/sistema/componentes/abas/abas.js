import { tr } from '../../../nucleo/idioma.js';

const ABAS = {
  inicio: [tr('Início'), 'M7 4a4.200 4.200 0 0 0-4.200 4.200c0 2 1.400 3.700 3.200 4.100V18.500a1.900 1.900 0 0 0 3.800 0V8.200C9.800 5.900 8.800 4 7 4zM17 4a4.200 4.200 0 0 1 4.200 4.200c0 2-1.400 3.700-3.200 4.100V18.500a1.900 1.900 0 0 1-3.800 0V8.200C14.200 5.900 15.200 4 17 4z'],
  som: [tr('Som'), 'M4 10v4M8 6v12M12 3v18M16 8v8M20 10v4'],
  ia: [tr('Inteligência'), 'M12 4c.7 4.800 3.200 7.300 8 8-4.800.7-7.300 3.200-8 8-.7-4.800-3.200-7.300-8-8 4.800-.7 7.300-3.200 8-8z'],
  ajustes: [tr('Ajustes'), 'M4 7h9M19 7h1M4 17h1M11 17h9M16 4.500a2.500 2.500 0 1 1 0 5a2.500 2.500 0 1 1 0-5M8 14.500a2.500 2.500 0 1 1 0 5a2.500 2.500 0 1 1 0-5'],
};

class Abas extends HTMLElement {
  connectedCallback() {
    if (this.firstChild) return;
    this.innerHTML = `<nav aria-label="${tr('Seções')}">${this.getAttribute('itens').split(' ').map(i => `<button type="button" data-ir="${i}"><i aria-hidden="true"><svg viewBox="0 0 24 24"><path d="${ABAS[i][1]}"/></svg></i><span>${ABAS[i][0]}</span></button>`).join('')}</nav>`;
  }
}
customElements.define('b4-abas', Abas);
