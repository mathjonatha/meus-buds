import { $ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age, chama, escuta } from '../nucleo/ponte.js';
import { abreFabrica } from './fabrica.js';
import { tr } from '../nucleo/idioma.js';

function ligaFerramentas(el) {
  const e = $('#encaixe', el), re = $('#r-encaixe', el), a = $('#autoteste', el), ra = $('#r-autoteste', el), pa = $('#parear', el);
  const R = [tr('precisa ajustar'), tr('bom encaixe'), tr('não foi possível medir')];
  const FAZENDO = [tr('Testando. Fique parado e em silêncio…'), tr('Conferindo…')];
  let te, ta;
  e.onclick = () => { age('encaixe'); e.disabled = true; re.textContent = FAZENDO[0]; te = setTimeout(() => { age('parar_encaixe'); re.textContent = tr('O fone não respondeu.'); e.disabled = false; }, 15_000); };
  a.onclick = () => { age('autoteste'); a.disabled = true; ra.textContent = FAZENDO[1]; ta = setTimeout(() => { ra.textContent = tr('O fone não respondeu.'); a.disabled = false; }, 8000); };
  pa.onclick = () => { if (pa.dataset.certeza) { age('pareamento'); delete pa.dataset.certeza; pa.textContent = tr('Iniciar'); } else { pa.dataset.certeza = 1; pa.textContent = tr('Confirmar'); setTimeout(() => { delete pa.dataset.certeza; pa.textContent = tr('Iniciar'); }, 4000); } };
  const f = [
    escuta('encaixe', d => { clearTimeout(te); re.textContent = tr('Esquerdo: {0}. Direito: {1}.', R[d.e] ?? '?', R[d.d] ?? '?'); e.disabled = false; }),
    escuta('autoteste', d => { clearTimeout(ta); ra.textContent = d.erros ? tr('Algum sensor não passou. Repita com os fones fora do estojo.') : tr('Tudo certo com os sensores.'); a.disabled = false; }),
  ];
  const solta = ouve(v => [e, a, pa].forEach(b => { if (!v.fone.sincronizado) b.disabled = true; else if (![re, ra].some(x => FAZENDO.includes(x.textContent))) b.disabled = false; }));
  return () => { clearTimeout(te); clearTimeout(ta); solta(); f.forEach(p => p.then(x => x())); };
}
function ligaRestaurar(el) {
  const d = $('#desfazer', el), f = $('#fabrica', el);
  d.onclick = () => chama('desfazer_tudo');
  f.onclick = abreFabrica;
  return ouve(v => { d.disabled = !v.fone.sincronizado || !v.tem_original; f.disabled = !v.fone.sincronizado; if (!v.tem_original) $('#r-original', el).textContent = tr('A configuração original será guardada na próxima conexão'); });
}

export const CUIDADOS = {
  titulo: tr('Testes e restauração'), resumo: () => tr('Encaixe, sensores, pareamento e fábrica'),
  html: `<section>
    <div class="linha"><span class="rotulo">${tr('Teste de encaixe')}<small id="r-encaixe">${tr('Coloque os dois fones e toque em testar. Um som será reproduzido')}</small></span><button class="botao" id="encaixe">${tr('Testar')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Autoteste')}<small id="r-autoteste">${tr('O fone confere os próprios sensores')}</small></span><button class="botao" id="autoteste">${tr('Conferir')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Modo de pareamento')}<small>${tr('Para conectar a um aparelho novo. O fone sai deste computador')}</small></span><button class="botao" id="parear">${tr('Iniciar')}</button></div></section>
  <section><h2 class="parte">${tr('Restaurar')}</h2>
    <div class="linha"><span class="rotulo">${tr('Voltar o fone ao que era')}<small id="r-original">${tr('Devolve todos os ajustes guardados na primeira conexão com este app')}</small></span><button class="botao" id="desfazer">${tr('Desfazer tudo')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Restauração de fábrica')}<small>${tr('Ajustes, nome e aparelhos pareados. Será preciso parear de novo em cada aparelho')}</small></span><button class="botao perigo" id="fabrica">${tr('Restaurar')}</button></div></section>`,
  liga(el) {
    const soltas = [ligaFerramentas(el), ligaRestaurar(el)];
    return () => soltas.forEach(f => f());
  },
};
