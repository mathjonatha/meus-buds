import { $, $$, seguro } from '../nucleo/dom.js';
import { atual, configura, ouve } from '../nucleo/loja.js';
import { age } from '../nucleo/ponte.js';
import { JUNTOS, NOME_DO_SOM, nomeDaMistura, TEMAS_DE_SOM, TEMPOS_DO_SOM } from '../nucleo/sons.js';
import { opcoesHtml } from '../sistema/componentes/menu/menu.js';
import { recado } from '../sistema/componentes/recado/recado.js';
import { REGIAO, tr } from '../nucleo/idioma.js';

const MINHA = '*', PERFIS = 'perfis';
const tempos = n => TEMPOS_DO_SOM.some(([k]) => k === n) ? TEMPOS_DO_SOM : [...TEMPOS_DO_SOM, [n, tr('{0} min', n)]].sort((a, b) => a[0] - b[0]);
const hora = t => new Date(t * 1000).toLocaleTimeString(REGIAO, { hour: '2-digit', minute: '2-digit' });
const iguais = (a, b) => a.length === b.length && a.every(x => b.includes(x));
const nomes = l => l.map(id => NOME_DO_SOM[id]).filter(Boolean).join(', ');
const perfilDe = c => c.ambiente_perfis.find(p => iguais(p.sons, c.ambiente_sons));
const situacao = a => a.carregando ? tr('Preparando…') : a.esperando ? tr('Esperando o fone') : !a.ligado ? '' : a.fim ? tr('Tocando até {0}', hora(a.fim)) : tr('Tocando sem parar');

export const AMBIENTE = `<section class="ambiente"><h2>${tr('Som de ambiente')}</h2><div><select id="som-perfil" aria-label="${tr('Perfil de som')}"></select><p class="nota" id="som-nota"></p></div><button type="button" class="elo" id="som-abre" aria-haspopup="dialog">${tr('Escolher sons')}</button></section>`;

export function ligaAmbiente(el) {
  const lista = $('#som-perfil', el);
  let antes = '';
  $('#som-abre', el).onclick = abreSons;
  lista.onchange = () => { if (lista.value !== MINHA) age(lista.value ? 'mistura:' + lista.value : 'ambiente:nao'); };
  return v => {
    const c = v.config, a = v.ambiente, p = perfilDe(c);
    const html = opcoesHtml([['', tr('Desligado')], ...a.ligado && !p ? [[MINHA, tr('Minha seleção')]] : [], ...c.ambiente_perfis.map(x => [x.nome, nomeDaMistura(x.nome)])]);
    if (html !== antes) { antes = html; lista.innerHTML = html; }
    if (!lista.matches(':open')) lista.value = !a.ligado ? '' : p?.nome ?? MINHA;
    $('#som-nota', el).textContent = situacao(a);
  };
}

