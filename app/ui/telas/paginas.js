import { $, $$ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { tr } from '../nucleo/idioma.js';

export const junta = (...partes) => partes.filter(Boolean).join(' · ');

export function abaDePaginas(titulo, grupos, paginas, fim) {
  const entrada = k => `<button type="button" data-secao="${k}"><span>${paginas[k].titulo}<small></small></span></button>`;
  const html = `<aside><h1 class="pagina">${titulo}</h1>${grupos.map(([nome, lista]) => `<section><h2>${nome}</h2>${lista.map(entrada).join('')}</section>`).join('')}${fim?.html ?? ''}</aside><div class="conteudo"></div>`;
  return {
    classe: 'paginas', html,
    liga(el, pedida) {
      const area = $('.conteudo', el), botoes = $$('[data-secao]', el);
      let atual = null, solta = null, calma;
      const poe = k => {
        if (k === atual) return;
        solta?.();
        atual = k;
        el.classList.remove('assentada');
        clearTimeout(calma);
        calma = setTimeout(() => el.classList.add('assentada'), 500);
        area.replaceChildren();
        area.innerHTML = `<header><button type="button" class="icone volta" aria-label="${tr('Voltar')}"><svg viewBox="0 0 24 24"><path d="m14.500 6-6 6 6 6"/></svg></button><h1 class="pagina">${paginas[k].titulo}</h1></header><div class="miolo">${paginas[k].html}</div>`;
        area.scrollTop = 0;
        solta = paginas[k].liga?.(area) ?? null;
        $('.volta', area).onclick = fecha;
        botoes.forEach(b => b.dataset.secao === k ? b.setAttribute('aria-current', 'true') : b.removeAttribute('aria-current'));
      };
      const abre = k => { if (paginas[k]) { poe(k); el.classList.add('aberta'); } };
      const fecha = () => { if (el.classList.contains('aberta')) { el.classList.remove('aberta'); $(`[data-secao=${atual}]`, el).focus({ focusVisible: false }); } };
      botoes.forEach(b => { b.onclick = () => abre(b.dataset.secao); });
      fim?.liga(el);
      if (paginas[pedida]) abre(pedida); else poe(botoes[0].dataset.secao);
      const resume = ouve(v => botoes.forEach(b => { $('small', b).textContent = paginas[b.dataset.secao].resumo(v); }));
      return { abre, fecha, solta() { clearTimeout(calma); resume(); solta?.(); } };
    },
  };
}
