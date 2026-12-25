import { $, seguro } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age, chama } from '../nucleo/ponte.js';
import { recado } from '../sistema/componentes/recado/recado.js';
import { tr } from '../nucleo/idioma.js';

const copia = async (texto, pronto) => { try { await navigator.clipboard.writeText(texto); recado(pronto); } catch { recado(tr('Não foi possível copiar.'), { erro: true }); } };
const nota = p => p.conta === false ? tr('Encontrado, mas sem conta. Abra e entre primeiro') : p.ligado ? tr('Conectado: já pode ler e mudar o fone') : tr('Encontrado neste computador');

export const ACESSO = {
  titulo: tr('Acesso por IA'), resumo: v => v.config.ia_ativa ? tr('Ligado') : tr('Controle o app pela IA que você já usa'),
  html: `<section><b4-chave config="ia_ativa" titulo="${tr('Permitir que a IA leia e mude o fone')}" descricao="${tr('Pelo MCP, com a sua conta. Ela não abre programas nem o microfone. Ao desligar, tudo o que ela mudou volta a ser como era')}"></b4-chave>
    <p class="nota" id="devolvendo" hidden>${tr('Falta devolver alguns ajustes. Isso termina quando o fone estiver conectado e no ouvido.')}</p></section>
  <section data-ligado><h2 class="parte">${tr('Suas IAs neste computador')}</h2><div id="programas"><p class="nota">${tr('Procurando…')}</p></div></section>
  <section data-ligado><h2 class="parte">${tr('Apresentar o app para a IA')}</h2>
    <div class="linha"><span class="rotulo">${tr('Prompt pronto')}<small>${tr('Cole na sua IA: ela se conecta ao app, lê o fone e sugere melhorias')}</small></span><button type="button" class="botao" id="copiar">${tr('Copiar')}</button></div>
    <div class="linha" id="no-claude" hidden><span class="rotulo">${tr('Abrir no Claude Code')}<small>${tr('Abre com o prompt escrito. Você confere e envia')}</small></span><button type="button" class="botao" id="abrir-claude">${tr('Abrir')}</button></div></section>
  <section data-ligado><div class="linha"><span class="rotulo">${tr('Desfazer o que a IA mudou')}<small>${tr('Sem desligar o acesso')}</small></span><button type="button" class="botao" id="desfazer">${tr('Desfazer')}</button></div></section>`,
  liga(el) {
    const lista = $('#programas', el);
    let programas = null, pediu = false;
    const pinta = () => {
      const destaque = programas.some(p => p.ligado) ? null : programas.find(p => p.conta !== false);
      lista.innerHTML = programas.length ? programas.map(p => `<div class="linha"><span class="rotulo">${seguro(p.nome)}<small>${nota(p)}</small></span><button type="button" class="botao${p === destaque ? ' cheio' : ''}" data-id="${p.id}">${p.ligado ? tr('Desconectar') : tr('Conectar')}</button></div>`).join('')
        : `<p class="nota">${tr('Não encontrei nenhuma IA compatível. Instale uma e volte aqui.')}</p>`;
      $('#no-claude', el).hidden = !programas.some(p => p.id === 'claude_code');
    };
    const procura = async () => { programas = await chama('ia_programas'); if (el.isConnected) pinta(); };
    lista.onclick = async e => {
      const p = programas?.find(x => x.id === e.target.dataset.id);
      if (!p) return;
      e.target.disabled = true; e.target.textContent = p.ligado ? tr('Desconectando…') : tr('Conectando…');
      const ok = await chama('ia_ligar', { id: p.id, sim: !p.ligado });
      recado(!ok ? tr('Não deu para mudar a configuração desse programa. Use o prompt pronto.') : p.ligado ? tr('Desconectado') : tr('Conectado. Reinicie o {0} para ele ver o fone.', p.nome), { erro: !ok });
      procura();
    };
    $('#copiar', el).onclick = async () => copia(await chama('ia_prompt'), tr('Prompt copiado'));
    $('#abrir-claude', el).onclick = async () => age('abrir:claude-cli://open?q=' + encodeURIComponent(await chama('ia_prompt')));
    $('#desfazer', el).onclick = () => age('desfazer_ia');
    return ouve(v => {
      const sim = v.config.ia_ativa;
      el.querySelectorAll('[data-ligado]').forEach(s => { s.hidden = !sim; });
      $('#devolvendo', el).hidden = !v.ia.devolvendo;
      $('#desfazer', el).disabled = !v.ia.mudou;
      if (sim && !pediu) { pediu = true; procura(); }
    });
  },
};
