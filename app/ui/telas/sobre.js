import { $ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age, chama, escuta } from '../nucleo/ponte.js';
import { WEB } from '../nucleo/plataforma.js';
import { PROJETO } from '../nucleo/projeto.js';
import { junta } from './paginas.js';
import { REGIAO, tr } from '../nucleo/idioma.js';

const INFOS = [['firmware_e', tr('Firmware esquerdo')], ['firmware_d', tr('Firmware direito')], ['hardware', tr('Hardware')], ['estojo_versao', tr('Versão do estojo')], ['serie_e', tr('Série esquerdo')], ['serie_d', tr('Série direito')], ['estojo_serie', tr('Série do estojo')], ['sku_e', 'SKU'], ['ciclos_e', tr('Ciclos de carga esquerdo')], ['ciclos_d', tr('Ciclos de carga direito')], ['temperatura_e', tr('Temperatura esquerdo'), '°C'], ['temperatura_d', tr('Temperatura direito'), '°C'], ['tensao_e', tr('Tensão esquerdo'), 'V'], ['tensao_d', tr('Tensão direito'), 'V'], ['versao_voz', tr('Pacote de voz')]];

function ligaSaude(el) {
  const s = $('#saude', el);
  if (!s) return () => {};
  const tempo = n => tr('{0} h {1} min', Math.floor(n / 60), n % 60);
  const mostra = async () => {
    const r = await chama('saude');
    if (!r) return s.innerHTML = `<p class="nota">${tr('Juntando dados. Aparece depois de algumas horas de uso.')}</p>`;
    const ritmo = { e: tr('O esquerdo gasta mais rápido que o direito'), d: tr('O direito gasta mais rápido que o esquerdo') }[r.rapido] ?? tr('Os dois gastam no mesmo ritmo');
    const antes = r.antes ? `<small>${tr('Há {0} meses: esquerdo {1}, direito {2}', r.antes.meses, tempo(r.antes.e), tempo(r.antes.d))}</small>` : '';
    s.innerHTML = `<h2>${tr('Uma carga dura cerca de')}</h2>
      <div class="linha"><span class="rotulo">${tr('Esquerdo')}</span><span class="valor">${tempo(r.e)}</span></div>
      <div class="linha"><span class="rotulo">${tr('Direito')}</span><span class="valor">${tempo(r.d)}</span></div>
      <div class="linha"><span class="rotulo">${ritmo}${antes}</span></div>
      <p class="nota">${tr('É uma estimativa deste aparelho. Chamadas e modo de ruído mudam a duração.')}</p>`;
  };
  mostra();
  const solta = escuta('historico', mostra);
  return () => solta.then(x => x());
}
function ligaInfos(el) {
  age('informacoes');
  return ouve(v => {
    const dl = $('#infos', el); dl.textContent = '';
    const linha = (t, x) => { const a = document.createElement('dt'), b = document.createElement('dd'); a.textContent = t; b.textContent = x; dl.append(a, b); };
    linha(tr('Modelo'), 'Galaxy Buds4 Pro (SM-R640)');
    for (const [k, t, u = ''] of INFOS) { const x = v.fone.info[k]; if (x != null) linha(t, (typeof x === 'number' && !Number.isInteger(x) ? x.toLocaleString(REGIAO, { maximumFractionDigits: u === 'V' ? 2 : 1 }) : x) + (u && ' ' + u)); }
  });
}

export const SOBRE = {
  titulo: tr('Sobre'), resumo: v => junta('Buds4 Pro', v.versao && tr('Versão {0}', v.versao)),
  html: `<section><dl id="infos"></dl></section>
  <section><h2 class="parte">${tr('Últimas 24 horas')}</h2><b4-grafico horas="24"></b4-grafico></section>
  <section><h2 class="parte">${tr('Últimos 7 dias')}</h2><b4-grafico horas="168"></b4-grafico></section>
  ${WEB ? '' : `<section><h2 class="parte">${tr('Saúde da bateria')}</h2><div id="saude"></div></section>`}
  <section><h2 class="parte">${tr('Sobre o app')}</h2>
    ${WEB ? '' : `<b4-chave config="atualizar_sozinho" titulo="${tr('Atualizar sozinho')}" descricao="${tr('Baixa a versão nova do GitHub e instala quando os fones não estiverem em uso')}"></b4-chave>`}
    <p class="nota creditos">${tr('Este app não atualiza o firmware. Para isso, use o app Galaxy Buds da Samsung ou o Galaxy Wearable.')} ${tr('Modelo 3D: “SUMSUNG Buds 4 Pro”, de zhe_kan, CC BY-NC-SA 4.0. Protocolo: GalaxyBudsClient, Pods4, BudsBar, buds-connect e BudsSwitch.')}</p>
    <button type="button" class="cartaz projeto"><svg viewBox="0 0 16 16"><path d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27.68 0 1.36.09 2 .27 1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.013 8.013 0 0 0 16 8c0-4.42-3.58-8-8-8z"/></svg><span>${tr('Projeto de código aberto')}<small>${tr('Conheça e acompanhe no GitHub')}</small></span></button>
    <b4-versao></b4-versao></section>`,
  liga(el) {
    $('.projeto', el).onclick = () => age('abrir:' + PROJETO);
    const soltas = [ligaSaude(el), ligaInfos(el)];
    return () => soltas.forEach(f => f());
  },
};
