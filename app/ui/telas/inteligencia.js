import { $, seguro } from '../nucleo/dom.js';
import { atual, configura, ouve } from '../nucleo/loja.js';
import { age, chama, escuta } from '../nucleo/ponte.js';
import { opcoesHtml } from '../sistema/componentes/menu/menu.js';
import { recado } from '../sistema/componentes/recado/recado.js';
import { REGIAO, tr } from '../nucleo/idioma.js';
import { abaDePaginas } from './paginas.js';

const FASES = { chamando: tr('Chamando…'), ouvindo: tr('Ouvindo você…'), pensando: tr('Pensando…'), falando: tr('Falando…') };
const copia = async (texto, pronto) => { try { await navigator.clipboard.writeText(texto); recado(pronto); } catch { recado(tr('Não foi possível copiar.'), { erro: true }); } };

const conexao = {
  titulo: tr('Conexão'), resumo: () => tr('Suas IAs, prompt pronto e sugestões'),
  html: `<section><b4-chave config="ia_ativa" titulo="${tr('Modo com IA')}" descricao="${tr('Ao desligar, tudo o que a IA mudou volta a ser como era antes. O que você mudou fica')}"></b4-chave>
    <b4-chave config="ia_mcp" titulo="${tr('Permitir que a IA leia e mude o fone')}" descricao="${tr('Acesso pelo MCP, para as IAs conectadas abaixo e para a conversa por voz')}"></b4-chave>
    <p class="nota" id="devolvendo" hidden>${tr('Falta devolver alguns ajustes. Isso termina quando o fone estiver conectado e no ouvido.')}</p></section>
  <section><h2 class="parte">${tr('Suas IAs neste computador')}</h2><div id="programas"><p class="nota">${tr('Procurando…')}</p></div></section>
  <section><h2 class="parte">${tr('Apresentar o app para a IA')}</h2>
    <div class="linha"><span class="rotulo">${tr('Prompt pronto')}<small>${tr('Cole na sua IA: ela se conecta ao app, lê o fone e sugere melhorias')}</small></span><button type="button" class="botao" id="copiar">${tr('Copiar')}</button></div>
    <div class="linha" id="no-claude" hidden><span class="rotulo">${tr('Abrir no Claude Code')}<small>${tr('Abre com o prompt escrito. Você confere e envia')}</small></span><button type="button" class="botao" id="abrir-claude">${tr('Abrir')}</button></div></section>
  <section><h2 class="parte">${tr('Quem responde ao app')}</h2>
    <div class="linha"><span class="rotulo">${tr('IA escolhida')}<small>${tr('Usada na conversa por voz, nas sugestões e para reconhecer o que toca. Usa a sua conta, dentro do limite do seu plano')}</small></span><select id="cerebro" aria-label="${tr('IA escolhida')}"></select></div></section>
  <section><h2 class="parte">${tr('Sugestões')}</h2><div id="sugestoes"></div>
    <div class="linha"><span class="rotulo">${tr('Pedir sugestões')}<small>${tr('Envia à IA escolhida seus ajustes e o resumo de uso do fone')}</small></span><button type="button" class="botao" id="sugerir">${tr('Pedir')}</button></div></section>
  <section><div class="linha"><span class="rotulo">${tr('Desfazer o que a IA mudou')}<small>${tr('Sem desligar a IA')}</small></span><button type="button" class="botao" id="desfazer">${tr('Desfazer')}</button></div></section>`,
  liga(el) {
    const lista = $('#programas', el), cerebro = $('#cerebro', el), sugestoes = $('#sugestoes', el);
    let programas = null, vistas = '';
    const nota = p => p.conta === false ? tr('Encontrado, mas sem conta. Abra e entre primeiro') : p.ligado ? tr('Conectado: já pode ler e mudar o fone') : p.id === 'ollama' ? tr('Só para responder ao app, sem internet') : tr('Encontrado neste computador');
    const pinta = () => {
      const destaque = programas.some(p => p.ligado) ? null : programas.find(p => p.id !== 'ollama' && p.conta !== false);
      lista.innerHTML = programas.length ? programas.map(p => `<div class="linha"><span class="rotulo">${seguro(p.nome)}<small>${nota(p)}</small></span>${p.id === 'ollama' ? '' : `<button type="button" class="botao${p === destaque ? ' cheio' : ''}" data-id="${p.id}">${p.ligado ? tr('Desconectar') : tr('Conectar')}</button>`}</div>`).join('')
        : `<p class="nota">${tr('Não encontrei nenhuma IA compatível. Instale uma e volte aqui.')}</p>`;
      const claude = programas.find(p => p.id === 'claude_code');
      $('#no-claude', el).hidden = !claude;
      const pode = programas.filter(p => p.responde);
      cerebro.innerHTML = opcoesHtml([['', pode.length ? tr('Nenhuma') : tr('Nenhuma encontrada')], ...pode.map(p => [p.id, p.nome])]);
      cerebro.value = atual().config.ia_cerebro;
      if (cerebro.selectedIndex < 0) cerebro.selectedIndex = 0;
    };
    const procura = async () => { programas = await chama('ia_programas'); if (el.isConnected) pinta(); return programas; };
    const prefere = () => {
      if (atual().config.ia_cerebro) return;
      const p = ['claude_code', 'codex'].map(id => programas.find(x => x.id === id && x.conta !== false)).find(Boolean);
      if (p) configura({ ia_cerebro: p.id });
    };
    lista.onclick = async e => {
      const id = e.target.dataset.id, p = programas?.find(x => x.id === id);
      if (!p) return;
      e.target.disabled = true; e.target.textContent = p.ligado ? tr('Desconectando…') : tr('Conectando…');
      const ok = await chama('ia_ligar', { id, sim: !p.ligado });
      recado(!ok ? tr('Não deu para mudar a configuração desse programa. Use o prompt pronto.') : p.ligado ? tr('Desconectado') : tr('Conectado. Reinicie o {0} para ele ver o fone.', p.nome), { erro: !ok });
      procura();
    };
    cerebro.onchange = () => configura({ ia_cerebro: cerebro.value });
    $('#copiar', el).onclick = async () => copia(await chama('ia_prompt'), tr('Prompt copiado'));
    $('#abrir-claude', el).onclick = async () => age('abrir:claude-cli://open?q=' + encodeURIComponent(await chama('ia_prompt')));
    $('#sugerir', el).onclick = () => age('sugerir');
    $('#desfazer', el).onclick = () => age('desfazer_ia');
    sugestoes.onclick = e => { const d = e.target.dataset; if (d.n) age(`sugestao:${d.n}:${d.r}`); };
    procura().then(prefere);
    return ouve(v => {
      const s = v.ia;
      $('#devolvendo', el).hidden = !s.devolvendo;
      $('#desfazer', el).disabled = !s.mudou;
      const b = $('#sugerir', el);
      b.disabled = s.pensando || !v.config.ia_cerebro; b.textContent = s.pensando ? tr('Pensando…') : tr('Pedir');
      const novas = JSON.stringify(s.sugestoes);
      if (novas !== vistas) {
        vistas = novas;
        sugestoes.innerHTML = s.sugestoes.map((x, i) => `<div class="linha"><span class="rotulo">${seguro(x.texto)}</span><button type="button" class="elo" data-n="${i}" data-r="nao">${tr('Dispensar')}</button><button type="button" class="botao cheio" data-n="${i}" data-r="sim">${tr('Aplicar')}</button></div>`).join('');
      }
      if (programas && !cerebro.matches(':open')) cerebro.value = v.config.ia_cerebro;
    });
  },
};