function abreSons() {
  const d = document.createElement('dialog');
  d.className = 'sons';
  d.innerHTML = `<header><h1>${tr('Som de ambiente')}</h1><button type="button" class="icone" id="s-fecha" aria-label="${tr('Fechar')}"><svg viewBox="0 0 24 24"><path d="m6.500 6.500 11 11M17.500 6.500l-11 11"/></svg></button></header>
    <div class="corpo"><aside aria-label="${tr('Categorias')}">${[[PERFIS, tr('Meus perfis')], ...TEMAS_DE_SOM.map(([t], i) => [i, t])].map(([k, t]) => `<button type="button" data-tema="${k}"><span>${t}<small></small></span></button>`).join('')}</aside><div class="lista"></div></div>
    <div class="mesa"><div class="escolhidos"></div>
      <div class="linha"><b4-nivel solto config="ambiente_volume" min="0" max="100" passo="5" formato="%" titulo="${tr('Volume')}"></b4-nivel></div>
      <div class="linha"><span class="rotulo">${tr('Duração')}<small role="status" id="s-nota"></small></span><select id="s-tempo" aria-label="${tr('Duração')}"></select><button type="button" class="botao cheio" id="s-toca"></button></div></div>`;
  document.body.append(d);
  const area = $('.lista', d), escolhidos = $('.escolhidos', d), tempo = $('#s-tempo', d);
  let tema = atual().config.ambiente_sons.length && !perfilDe(atual().config) ? TEMAS_DE_SOM.findIndex(([, l]) => l.some(([id]) => id === atual().config.ambiente_sons[0])) : PERFIS, desenho = '', mesa = '', salvando = false, minutos;
  const troca = id => {
    const l = atual().config.ambiente_sons, tira = l.includes(id);
    if (!tira && l.length >= JUNTOS) return recado(tr('São até {0} sons juntos. Tire um para pôr outro.', JUNTOS));
    configura({ ambiente_sons: tira ? l.filter(x => x !== id) : [...l, id] });
    if (!tira && !atual().ambiente.ligado) age('ambiente:sim');
  };
  const pinta = v => {
    const c = v.config, l = c.ambiente_sons, ligado = v.ambiente.ligado, p = perfilDe(c);
    $$('[data-tema]', d).forEach(b => {
      const k = b.dataset.tema, meu = k === String(tema);
      if (meu) b.setAttribute('aria-current', 'true'); else b.removeAttribute('aria-current');
      $('small', b).textContent = k === PERFIS ? (p ? nomeDaMistura(p.nome) : '') : nomes(TEMAS_DE_SOM[k][1].map(([id]) => id).filter(id => l.includes(id)));
    });
    const novo = JSON.stringify([tema, l, tema === PERFIS && [c.ambiente_perfis, ligado]]);
    if (novo !== desenho) {
      desenho = novo;
      area.innerHTML = tema === PERFIS
        ? c.ambiente_perfis.map((x, i) => { const toca = ligado && p === x; return `<div class="linha"><span class="rotulo">${seguro(nomeDaMistura(x.nome))}<small>${nomes(x.sons)}</small></span><button type="button" class="elo" data-apaga="${i}">${tr('Apagar')}</button><button type="button" class="botao" data-perfil="${i}">${toca ? tr('Parar') : tr('Tocar')}</button></div>`; }).join('') || `<p class="nota">${tr('Escolha sons nas categorias e salve a combinação aqui.')}</p>`
        : `<h2 class="parte">${TEMAS_DE_SOM[tema][0]}</h2><div class="fichas">${TEMAS_DE_SOM[tema][1].map(([id, n]) => `<button type="button" data-som="${id}" aria-pressed="${l.includes(id)}">${n}</button>`).join('')}</div>`;
    }
    const nova = JSON.stringify([l, salvando, p?.nome]);
    if (nova !== mesa) {
      const escrito = $('input', escolhidos)?.value ?? '';
      mesa = nova;
      escolhidos.innerHTML = salvando ? `<form><input type="text" maxlength="30" aria-label="${tr('Nome do perfil')}" placeholder="${tr('Nome do perfil')}"><button class="botao cheio">${tr('Salvar')}</button><button type="button" class="botao" data-desiste>${tr('Cancelar')}</button></form>`
        : l.length ? `<div class="fichas">${l.map(id => `<button type="button" data-som="${id}" aria-pressed="true" aria-label="${tr('Tirar {0}', NOME_DO_SOM[id])}">${NOME_DO_SOM[id]}<svg viewBox="0 0 24 24" aria-hidden="true"><path d="m7 7 10 10M17 7 7 17"/></svg></button>`).join('')}</div>${p ? '' : `<button type="button" class="elo" data-salva>${tr('Salvar como perfil')}</button>`}` : `<p class="nota">${tr('Toque em um som para ouvir. Dá para juntar até {0}.', JUNTOS)}</p>`;
      if (salvando) { $('input', escolhidos).value = escrito; $('input', escolhidos).focus(); }
    }
    if (minutos !== c.ambiente_minutos) { minutos = c.ambiente_minutos; tempo.innerHTML = opcoesHtml(tempos(minutos)); }
    if (!tempo.matches(':open')) tempo.value = c.ambiente_minutos;
    const b = $('#s-toca', d); b.textContent = ligado ? tr('Parar') : tr('Tocar'); b.disabled = !l.length;
    $('#s-nota', d).textContent = situacao(v.ambiente);
  };
  $('aside', d).onclick = e => { const k = e.target.closest('[data-tema]')?.dataset.tema; if (k != null) { tema = k === PERFIS ? k : +k; area.scrollTop = 0; pinta(atual()); } };
  area.onclick = e => {
    const { som, perfil, apaga } = e.target.dataset, c = atual().config, l = c.ambiente_perfis;
    if (som) troca(som);
    if (perfil) age(atual().ambiente.ligado && perfilDe(c) === l[perfil] ? 'ambiente:nao' : 'mistura:' + l[perfil].nome);
    if (apaga) configura({ ambiente_perfis: l.filter((_, i) => i !== +apaga) });
  };
  escolhidos.onclick = e => {
    const alvo = e.target.closest('button');
    if (!alvo) return;
    if (alvo.dataset.som) troca(alvo.dataset.som);
    if ('salva' in alvo.dataset || 'desiste' in alvo.dataset) { salvando = 'salva' in alvo.dataset; pinta(atual()); }
  };
  escolhidos.onsubmit = e => {
    e.preventDefault();
    const nome = $('input', escolhidos).value.trim(), c = atual().config;
    if (!nome) return;
    if (c.ambiente_perfis.some(p => [p.nome, nomeDaMistura(p.nome)].some(n => n.toLowerCase() === nome.toLowerCase()))) return recado(tr('Já existe um perfil com esse nome.'), { erro: true });
    salvando = false; tema = PERFIS;
    configura({ ambiente_perfis: [{ nome, sons: c.ambiente_sons }, ...c.ambiente_perfis] });
    recado(tr('Perfil salvo'));
  };
  tempo.onchange = () => configura({ ambiente_minutos: +tempo.value });
  $('#s-toca', d).onclick = () => age('ambiente');
  $('#s-fecha', d).onclick = () => d.close();
  const solta = ouve(pinta);
  d.onclose = () => { solta(); d.remove(); };
  d.showModal();
}
