import { $, $$ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age } from '../nucleo/ponte.js';
import { corDoFone } from '../nucleo/aparencia.js';
import { tr } from '../nucleo/idioma.js';

export function abreBusca() {
  const d = document.createElement('dialog');
  d.innerHTML = `<h1>${tr('Achar meus fones')}</h1><p></p><div class="achar">${[['e', tr('Esquerdo')], ['d', tr('Direito')]].map(([l, t]) => `<button type="button" data-lado="${l}"><img alt=""><span>${t}</span></button>`).join('')}</div><div class="fim"><button type="button" class="botao ambos">${tr('Tocar os dois')}</button><button type="button" class="botao cheio fecha">${tr('Fechar')}</button></div>`;
  document.body.append(d);
  let lado = null;
  const toca = l => { if (lado === l) { lado = null; age('parar_busca'); } else { lado = l; age('buscar:' + l); } };
  $$('[data-lado]', d).forEach(b => { b.onclick = () => toca(b.dataset.lado); });
  $('.ambos', d).onclick = () => toca('ambos');
  $('.fecha', d).onclick = () => d.close();
  const solta = ouve(v => {
    const f = v.fone, usando = f.lugar_e === 'no_ouvido' || f.lugar_d === 'no_ouvido', pode = f.sincronizado && !usando;
    if (!v.buscando) lado = null;
    $('p', d).textContent = !f.sincronizado ? tr('O fone não está conectado.') : usando ? tr('Tire os fones do ouvido antes de tocar: o som é muito alto.') : v.buscando ? tr('O som começa baixo e cresce aos poucos. Espere até um minuto.') : tr('Escolha qual deve tocar. O som cresce aos poucos e é mais alto no estojo aberto.');
    $$('[data-lado]', d).forEach(b => {
      const l = b.dataset.lado, on = v.buscando && (lado === l || lado === 'ambos');
      b.disabled = !pode; b.classList.toggle('toca', on);
      $('img', b).src = `img/${corDoFone(v)}-${l}.png`;
    });
    const a = $('.ambos', d); a.disabled = !pode; a.textContent = lado === 'ambos' ? tr('Parar') : tr('Tocar os dois');
  });
  d.onclose = () => { if (lado) age('parar_busca'); solta(); d.remove(); };
  d.showModal();
}
