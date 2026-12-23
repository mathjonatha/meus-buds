import { $ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { chama } from '../nucleo/ponte.js';
import { tr } from '../nucleo/idioma.js';

export function abreFabrica() {
  const d = document.createElement('dialog');
  d.innerHTML = `<h1>${tr('Restaurar de fábrica?')}</h1><p>${tr('O fone apaga os ajustes, o nome e todos os aparelhos pareados, inclusive o celular. Não dá para desfazer. O firmware não é alterado.')}</p><p id="f-aviso" class="nota"></p>
    <label>${tr('Digite RESTAURAR para confirmar')}<input type="text" autocomplete="off" spellcheck="false" style="margin-top:8px"></label>
    <div class="fim"><button type="button" class="botao" id="f-nao">${tr('Cancelar')}</button><button type="button" class="botao perigo" id="f-sim" disabled>${tr('Restaurar')}</button></div>`;
  document.body.append(d);
  const i = $('input', d), s = $('#f-sim', d); let pode = false;
  const confere = () => { s.disabled = !pode || i.value.trim().toUpperCase() !== tr('RESTAURAR'); };
  const solta = ouve(v => {
    const usando = [v.fone.lugar_e, v.fone.lugar_d].includes('no_ouvido');
    pode = v.fone.sincronizado && !usando;
    $('#f-aviso', d).textContent = usando ? tr('Tire os fones do ouvido para continuar.') : tr('Deixe os fones no estojo aberto e carregados.');
    confere();
  });
  i.oninput = confere;
  $('#f-nao', d).onclick = () => d.close();
  s.onclick = () => { chama('restaurar_fabrica', { texto: i.value }); d.close(); };
  d.onclose = () => { solta(); d.remove(); };
  d.showModal();
}