const som = {
  titulo: tr('Som com IA'), resumo: v => v.ia.foco ? tr('Modo foco') : tr('Reconhecer mais, foco e imitar outro fone'),
  html: `<section>
    <b4-chave config="ia_perguntar" titulo="${tr('Perguntar à IA quando o catálogo não souber')}" descricao="${tr('Envia só título, artista, álbum, programa e site')}"></b4-chave>
    <div class="linha"><span class="rotulo">${tr('Som inteligente')}<small id="r-auto"></small></span><button type="button" class="botao" data-ir="som/automatico">${tr('Abrir')}</button></div></section>
  <section><h2 class="parte">${tr('Modo foco')}</h2>
    <div class="linha"><span class="rotulo">${tr('ANC e som calmo por um tempo')}<small id="r-foco"></small></span><button type="button" class="botao" id="foco"></button></div>
    <b4-nivel config="ia_foco_minutos" min="5" max="180" passo="5" formato=" min" titulo="${tr('Duração')}"></b4-nivel>
    <b4-chave config="ia_foco_som" titulo="${tr('Tocar o som de ambiente junto')}" descricao="${tr('O que estiver escolhido no Início')}"></b4-chave>
    <b4-chave config="ia_foco_pausa" titulo="${tr('Pausar a música no fim')}"></b4-chave></section>
  <section><h2 class="parte">${tr('Imitar outro fone')}</h2>
    <div class="linha"><span class="rotulo">${tr('Soar parecido com')}<small>${tr('Aproximação feita com medições públicas de DHRME, no mesmo aparelho em que o Buds4 Pro foi medido')}</small></span><select id="estilo" aria-label="${tr('Soar parecido com')}"></select></div></section>`,
  liga(el) {
    const estilo = $('#estilo', el);
    let estilos = null, solta = () => {};
    const mostra = v => {
      const f = v.ia.foco;
      $('#r-auto', el).textContent = v.config.auto_conteudo ? tr('Ligado. A IA ajuda no que o catálogo não conhece') : tr('Desligado. Ligue na aba Som para a curva mudar com a música');
      $('#foco', el).textContent = f ? tr('Encerrar') : tr('Começar');
      $('#r-foco', el).textContent = f ? tr('Até {0}', new Date(f.fim * 1000).toLocaleTimeString(REGIAO, { hour: '2-digit', minute: '2-digit' })) : '';
      const curva = JSON.stringify(v.fone.ajustes.eq === 7 ? v.fone.ajustes.eq_bandas : null);
      if (!estilo.matches(':open')) estilo.value = estilos.find(e => JSON.stringify(e.curva) === curva)?.id ?? '';
      estilo.disabled = !v.fone.sincronizado;
    };
    chama('ia_catalogo').then(c => {
      if (!el.isConnected) return;
      estilos = c.estilos;
      estilo.innerHTML = opcoesHtml([['', tr('Meu fone, sem imitar')], ...estilos.map(x => [x.id, x.nome])]);
      solta = ouve(mostra);
    });
    estilo.onchange = () => age('estilo:' + estilo.value);
    $('#foco', el).onclick = () => { const v = atual(); age('foco:' + (v.ia.foco ? 0 : v.config.ia_foco_minutos)); };
    return () => solta();
  },
};

