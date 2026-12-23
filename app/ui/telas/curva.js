import { $ } from '../nucleo/dom.js';
import { atual, ajusta, configura, ouve } from '../nucleo/loja.js';
import { age } from '../nucleo/ponte.js';
import { WEB } from '../nucleo/plataforma.js';
import { leCurva, linkDaCurva, linkDoApp, NOME_MAXIMO } from '../nucleo/curva_por_link.js';
import { traco } from '../sistema/componentes/equalizador/curva.js';
import { recado } from '../sistema/componentes/recado/recado.js';
import { tr } from '../nucleo/idioma.js';

export async function enviaCurva(c) {
  try {
    await navigator.clipboard.writeText(linkDaCurva(c));
    recado(tr('Link copiado. Cole onde quiser enviar.'));
  } catch { recado(tr('Não consegui copiar o link.'), { erro: true }); }
}

export function salvaCurva(c) {
  configura({ eq_salvos: [...atual().config.eq_salvos.filter(s => s.nome !== c.nome), c] });
}

export function recebeCurva(texto = '') {
  document.querySelector('dialog.receber')?.close();
  const d = document.createElement('dialog');
  d.className = 'receber';
  d.innerHTML = `<h1>${tr('Adicionar curva')}</h1><p class="nota"></p>
    <label class="colar">${tr('Cole o link da curva')}<input type="text" id="c-link" autocomplete="off" spellcheck="false"></label>
    <div class="achada" hidden><svg viewBox="0 0 200 60" aria-hidden="true"><path/></svg><label>${tr('Nome desta curva')}<input type="text" id="c-nome" maxlength="${NOME_MAXIMO}"></label></div>
    <div class="fim"><button type="button" class="elo no-app" hidden>${tr('Abrir no aplicativo')}</button><button type="button" class="botao" id="c-nao">${tr('Cancelar')}</button><button type="button" class="botao" id="c-salva" disabled>${tr('Salvar')}</button><button type="button" class="botao cheio" id="c-usa" disabled>${tr('Salvar e usar')}</button></div>`;
  document.body.append(d);
  const link = $('#c-link', d), nome = $('#c-nome', d), aviso = $('p', d);
  let bandas = null, ligado = false;
  const confere = () => {
    const pode = Boolean(bandas && nome.value.trim());
    $('#c-salva', d).disabled = !pode; $('#c-usa', d).disabled = !pode || !ligado;
    const repete = pode && atual().config.eq_salvos.some(s => s.nome === nome.value.trim());
    aviso.textContent = link.value && !bandas ? tr('Este link não traz uma curva do Meus Buds.') : repete ? tr('Já existe uma curva com esse nome. Ela será trocada.') : !bandas ? '' : ligado ? '' : tr('Conecte os fones para usar agora. Salvar já funciona.');
  };
  const le = t => {
    const c = leCurva(t);
    bandas = c?.bandas ?? null;
    $('.achada', d).hidden = !c;
    if (c) { nome.value = c.nome; $('path', d).setAttribute('d', traco(bandas, i => 3 + i * 24.25, v => 30 - v * 2.6)); }
    confere();
  };
  const guarda = usa => { const c = { nome: nome.value.trim(), bandas }; salvaCurva(c); if (usa) ajusta('eq_bandas', bandas); recado(tr('Curva “{0}” salva', c.nome)); d.close(); };
  link.oninput = () => le(link.value);
  nome.oninput = confere;
  $('#c-nao', d).onclick = () => d.close();
  $('#c-salva', d).onclick = () => guarda(false);
  $('#c-usa', d).onclick = () => guarda(true);
  $('.no-app', d).hidden = !WEB || !texto;
  $('.no-app', d).onclick = () => { location.href = linkDoApp({ nome: nome.value.trim(), bandas }); };
  $('.colar', d).hidden = Boolean(texto);
  const solta = ouve(v => { ligado = v.fone.sincronizado; confere(); });
  d.onclose = () => { solta(); d.remove(); };
  d.showModal();
  if (texto) { link.value = texto; le(texto); }
  return d;
}
