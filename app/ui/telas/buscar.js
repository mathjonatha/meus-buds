import { $, $$ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age } from '../nucleo/ponte.js';
import { corDoFone } from '../nucleo/aparencia.js';

export function abreBusca() {
  const d = document.createElement('dialog');
  d.innerHTML = `<h1>Achar meus fones</h1><p></p><div class="achar">${[['e', 'Esquerdo'], ['d', 'Direito']].map(([l, t]) => `<button type="button" data-lado="${l}"><img alt=""><span>${t}</span></button>`).join('')}</div><div class="fim"><button type="button" class="botao ambos">Tocar os dois</button><button type="button" class="botao cheio fecha">Fechar</button></div>`;
  document.body.append(d);
  let lado = null;
  const toca = l => { if (lado === l) { lado = null; age('parar_busca'); } else { lado = l; age('buscar:' + l); } };
  $$('[data-lado]', d).forEach(b => { b.onclick = () => toca(b.dataset.lado); });
  $('.ambos', d).onclick = () => toca('ambos');
  $('.fecha', d).onclick = () => d.close();
  const solta = ouve(v => {
    const f = v.fone, usando = f.lugar_e === 'no_ouvido' || f.lugar_d === 'no_ouvido', pode = f.sincronizado && !usando;
    if (!v.buscando) lado = null;
    $('p', d).textContent = !f.sincronizado ? 'O fone não está conectado.' : usando ? 'Tire os fones do ouvido antes de tocar: o som é muito alto.' : v.buscando ? 'O som começa baixo e cresce aos poucos. Espere até um minuto.' : 'Escolha qual deve tocar. O som cresce aos poucos e é mais alto no estojo aberto.';
    $$('[data-lado]', d).forEach(b => {
      const l = b.dataset.lado, on = v.buscando && (lado === l || lado === 'ambos');
      b.disabled = !pode; b.classList.toggle('toca', on);
      $('img', b).src = `img/${corDoFone(v)}-${l}.png`;
    });
    const a = $('.ambos', d); a.disabled = !pode; a.textContent = lado === 'ambos' ? 'Parar' : 'Tocar os dois';
  });
  d.onclose = () => { if (lado) age('parar_busca'); solta(); d.remove(); };
  d.showModal();
}
