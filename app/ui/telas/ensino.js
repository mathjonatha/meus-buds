import { $ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age, escuta } from '../nucleo/ponte.js';
import { tr } from '../nucleo/idioma.js';

export function ligaEnsino(el) {
  const texto = $('#ensino-texto', el), botao = $('#ensinar', el), esquece = $('#esquecer', el);
  let fazendo = false, aprendeu = false, tempo;
  const mostra = t => { texto.textContent = t; };
  const normal = () => { fazendo = false; botao.disabled = false; mostra(aprendeu ? tr('Usando os seus movimentos') : tr('Use se o app não reconhecer ou trocar os gestos')); };
  const pede = sim => {
    age('ensinar:' + (sim ? 'sim' : 'nao'));
    mostra(sim ? tr('Faça “sim” sem parar, por 6 segundos…') : tr('Agora faça “não” sem parar, por 6 segundos…'));
    clearTimeout(tempo);
    tempo = setTimeout(() => { normal(); mostra(tr('Não recebi o movimento. Os fones estão no ouvido?')); }, 15_000);
  };
  botao.onclick = () => { fazendo = true; botao.disabled = true; pede(true); };
  esquece.onclick = () => age('esquecer_movimentos');
  const ouviu = escuta('ensinou', d => {
    if (!fazendo) return;
    clearTimeout(tempo);
    if (!d.ok) { normal(); mostra(tr('O movimento ficou misturado ou pequeno. Tente de novo, mais firme.')); return; }
    if (d.sim) { mostra(tr('Aprendi o “sim”.')); tempo = setTimeout(() => pede(false), 1200); return; }
    aprendeu = true; normal(); mostra(tr('Pronto. Aprendi os seus movimentos.'));
  });
  const solta = ouve(v => {
    aprendeu = Boolean(v.config.eixo_sim && v.config.eixo_nao);
    esquece.hidden = !aprendeu || fazendo;
    if (!fazendo && texto.textContent !== tr('Pronto. Aprendi os seus movimentos.')) normal();
    if (!v.fone.sincronizado) botao.disabled = true;
  });
  return () => { clearTimeout(tempo); solta(); ouviu.then(f => f()); };
}
