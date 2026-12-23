import { $, $$, calmo } from '../nucleo/dom.js';
import { atual, configura, ouve } from '../nucleo/loja.js';
import { age, chama, escuta } from '../nucleo/ponte.js';
import { LIGA_PROPRIA, ORDEM_DAS_SECOES, SECOES_PROPRIAS, WEB } from '../nucleo/plataforma.js';
import { abreFabrica } from './fabrica.js';
import { ligaPreferencias, PREFERENCIAS } from './preferencias.js';
import { PROJETO } from '../nucleo/projeto.js';
import { IDIOMA, IDIOMAS, REGIAO, tr, trocaIdioma } from '../nucleo/idioma.js';

export const classe = 'ajustes';

const SECOES = {
  aparencia: [tr('Aparência'), `<section><h1>${tr('Aparência')}</h1>
    <b4-segmento config="tema" opcoes="temas" titulo="${tr('Tema')}"></b4-segmento>
    <div class="linha"><span class="rotulo">${tr('Cor de destaque')}</span><div class="cores" role="radiogroup" aria-label="${tr('Cor de destaque')}"></div></div>
    <b4-menu config="cor_fone" opcoes="cores_fone" titulo="${tr('Cor do fone')}"></b4-menu>
    <b4-chave config="bandeja_bateria" titulo="${tr('Bateria no ícone da bandeja')}" descricao="${tr('Mostra a porcentagem do fone com menos carga')}"></b4-chave></section>`],
  avisos: [tr('Avisos e conexão'), `<section><h1>${tr('Fone por perto')}</h1>
    <b4-chave config="proximidade" titulo="${tr('Perceber o fone por perto')}" descricao="${tr('Só ouve o anúncio que o fone já transmite. Nada é enviado')}"></b4-chave>
    <b4-segmento config="alcance" quando="config.proximidade" opcoes="alcances" titulo="${tr('Distância')}"></b4-segmento>
    <b4-chave config="conectar_sozinho" quando="config.proximidade" titulo="${tr('Conectar sem perguntar')}"></b4-chave>
    <b4-chave config="avisar_no_celular" quando="config.proximidade" titulo="${tr('Oferecer também quando estiver em uso no celular')}"></b4-chave>
    <section><h1>${tr('Avisos')}</h1>
    <b4-chave config="cartao_ao_conectar" titulo="${tr('Avisar ao conectar')}" descricao="${tr('Mostra os fones e a bateria de cada um e do estojo')}"></b4-chave>
    <b4-menu config="estilo_aviso" opcoes="avisos" titulo="${tr('Tipo de aviso')}"></b4-menu>
    <b4-menu config="posicao_cartao" quando="config.estilo_aviso=cartao" opcoes="posicoes" titulo="${tr('Lugar do cartão')}"></b4-menu>
    <b4-nivel config="alerta_bateria" min="5" max="50" passo="5" formato="%" titulo="${tr('Avisar bateria em')}"></b4-nivel>
    <b4-chave config="aviso_de_carga" titulo="${tr('Avisar quando terminar de carregar')}" descricao="${tr('Com a tampa aberta ou com um fone em uso. De tampa fechada, os fones desconectam')}"></b4-chave></section></section>`],
  chamadas: [tr('Chamadas e áudio'), `<section><h1>${tr('Chamadas')}</h1>
    <b4-chave campo="propria_voz" titulo="${tr('Ouvir minha voz em chamadas')}"></b4-chave>
    <b4-chave campo="caminho_chamada" titulo="${tr('Passar a chamada para o fone ao colocar')}" descricao="${tr('E de volta ao celular ao tirar')}"></b4-chave>
    <b4-chave campo="chamada_nitida" titulo="${tr('Som de chamada mais nítido')}"></b4-chave>
    <section><h1>${tr('Conexão e áudio')}</h1>
    <b4-chave campo="conexao_continua" titulo="${tr('Conexão contínua')}" descricao="${tr('Conecta a outro aparelho sem precisar desconectar deste')}"></b4-chave>
    <b4-chave campo="falar_sem_parar" titulo="${tr('Falar sem interrupção')}" descricao="${tr('Recurso de voz da Samsung. Pode não ter efeito no computador')}"></b4-chave>
    <b4-chave campo="baixa_latencia" titulo="${tr('Baixa latência')}" descricao="${tr('Menos atraso em jogos e vídeos')}"></b4-chave>
    <b4-chave campo="espacial" titulo="${tr('Áudio 360')}" descricao="${tr('Ativa no fone. O efeito completo depende de um aparelho Galaxy')}"></b4-chave>
    <label class="linha"><span class="rotulo">${tr('Forçar codec SBC no Windows')}<small>${tr('Menos atraso, um pouco menos de qualidade. Vale para todos os fones deste computador e pede permissão de administrador')}</small></span><input type="checkbox" role="switch" class="chave" id="sbc"></label></section></section>`],
  bateria: [tr('Bateria'), `<section><h1>${tr('Últimas 24 horas')}</h1><b4-grafico horas="24"></b4-grafico><section><h1>${tr('Últimos 7 dias')}</h1><b4-grafico horas="168"></b4-grafico></section>${WEB ? '' : `<section><h1>${tr('Saúde da bateria')}</h1><div id="saude"></div></section>`}</section>`],
  ferramentas: [tr('Ferramentas'), `<section><h1>${tr('Ferramentas')}</h1>
    <div class="linha"><span class="rotulo">${tr('Teste de encaixe')}<small id="r-encaixe">${tr('Coloque os dois fones e toque em testar. Um som será reproduzido')}</small></span><button class="botao" id="encaixe">${tr('Testar')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Autoteste')}<small id="r-autoteste">${tr('O fone confere os próprios sensores')}</small></span><button class="botao" id="autoteste">${tr('Conferir')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Modo de pareamento')}<small>${tr('Para conectar a um aparelho novo. O fone sai deste computador')}</small></span><button class="botao" id="parear">${tr('Iniciar')}</button></div></section>`],
  windows: [tr('Integração'), `<section><h1>${tr('Integração com o Windows')}</h1>
    <b4-chave config="aviso_de_modo" titulo="${tr('Aviso ao trocar o modo de ruído')}" descricao="${tr('Aparece embaixo por um instante, como o do volume')}"></b4-chave>
    <b4-chave config="aviso_de_microfone" titulo="${tr('Aviso ao silenciar o microfone')}" descricao="${tr('Mostra se você ficou mudo, mesmo com o app fechado na bandeja')}"></b4-chave>
    <b4-chave config="botoes_na_miniatura" titulo="${tr('Botões na miniatura da barra de tarefas')}" descricao="${tr('Anterior, tocar, próxima e modo, com a janela do app aberta')}"></b4-chave>
    <b4-chave config="paleta" titulo="${tr('Comandos na Paleta do PowerToys')}" descricao="${tr('Modos, perfis e música pela busca da Paleta de Comandos')}"></b4-chave>
    <b4-chave config="widget" titulo="${tr('Cartão no painel de Widgets')}" descricao="${tr('Bateria e modos. Adicione pelo + do painel')}"></b4-chave>
    <div class="linha" id="desenvolvedor" hidden><span class="rotulo">${tr('O cartão precisa do Modo de desenvolvedor')}<small>${tr('Regra do Windows para cartões de fora da Microsoft Store. Com ele ligado, o Windows aceita instalar programas sem verificação. Depois de ligar, reinicie o computador')}</small></span><button class="botao" id="abrir-desenvolvedor">${tr('Abrir configurações')}</button></div>
    <div class="linha" id="pacote" hidden><span class="rotulo">${tr('Falta instalar a parte da Paleta e dos Widgets')}<small id="r-pacote">${tr('Só uma vez. O Windows pede permissão de administrador')}</small></span><button class="botao cheio" id="instalar">${tr('Instalar')}</button></div></section>`],
  aplicativo: [tr('Aplicativo'), `<section><h1>${tr('Aplicativo')}</h1>
    <b4-chave config="iniciar_com_windows" titulo="${tr('Iniciar com o Windows')}" descricao="${tr('Abre direto na bandeja')}"></b4-chave>
    <b4-chave config="fechar_para_bandeja" titulo="${tr('Continuar na bandeja ao fechar')}" descricao="${tr('Necessário para avisos, perfis e atalhos')}"></b4-chave>
    <b4-chave config="atualizar_sozinho" titulo="${tr('Atualizar sozinho')}" descricao="${tr('Baixa a versão nova do GitHub e instala quando os fones não estiverem em uso')}"></b4-chave>
    ${PREFERENCIAS}</section>`],
  sobre: [tr('Sobre o fone'), `<section><h1>${tr('Sobre o fone')}</h1><dl id="infos"></dl>
    <section><p class="nota">${tr('Este app não atualiza o firmware. Para isso, use o app Galaxy Buds da Samsung ou o Galaxy Wearable.')}</p>
    <p class="nota">${tr('Modelo 3D: “SUMSUNG Buds 4 Pro”, de zhe_kan, CC BY-NC-SA 4.0. Protocolo: GalaxyBudsClient, Pods4, BudsBar, buds-connect e BudsSwitch.')}</p></section></section>`],
  restaurar: [tr('Restaurar'), `<section><h1>${tr('Desfazer mudanças')}</h1>
    <div class="linha"><span class="rotulo">${tr('Voltar o fone ao que era')}<small id="r-original">${tr('Devolve todos os ajustes guardados na primeira conexão com este app')}</small></span><button class="botao" id="desfazer">${tr('Desfazer tudo')}</button></div>
    <section><h1>${tr('Restauração de fábrica')}</h1>
    <div class="linha"><span class="rotulo">${tr('Apagar tudo no fone')}<small>${tr('Ajustes, nome e aparelhos pareados. Será preciso parear de novo em cada aparelho')}</small></span><button class="botao perigo" id="fabrica">${tr('Restaurar')}</button></div></section></section>`],
};

