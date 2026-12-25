const ouvintes = {};
export const escuta = (nome, f) => { (ouvintes[nome] ??= new Set()).add(f); return Promise.resolve(() => ouvintes[nome].delete(f)); };
const emite = (nome, d) => ouvintes[nome]?.forEach(f => f(structuredClone(d)));

const visao = {
  situacao: 'conectado', nome: 'Galaxy Buds4 Pro', perto: null, chamando: false, perfil: null, perfil_fixo: false, microfone_mudo: false, buscando: false, ouvindo: false, pausa: null, troca_ocupada: false, tem_original: true, versao: '0.0.0', atualizacao: { fase: 'parada' },
  tocando: { titulo: 'Faixa de exemplo', artista: 'Artista', tocando: true },
  ia: { conteudo: { categoria: 'rock', genero: 'Hard rock', fonte: 'catalogo' }, som: null, foco: null, conversa: null, em_uso: { programa: 'chrome.exe', site: 'YouTube', jogo: false }, gravador: { gravando: null, desde: 0, nivel: 0, transcrevendo: null, pensando: null, baixando: null, pronta: true }, sugestoes: [], pensando: false, mudou: false, curva: null, devolvendo: false },
  economia: { ativa: false, itens: '' },
  ambiente: { ligado: false, carregando: false, esperando: false, fim: null },
  fone: {
    bateria_e: 82, bateria_d: 79, bateria_estojo: 64, lugar_e: 'no_ouvido', lugar_d: 'no_ouvido', carregando_e: false, carregando_d: false, carregando_estojo: false,
    cor: 359, revisao: 4, mudo_e: false, mudo_d: false, sincronizado: true, multiponto: { dois_aparelhos: true, aqui: true, tocando: true, em_chamada: false }, outro: 'celular',
    ajustes: {
      modo: 1, nivel_anc: 4, volume_ambiente: 2, nivel_adaptativo: 1, sons_altos: false, conversa: true, conversa_tempo: 1, sirene: true, um_fone: false, volume_adaptativo: false,
      pausa_auto: true, amb_ligado: true, amb_e: 2, amb_d: 2, amb_feixe: 0, amb_voz: true, amb_reducao: 6, amb_extra: false, eq: 7, eq_bandas: [4, 5, 2, -1, 0, 2, 3, 2, 4], eq_adaptativo: true,
      balanco: 16, toque_um: true, toque_dois: true, toque_tres: true, toque_segurar: true, toque_deslizar: true, toque_dois_chamada: true, toque_segurar_chamada: true, acao_e: 2, acao_d: 6,
      ciclo_e: 9, ciclo_d: 11, conexao_continua: true, propria_voz: false, caminho_chamada: true, chamada_nitida: false, baixa_latencia: false, falar_sem_parar: false, comandos_voz: false,
      bixby: false, bixby_idioma: 7, espacial: false, rastreio: false,
    },
    info: { firmware_e: 'R640XXU0AZD2', firmware_d: 'R640XXU0AZD2', hardware: 'rev1.0', serie_e: 'EXEMPLO0001', serie_d: 'EXEMPLO0002', estojo_versao: 'R640XXUZD1', temperatura_e: 33.4, temperatura_d: 33.1, tensao_e: 4.12, tensao_d: 4.09, ciclos_e: 12, ciclos_d: 12 },
  },
  config: {
    tema: 'dark', cor: 'pessego', cor_fone: 'auto', bandeja_bateria: false, aviso_de_modo: true, aviso_de_microfone: true, atualizar_sozinho: true, daqui_ligado: false, daqui_modo: null, daqui_eq: null, botoes_na_miniatura: true, paleta: true, widget: true, iniciar_com_windows: false, fechar_para_bandeja: true, cartao_ao_conectar: true, estilo_aviso: 'cartao', posicao_cartao: 'baixo_direita',
    alerta_bateria: 15, aviso_de_carga: true, economia_ligada: false, economia_nivel: 20, economia_itens: ['ruido', 'voz', 'volume', 'espacial', 'sensor'], proximidade: true, alcance: 'sala', conectar_sozinho: false, avisar_no_celular: false, troca_automatica: true, chamar_ao_tocar: true, pausar_ao_perder: true, tirar_bloqueia: false, tirar_pausa: false, colocar_retoma: false,
    postura: false, postura_graus: 25, gestos_cabeca: false, gesto_sim: 'tocar', gesto_nao: 'proxima', segurar_e: 'microfone', segurar_d: 'microfone', bixby_acao: 'nada', atalhos: { ruido: 'Ctrl+Alt+N' }, perfis_voltam: true,
    eq_salvos: [{ nome: 'Podcast', bandas: [-4, -3, 0, 2, 4, 4, 2, 0, -1] }], escuta_microfone: '', escuta_volume: 100, eixo_sim: null, eixo_nao: null, endereco: 1, dono: 1,
    ambiente_sons: ['chuva_telhado'], ambiente_perfis: [{ nome: 'Noite no brejo', sons: ['chuva_leve', 'vento_arvores', 'sapos'] }, { nome: 'Cabana na chuva', sons: ['lareira', 'chuva_telhado', 'trovao_longe'] }, { nome: 'Acampamento', sons: ['fogueira', 'grilos', 'riacho'] }, { nome: 'Praia ao entardecer', sons: ['mar', 'vento_suave'] }], ambiente_minutos: 0, ambiente_volume: 40, ia_foco_som: false,
    ia_ativa: false, ia_mcp: true, auto_janela: true, ia_gravar_mic: '', ia_gravar_computador: false, ia_gravar_lingua: '', ia_gravar_resumo: true, ia_ler_gravacoes: false, ia_cerebro: '', auto_conteudo: false, auto_so_musica: true, auto_reserva: '', ia_perguntar: true, auto_tabela: {}, auto_hora: false, auto_hora_inicio: 22, auto_hora_fim: 7, auto_volume: false, ia_foco_minutos: 50, ia_foco_pausa: true, ia_haste: 'nenhuma', ia_voz: '', ia_traduz_de: 'en', ia_avisos: false, ia_avisos_falados: true, ia_avisos_minimo: 60,
    perfis: [{ nome: 'Reunião', programas: [], quando: 'microfone', ativo: false, ajustes: { modo: 2, propria_voz: true } }, { nome: 'Música', programas: ['spotify.exe'], quando: 'na_frente', ativo: true, ajustes: { modo: 1, eq: 7 } }],
  },
};
const PROGRAMAS = [{ id: 'claude_code', nome: 'Claude Code', ligado: false, responde: true, conta: true }, { id: 'claude_app', nome: 'Claude', ligado: false, responde: false, conta: null }, { id: 'ollama', nome: 'Ollama', ligado: false, responde: true, conta: null }];
let GRAVACOES = [{ id: '20261224-1530', nome: '', quando: 1766600000, segundos: 754, microfone: '', lingua: 'pt', falas: [{ ms: 0, texto: 'Fala de exemplo.' }], lido: 1, transcrita: true, resumo: 'Resumo de exemplo.', trocas: [{ pergunta: 'Pergunta de exemplo?', resposta: 'Resposta de exemplo.' }] }];
let estilos = [];
let curva = null;
let arquivo = { app: 'meus-buds', formato: 1, origem: 'windows', curvas: [{ nome: 'Graves', bandas: [6, 5, 3, 1, 0, 0, 0, 1, 2] }], preferencias: { tema: 'light', cor: 'gelo', alerta_bateria: 25 } };
let lido = null;
let saude = { e: 380, d: 300, rapido: 'd', antes: { meses: 8, e: 430, d: 410 } };
let cartao = { tipo: 'conectado', e: 82, d: 79, estojo: 64 };
const muda = () => emite('visao', visao);
function ajusta({ chave, valor }) {
  const a = visao.fone.ajustes;
  if (chave === 'eq_bandas') a.eq = 7;
  a[chave] = valor;
  emite('enviando', { chave }); muda();
  setTimeout(() => emite('confirmado', { chave }), 260);
}
const ACOES = {
  mistura: n => { visao.config.ambiente_sons = visao.config.ambiente_perfis.find(p => p.nome === n).sons; ACOES.ambiente('sim'); },
  ambiente: q => { const a = visao.ambiente, m = visao.config.ambiente_minutos; a.ligado = q ? q === 'sim' : !a.ligado; a.fim = a.ligado && m ? Math.floor(Date.now() / 1000) + m * 60 : null; muda(); },
  economia: () => { visao.economia = { ativa: false, itens: '' }; muda(); },
  ruido: () => ajusta({ chave: 'modo', valor: (visao.fone.ajustes.modo + 1) % 4 }),
  modo: n => ajusta({ chave: 'modo', valor: +n }),
  trazer: () => { visao.fone.multiponto.aqui = true; muda(); },
  microfone: () => { visao.microfone_mudo = !visao.microfone_mudo; muda(); },
  verificar_atualizacao: () => { visao.atualizacao = { fase: 'procurando' }; muda(); setTimeout(() => { visao.atualizacao = { fase: 'em_dia' }; muda(); }, 700); },
  ouvir: q => { visao.ouvindo = q ? q === 'sim' : !visao.ouvindo; muda(); },
  tocar: () => { visao.tocando.tocando = !visao.tocando.tocando; muda(); },
  buscar: () => { visao.buscando = true; muda(); }, parar_busca: () => { visao.buscando = false; muda(); },
  encaixe: () => setTimeout(() => emite('encaixe', { e: 1, d: 0 }), 1500),
  autoteste: () => setTimeout(() => emite('autoteste', { erros: 0 }), 900),
  ensinar: q => setTimeout(() => { visao.config.eixo_sim = visao.config.eixo_nao = [0, 0, 1]; emite('ensinou', { sim: q === 'sim', ok: true }); muda(); }, 1500),
  esquecer_movimentos: () => { visao.config.eixo_sim = visao.config.eixo_nao = null; muda(); },
  testar_cabeca: () => setTimeout(() => emite('gesto', { sim: true }), 1800),
  pausar_em: n => { visao.pausa = +n ? { minutos: +n, fim: Math.floor(Date.now() / 1000) + n * 60 } : null; muda(); },
  foco: n => { visao.ia.foco = +n ? { minutos: +n, fim: Math.floor(Date.now() / 1000) + n * 60 } : null; muda(); },
  classificar: c => { visao.ia.conteudo = { categoria: c, genero: '', fonte: 'voce' }; muda(); },
  estilo: id => { if (id) ajusta({ chave: 'eq_bandas', valor: estilos.find(e => e.id === id).curva }); else ajusta({ chave: 'eq', valor: 0 }); visao.ia.curva = id ? 'estilo' : null; visao.ia.estilo = id || null; muda(); },
  conversar: () => { visao.ia.conversa = visao.ia.conversa ? null : { fase: 'ouvindo', traduz: false, eu: '', ia: '' }; muda(); },
  traduzir: () => { visao.ia.conversa = visao.ia.conversa ? null : { fase: 'ouvindo', traduz: true, eu: '', ia: '' }; muda(); },
  gravar: () => { const g = visao.ia.gravador; g.gravando = g.gravando ? null : '20261225-1000'; g.desde = Date.now() / 1000; g.nivel = 40; if (g.gravando) GRAVACOES = [{ ...GRAVACOES.at(-1), id: g.gravando, segundos: 0, falas: [], resumo: '', trocas: [], transcrita: false }, ...GRAVACOES]; emite('gravacoes'); muda(); },
  perguntar: a => { const [id, ...p] = a.split(':'); GRAVACOES.find(g => g.id === id).trocas.push({ pergunta: p.join(':'), resposta: 'Resposta de exemplo.' }); emite('gravacoes'); },
  apagar_gravacao: id => { GRAVACOES = GRAVACOES.filter(g => g.id !== id); emite('gravacoes'); },
  tirar_transcricao: () => { visao.ia.gravador.pronta = false; muda(); },
  baixar_transcricao: () => { visao.ia.gravador.pronta = true; muda(); },
  sugerir: () => { visao.ia.pensando = true; muda(); setTimeout(() => { visao.ia.pensando = false; visao.ia.sugestoes = [{ texto: 'Sugestão de exemplo', ajustes: { nivel_anc: 3 }, preferencias: {} }]; muda(); }, 400); },
  sugestao: r => { visao.ia.sugestoes.splice(+r.split(':')[0], 1); visao.ia.mudou = r.endsWith('sim'); muda(); },
  desfazer_ia: () => { visao.ia.mudou = false; muda(); },
  perfil: n => { visao.perfil = n || null; visao.perfil_fixo = Boolean(n); muda(); },
};
const FUNCOES = {
  visao: () => visao, cartao: () => cartao, curva: () => { const c = curva; curva = null; return c; }, ajustar: ajusta,
  agir: ({ acao }) => { const [n, ...r] = acao.split(':'); ACOES[n]?.(r.join(':')); },
  configurar: ({ partes }) => { Object.assign(visao.config, partes); muda(); },
  programas: () => [{ exe: 'spotify.exe', titulo: 'Spotify' }, { exe: 'chrome.exe', titulo: 'Página inicial' }],
  microfones: () => [{ id: 'a', nome: 'Microfone (Realtek Audio)' }, { id: 'b', nome: 'Microfone USB' }],
  historico: () => Array.from({ length: 60 }, (_, i) => ({ t: Date.now() / 1000 - (60 - i) * 1300, e: 100 - (i * 3) % 60, d: 98 - (i * 3) % 58, c: 90 - Math.floor(i / 2) })),
  saude: () => saude,
  cor_do_windows: () => '#db9ee5', integracao_instalada: () => 'falta', modo_de_desenvolvedor: () => false, instalar_integracao: () => true, sbc: () => false, definir_sbc: ({ ligado }) => ligado, escolher_programa: () => 'C:\\Exemplo\\programa.exe',
  desfazer_tudo: () => emite('aviso', { texto: 'Configuração original enviada ao fone.' }),
  restaurar_fabrica: ({ texto }) => emite(texto === 'RESTAURAR' ? 'aviso' : 'falhou', { chave: 'fabrica', texto: 'Simulação: nada foi enviado.' }),
  ia_programas: () => PROGRAMAS, ia_ligar: ({ id, sim }) => { PROGRAMAS.find(p => p.id === id).ligado = sim; return true; }, ia_prompt: () => 'Prompt de exemplo',
  ia_gravacoes: () => GRAVACOES, ia_entradas: () => [{ id: 'a', nome: 'Microfone (Realtek Audio)', do_fone: false }, { id: 'f', nome: 'Headset (Buds4 Pro)', do_fone: true }],
  ia_voz: () => ({ vozes: [{ id: 'maria', nome: 'Microsoft Maria', lingua: 'pt-BR' }], ouve: ['pt-BR'], consentiu: false }),
  ia_catalogo: async () => ({ categorias: [{ id: 'rock', nome: 'Rock' }, { id: 'filme', nome: 'Cinema' }], estilos: estilos = await (await fetch(new URL('../sons/estilos.json', import.meta.url))).json() }),
  janela: () => {},
  comeca: () => ({ atualiza: new URLSearchParams(location.search).has('atualiza'), versao: '0.0.0' }),
  instalar: async () => { for (const n of [6, 21, 44, 67, 88, 100]) { emite('progresso', n); await new Promise(r => setTimeout(r, 420)); } return !new URLSearchParams(location.search).has('falha'); },
  desinstalar: async () => { for (const n of [20, 55, 90]) { emite('progresso', n); await new Promise(r => setTimeout(r, 500)); } return !new URLSearchParams(location.search).has('falha'); },
  abrir: () => emite('abriu'),
  exportar_preferencias: () => true,
  escolher_preferencias: () => {
    lido = arquivo;
    if (!lido) return null;
    return lido.app !== 'meus-buds' ? 'invalido' : lido.origem === 'android' ? 'curvas' : 'tudo';
  },
  importar_preferencias: () => {
    if (!lido) return;
    if (lido.origem !== 'android') Object.assign(visao.config, lido.preferencias);
    visao.config.eq_salvos = [...visao.config.eq_salvos.filter(s => lido.curvas.every(c => c.nome !== s.nome)), ...lido.curvas];
    lido = null; muda();
  },
  descartar_preferencias: () => { lido = null; },
};
export const chama = async (nome, d) => structuredClone(await FUNCOES[nome]?.(d));

window.buds = {
  fone: p => { Object.assign(visao.fone, p); muda(); },
  visao: p => { Object.assign(visao, p); muda(); },
  ia: p => { Object.assign(visao.ia, p); muda(); },
  config: p => { Object.assign(visao.config, p); muda(); },
  lugar: () => structuredClone(visao),
  curva: c => { curva = c; emite('curva'); },
  arquivo: a => { arquivo = a; },
  saude: r => { saude = r; emite('historico', FUNCOES.historico()); },
  cartao: c => { cartao = c; emite('cartao', c); },
};