const voz = {
  titulo: tr('Conversa e avisos'), resumo: () => tr('Falar com a IA, tradutor e tarefas'),
  html: `<section><h2 class="parte">${tr('Conversar por voz')}</h2>
    <p class="nota">${tr('Funciona como uma ligação: segure a haste, espere o toque e fale. A resposta vem no fone. Diga “tchau” ou segure de novo para encerrar.')}</p>
    <b4-menu config="ia_haste" opcoes="ia_haste" titulo="${tr('Segurar a haste para conversar')}"></b4-menu>
    <div class="linha"><span class="rotulo">${tr('Conversar agora')}<small id="r-conversa"></small></span><button type="button" class="botao" id="conversar"></button></div>
    <div class="linha" id="consentir" hidden><span class="rotulo">${tr('Ligue o reconhecimento de fala online')}<small>${tr('É do Windows: sua voz vai para a Microsoft virar texto. Sem isso, a conversa não funciona')}</small></span><button type="button" class="botao" id="abrir-fala">${tr('Abrir configurações')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Microfone')}<small>${tr('Usa o padrão do Windows. Com o do computador, o som do fone continua com qualidade total')}</small></span><button type="button" class="botao" id="abrir-som">${tr('Escolher')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Voz')}</span><select id="voz" aria-label="${tr('Voz')}"></select></div></section>
  <section><h2 class="parte">${tr('Tradutor')}</h2>
    <b4-menu config="ia_traduz_de" opcoes="ia_traduz" titulo="${tr('Quem fala perto de você usa')}"></b4-menu>
    <div class="linha"><span class="rotulo">${tr('Ouvir a tradução no fone')}<small id="r-traduz">${tr('Traduz uma frase por vez, com alguns segundos de atraso')}</small></span><button type="button" class="botao" id="traduzir"></button></div></section>
  <section><h2 class="parte">${tr('Avisos do Claude Code')}</h2>
    <b4-chave config="ia_avisos" titulo="${tr('Avisar no fone quando ele terminar')}" descricao="${tr('E quando precisar de você. Acrescenta um aviso à configuração do Claude Code, que sai ao desligar')}"></b4-chave>
    <b4-menu config="ia_avisos_minimo" quando="config.ia_avisos" opcoes="ia_minimo" titulo="${tr('Só tarefas com mais de')}"></b4-menu>
    <b4-chave config="ia_avisos_falados" quando="config.ia_avisos" titulo="${tr('Falar o aviso')}" descricao="${tr('Desligado, só dá um toque')}"></b4-chave></section>`,
  liga(el) {
    const vozes = $('#voz', el);
    const confere = () => chama('ia_voz').then(x => {
      if (!el.isConnected) return;
      $('#consentir', el).hidden = x.consentiu;
      if (!vozes.matches(':open')) vozes.innerHTML = opcoesHtml([['', tr('Padrão do Windows')], ...x.vozes.map(v => [v.id, v.nome.replace(/^Microsoft /, '')])]);
      vozes.value = atual().config.ia_voz;
      if (vozes.selectedIndex < 0) vozes.selectedIndex = 0;
    });
    vozes.onchange = () => configura({ ia_voz: vozes.value });
    $('#abrir-fala', el).onclick = () => age('abrir:ms-settings:privacy-speech');
    $('#abrir-som', el).onclick = () => age('abrir:ms-settings:sound');
    $('#conversar', el).onclick = () => age('conversar');
    $('#traduzir', el).onclick = () => age('traduzir');
    window.addEventListener('focus', confere);
    confere();
    const solta = ouve(v => {
      const c = v.ia.conversa, minha = c && !c.traduz, dela = c?.traduz;
      const andamento = x => [FASES[x.fase], x.fase === 'falando' ? x.ia : x.eu].filter(Boolean).join(' ');
      $('#conversar', el).textContent = minha ? tr('Encerrar') : tr('Conversar');
      $('#traduzir', el).textContent = dela ? tr('Encerrar') : tr('Traduzir');
      $('#conversar', el).disabled = Boolean(dela) || !v.config.ia_cerebro;
      $('#traduzir', el).disabled = Boolean(minha) || !v.config.ia_cerebro;
      $('#r-conversa', el).textContent = minha ? andamento(c) : v.config.ia_cerebro ? '' : tr('Escolha quem responde na aba Inteligência, em Conexão.');
      $('#r-traduz', el).textContent = dela ? andamento(c) : tr('Traduz uma frase por vez, com alguns segundos de atraso');
    });
    return () => { solta(); window.removeEventListener('focus', confere); };
  },
};