Object.assign(SECOES, SECOES_PROPRIAS);

export const html = `<aside>${(ORDEM_DAS_SECOES ?? Object.keys(SECOES)).map(k => [k, SECOES[k]]).map(([k, [t]]) => `<button data-secao="${k}">${t}</button>`).join('')}</aside><div class="conteudo"></div>
<footer class="pe"><label class="idioma"><span>${tr('Idioma')}</span><select>${IDIOMAS.map(([id, nome]) => `<option value="${id}" lang="${id}">${nome}</option>`).join('')}</select></label>
<button class="projeto" aria-label="${tr('Projeto de código aberto. Abrir a página no GitHub')}"><svg viewBox="0 0 16 16"><path d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27.68 0 1.36.09 2 .27 1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.013 8.013 0 0 0 16 8c0-4.42-3.58-8-8-8z"/></svg><span>${tr('Código aberto')}<small>${tr('Ver no GitHub')}</small></span></button><b4-versao></b4-versao></footer>`;

const CORES = [['pessego', tr('Pêssego'), '#f4ad88'], ['gelo', tr('Gelo'), '#a5dbee'], ['rosa', tr('Rosa'), '#f7a8c2'], ['aco', tr('Aço'), '#aeb5b8'], ['windows', tr('Cor do Windows'), '']].filter(([k]) => !WEB || k !== 'windows');
const INFOS = [['firmware_e', tr('Firmware esquerdo')], ['firmware_d', tr('Firmware direito')], ['hardware', tr('Hardware')], ['estojo_versao', tr('Versão do estojo')], ['serie_e', tr('Série esquerdo')], ['serie_d', tr('Série direito')], ['estojo_serie', tr('Série do estojo')], ['sku_e', 'SKU'], ['ciclos_e', tr('Ciclos de carga esquerdo')], ['ciclos_d', tr('Ciclos de carga direito')], ['temperatura_e', tr('Temperatura esquerdo'), '°C'], ['temperatura_d', tr('Temperatura direito'), '°C'], ['tensao_e', tr('Tensão esquerdo'), 'V'], ['tensao_d', tr('Tensão direito'), 'V'], ['versao_voz', tr('Pacote de voz')]];