const relogio = s => [s / 3600, s / 60 % 60, s % 60].map(Math.floor).filter((n, i) => i || n).map((n, i) => i ? String(n).padStart(2, '0') : n).join(':');
const quando = g => new Date(g.quando * 1000).toLocaleString(REGIAO, { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' });

const gravador = {
  titulo: tr('Gravador'), resumo: v => v.ia.gravador.gravando ? tr('Gravando…') : tr('Gravar, transcrever e perguntar'),
  html: `<section>
    <div class="linha gravando"><span class="rotulo"><b id="g-estado"></b><small id="g-nota"></small></span><progress id="g-nivel" max="100" value="0" aria-label="${tr('Volume da gravação')}" hidden></progress><button type="button" class="botao cheio" id="gravar"></button></div>
    <div class="linha"><span class="rotulo">${tr('Microfone')}<small id="g-aviso"></small></span><select id="g-mic" aria-label="${tr('Microfone')}"></select></div>
    <b4-chave config="ia_gravar_computador" titulo="${tr('Gravar também o som do computador')}" descricao="${tr('Para aulas e reuniões que você ouve pelo fone')}"></b4-chave>
    <b4-menu config="ia_gravar_lingua" opcoes="ia_gravar_lingua" titulo="${tr('Idioma falado')}"></b4-menu>
    <b4-chave config="ia_gravar_resumo" titulo="${tr('Ouvir um resumo no fim')}" descricao="${tr('A IA escolhida recebe o texto da gravação, e o resumo é falado no fone')}"></b4-chave>
    <b4-chave config="ia_ler_gravacoes" titulo="${tr('Deixar as IAs conectadas lerem as gravações')}" descricao="${tr('Desligado, só as perguntas feitas aqui usam o texto')}"></b4-chave></section>
  <section><h2 class="parte">${tr('Transcrição')}</h2>
    <div class="linha"><span class="rotulo" id="t-rotulo"></span><button type="button" class="botao" id="t-botao"></button></div></section>
  <section><h2 class="parte">${tr('Gravações')}</h2><div id="gravacoes"></div></section>`,
  liga(el) {
    const mic = $('#g-mic', el), lista = $('#gravacoes', el);
    let gravacoes = [], entradas = [], aberta = null, desenho = '';
    const pinta = () => {
      const v = atual(), e = v.ia.gravador, nova = JSON.stringify([gravacoes, aberta, e.gravando, e.transcrevendo, e.pensando, e.pronta]);
      if (nova === desenho) return;
      desenho = nova;
      const foco = document.activeElement, escrito = $('.pergunta input', lista)?.value ?? '', tinha = lista.contains(foco) && foco.matches('input');
      lista.innerHTML = gravacoes.length ? gravacoes.map(g => {
        const viva = e.gravando === g.id, lendo = e.transcrevendo === g.id, pensa = e.pensando === g.id, tem = g.falas.length > 0;
        const estado = viva ? tr('Gravando…') : lendo ? tr('Transcrevendo…') : pensa ? tr('Pensando…') : g.transcrita ? tr('Transcrita') : tr('Só áudio');
        const corpo = aberta !== g.id ? '' : `<div class="gravacao">
          ${g.resumo ? `<p>${seguro(g.resumo)}</p>` : ''}
          <div class="acoes"><button type="button" class="botao" data-faz="abrir">${tr('Ouvir gravação')}</button>
            ${tem ? `<button type="button" class="botao" data-faz="${g.resumo ? 'ouvir_resumo' : 'resumir'}" ${e.pensando ? 'disabled' : ''}>${g.resumo ? tr('Ouvir resumo') : tr('Resumir')}</button><button type="button" class="botao" data-faz="copiar">${tr('Copiar texto')}</button>` : ''}
            ${!g.transcrita && !viva && !lendo && e.pronta ? `<button type="button" class="botao" data-faz="transcrever">${tr('Transcrever')}</button>` : ''}
            ${viva ? '' : `<button type="button" class="botao" data-faz="apagar">${tr('Apagar')}</button>`}</div>
          ${tem ? `<form class="pergunta"><input type="text" maxlength="600" aria-label="${tr('Perguntar sobre a gravação')}" placeholder="${tr('Perguntar sobre a gravação')}"><button class="botao cheio" ${e.pensando ? 'disabled' : ''}>${tr('Perguntar')}</button></form>
          ${g.trocas.toReversed().map(t => `<div class="troca"><b>${seguro(t.pergunta)}</b><p>${seguro(t.resposta)}</p></div>`).join('')}
          <details><summary class="elo">${tr('Ver o texto')}</summary>${g.falas.map(f => `<p><span class="nota">${relogio(f.ms / 1000)}</span> ${seguro(f.texto)}</p>`).join('')}</details>` : ''}</div>`;
        return `<div data-g="${g.id}"><button type="button" class="linha entrada" aria-expanded="${aberta === g.id}"><span class="rotulo">${seguro(g.nome || quando(g))}<small>${[g.nome && quando(g), relogio(g.segundos), estado].filter(Boolean).join(' · ')}</small></span></button>${corpo}</div>`;
      }).join('') : `<p class="nota">${tr('Nenhuma gravação ainda.')}</p>`;
      const campo = $('.pergunta input', lista);
      if (campo) { campo.value = escrito; if (tinha) campo.focus(); }
    };
    const recarrega = () => chama('ia_gravacoes').then(l => { if (el.isConnected) { gravacoes = l; pinta(); } });
    lista.onclick = async e => {
      const id = e.target.closest('[data-g]')?.dataset.g, faz = e.target.dataset.faz, g = gravacoes.find(x => x.id === id);
      if (e.target.closest('.entrada')) { aberta = aberta === id ? null : id; return pinta(); }
      if (!g || !faz) return;
      if (faz === 'abrir') return chama('ia_abrir_gravacao', { id });
      if (faz === 'copiar') return copia(g.falas.map(f => f.texto).join('\n'), tr('Texto copiado'));
      if (faz === 'apagar') return confirma(tr('Apagar esta gravação?'), tr('O áudio, o texto e as respostas são apagados de vez.'), tr('Apagar'), () => age('apagar_gravacao:' + id));
      age(`${faz}:${id}`);
    };
    lista.onsubmit = e => {
      e.preventDefault();
      const campo = $('input', e.target), id = e.target.closest('[data-g]').dataset.g;
      if (campo.value.trim()) { age(`perguntar:${id}:${campo.value.trim()}`); campo.value = ''; }
    };
    $('#gravar', el).onclick = () => age('gravar');
    $('#t-botao', el).onclick = () => {
      if (atual().ia.gravador.pronta) return confirma(tr('Remover a transcrição?'), tr('Libera cerca de 220 MB. As gravações ficam.'), tr('Remover'), () => age('tirar_transcricao'));
      confirma(tr('Instalar a transcrição?'), tr('Baixa cerca de 200 MB: o programa whisper.cpp, do GitHub, e o modelo de voz, do Hugging Face. O áudio vira texto neste computador e não é enviado.'), tr('Baixar'), () => age('baixar_transcricao'));
    };
    mic.onchange = () => configura({ ia_gravar_mic: mic.value });
    chama('ia_entradas').then(l => {
      if (!el.isConnected) return;
      entradas = l;
      mic.innerHTML = opcoesHtml([['', tr('Padrão do Windows')], ...l.map(x => [x.id, x.do_fone ? tr('{0} (fone)', x.nome) : x.nome])]);
      mostra(atual());
    });
    const mostra = v => {
      const e = v.ia.gravador, b = $('#gravar', el), t = $('#t-botao', el);
      $('#g-estado', el).textContent = e.gravando ? tr('Gravando há {0}', relogio(Math.max(0, Date.now() / 1000 - e.desde))) : tr('Pronto para gravar');
      $('#g-nota', el).textContent = e.gravando ? '' : tr('Avise as pessoas antes de gravar uma conversa');
      const nivel = $('#g-nivel', el); nivel.hidden = !e.gravando; nivel.value = e.nivel;
      b.textContent = e.gravando ? tr('Parar') : tr('Gravar');
      mic.disabled = Boolean(e.gravando);
      if (!mic.matches(':open')) { mic.value = v.config.ia_gravar_mic; if (mic.selectedIndex < 0) mic.selectedIndex = 0; }
      $('#g-aviso', el).textContent = entradas.find(x => x.id === mic.value)?.do_fone ? tr('Enquanto o microfone do fone grava, a música fica com qualidade de chamada') : '';
      $('#t-rotulo', el).innerHTML = e.pronta ? `${tr('Instalada neste computador')}<small>${tr('O áudio não é enviado. Só o texto vai para a IA que você escolheu')}</small>` : `${tr('Transformar a gravação em texto')}<small>${tr('Necessário para o resumo e as perguntas. Baixa cerca de 200 MB, uma vez')}</small>`;
      t.disabled = e.baixando != null; t.textContent = e.baixando != null ? tr('Baixando {0}%', e.baixando) : e.pronta ? tr('Remover') : tr('Instalar');
      pinta();
    };
    const chegou = escuta('gravacoes', recarrega), solta = ouve(mostra);
    recarrega();
    return () => { solta(); chegou.then(f => f()); };
  },
};

function confirma(titulo, texto, botao, faz) {
  const d = document.createElement('dialog');
  d.innerHTML = `<h1>${titulo}</h1><p>${texto}</p><div class="fim"><button type="button" class="botao" value="nao">${tr('Cancelar')}</button><button type="button" class="botao cheio" value="sim">${botao}</button></div>`;
  document.body.append(d);
  d.onclick = e => { if (e.target.value === 'sim') faz(); if (e.target.value) d.close(); };
  d.onclose = () => d.remove();
  d.showModal();
}

const PERMISSOES = [
  ['ia_mcp', tr('Ler e mudar o fone e o app'), tr('Para as IAs que você conectar, pelo MCP. Elas não abrem programas nem o microfone')],
  ['ia_perguntar', tr('Reconhecer o que o catálogo não souber'), tr('A IA escolhida recebe título, artista, álbum, programa e site. Só com o Som inteligente ligado')],
];
function pedePermissao() {
  const d = document.createElement('dialog'), c = atual().config;
  d.innerHTML = `<h1>${tr('Ativar o modo com IA?')}</h1><p>${tr('Escolha o que permitir. Dá para mudar depois.')}</p>
    ${PERMISSOES.map(([k, t, n]) => `<label class="linha"><span class="rotulo">${t}<small>${n}</small></span><input type="checkbox" role="switch" class="chave" name="${k}" ${c[k] ? 'checked' : ''}></label>`).join('')}
    <p class="nota">${tr('Ao desativar, tudo o que a IA mudou volta a ser como era antes.')}</p>
    <div class="fim"><button type="button" class="botao" value="nao">${tr('Cancelar')}</button><button type="button" class="botao cheio" value="sim">${tr('Ativar')}</button></div>`;
  document.body.append(d);
  d.onclick = e => {
    if (e.target.value === 'sim') configura({ ...Object.fromEntries(PERMISSOES.map(([k]) => [k, $(`[name=${k}]`, d).checked])), ia_ativa: true });
    if (e.target.matches('button')) d.close();
  };
  d.onclose = () => d.remove();
  d.showModal();
}

const APRESENTA = `<div class="convite"><h1 class="pagina">${tr('Inteligência no seu fone')}</h1>
  <p>${tr('Use a IA que você já tem no computador, com a sua conta.')}</p>
  <ul>${[tr('Peça em voz alta e ouça a resposta, como em uma ligação'), tr('Reconheça até o que o catálogo de músicas não conhece'), tr('Grave uma conversa, ouça o resumo e faça perguntas'), tr('Saiba no ouvido quando uma tarefa terminar')].map(t => `<li>${t}</li>`).join('')}</ul>
  <button type="button" class="botao cheio" id="ativar">${tr('Ativar o modo com IA')}</button>
  <p class="nota" id="devolvendo-fora" hidden>${tr('Falta devolver alguns ajustes. Isso termina quando o fone estiver conectado e no ouvido.')}</p></div>`;
const paginas = abaDePaginas(tr('Inteligência'), [
  [tr('IA'), ['conexao', 'conversa']],
  [tr('Recursos'), ['gravador', 'som_com_ia']],
], { conexao, conversa: voz, gravador, som_com_ia: som });

const ligada = () => atual()?.config.ia_ativa;
export const tela = {
  get classe() { return ligada() ? paginas.classe : undefined; },
  get html() { return ligada() ? paginas.html : APRESENTA; },
  liga(el, pagina) {
    const era = ligada(), dela = era ? paginas.liga(el, pagina) : null;
    if (!era) $('#ativar', el).onclick = pedePermissao;
    const solta = ouve(v => {
      if (v.config.ia_ativa !== era) return queueMicrotask(() => dispatchEvent(new Event('refaz')));
      if (!era) $('#devolvendo-fora', el).hidden = !v.ia.devolvendo;
    });
    return { ...dela, solta: () => { solta(); dela?.solta(); } };
  },
};