const LIGA = {
  aplicativo: ligaPreferencias,
  bateria(el) {
    const s = $('#saude', el);
    if (!s) return;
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
  },
  aparencia(el) {
    const c = $('.cores', el);
    c.innerHTML = CORES.map(([k, t, x]) => `<button role="radio" data-cor="${k}" aria-label="${t}" title="${t}" style="--c:${x}"></button>`).join('');
    if (!WEB) chama('cor_do_windows', { escuro: true }).then(x => c.lastChild.style.setProperty('--c', x ?? '#888'));
    c.onclick = e => { const k = e.target.dataset.cor; if (k) configura({ cor: k }); };
    return ouve(v => $$('button', c).forEach(b => b.setAttribute('aria-checked', b.dataset.cor === v.config.cor)));
  },
  windows(el) {
    const l = $('#pacote', el), r = $('#r-pacote', el), b = $('#instalar', el);
    const d = $('#desenvolvedor', el);
    let falta = false;
    const mostra = v => { d.hidden = !falta || !v.config.widget; };
    const confere = () => chama('modo_de_desenvolvedor').then(x => { falta = !x; const v = atual(); if (v) mostra(v); });
    $('#abrir-desenvolvedor', el).onclick = () => age('abrir:ms-settings:developers');
    window.addEventListener('focus', confere);
    confere();
    const solta = ouve(mostra);
    chama('integracao_instalada').then(x => {
      l.hidden = x === 'em_dia';
      if (x !== 'antigo') return;
      $('.rotulo', l).firstChild.data = tr('Há uma versão nova da parte da Paleta e dos Widgets');
      b.textContent = tr('Atualizar');
    });
    b.onclick = async () => {
      b.disabled = true; r.textContent = tr('Instalando…');
      const ok = await chama('instalar_integracao');
      l.hidden = ok; b.disabled = false; r.textContent = tr('Não foi instalado. Tente de novo e aceite o pedido do Windows');
    };
    return () => { solta(); window.removeEventListener('focus', confere); };
  },
  chamadas(el) {
    const s = $('#sbc', el);
    chama('sbc').then(x => { s.checked = x; });
    s.onchange = async () => { s.disabled = true; if (!await chama('definir_sbc', { ligado: s.checked })) s.checked = !s.checked; s.disabled = false; };
  },
  ferramentas(el) {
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
  },
  sobre(el) {
    age('informacoes');
    return ouve(v => {
      const dl = $('#infos', el); dl.textContent = '';
      const linha = (t, x) => { const a = document.createElement('dt'), b = document.createElement('dd'); a.textContent = t; b.textContent = x; dl.append(a, b); };
      linha(tr('Modelo'), 'Galaxy Buds4 Pro (SM-R640)');
      for (const [k, t, u = ''] of INFOS) { const x = v.fone.info[k]; if (x != null) linha(t, (typeof x === 'number' && !Number.isInteger(x) ? x.toLocaleString(REGIAO, { maximumFractionDigits: u === 'V' ? 2 : 1 }) : x) + (u && ' ' + u)); }
    });
  },
  restaurar(el) {
    const d = $('#desfazer', el), f = $('#fabrica', el);
    d.onclick = () => chama('desfazer_tudo');
    f.onclick = abreFabrica;
    return ouve(v => { d.disabled = !v.fone.sincronizado || !v.tem_original; f.disabled = !v.fone.sincronizado; if (!v.tem_original) $('#r-original', el).textContent = tr('A configuração original será guardada na próxima conexão'); });
  },
};

Object.assign(LIGA, LIGA_PROPRIA);

export function liga(el) {
  const area = $('.conteudo', el), idioma = $('.idioma select', el); let solta = null;
  idioma.value = IDIOMA;
  idioma.onchange = () => { idioma.disabled = true; trocaIdioma(idioma.value); };
  $('.projeto', el).onclick = () => age('abrir:' + PROJETO);
  const abre = k => {
    solta?.(); area.innerHTML = SECOES[k][1]; area.scrollTop = 0;
    solta = LIGA[k]?.(area) ?? null;
    $$('[data-secao]', el).forEach(b => {
      if (b.dataset.secao !== k) return b.removeAttribute('aria-current');
      b.setAttribute('aria-current', 'true'); b.scrollIntoView({ block: 'nearest', inline: 'center', behavior: calmo.matches ? 'auto' : 'smooth' });
    });
  };
  el.firstChild.onclick = e => { const k = e.target.dataset.secao; if (k) abre(k); };
  abre('aparencia');
  return () => solta?.();
}
