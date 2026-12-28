import { ligaAtalhos } from './atalhos.js';
import * as avisos from './avisos.js';
import { Cabeca } from './cabeca.js';
import { Carga } from './carga.js';
import { Conexao } from './conexao.js';
import { Ambiente } from './ambiente.js';
import { config, GERADOS, junta } from './config.js';
import { Envio } from './envio.js';
import { Estojo, noEstojo } from './estojo.js';
import { grava, le } from './guarda.js';
import { anota } from './historico.js';
import { comando, pede } from './nucleo.js';
import { Ouvir } from './ouvir.js';
import { Perfis } from './perfis.js';
import { emite, erro } from './sinais.js';
import { agora, cada } from './tempo.js';
import { VERSAO } from './versao.js';
import { tr } from '../nucleo/idioma.js';

let fone = pede('estado'), original = le('original'), buscando = false, bandasEm = 0, abertoEm = 0, avisouBateria = false, pintando = false;
const noOuvido = f => (f.lugar_e === 'no_ouvido') + (f.lugar_d === 'no_ouvido');
const valor = chave => fone.ajustes[chave] ?? null;
const igual = (a, b) => JSON.stringify(a) === JSON.stringify(b);

export const visao = () => ({
  situacao: conexao.situacao, nome: 'Galaxy Buds4 Pro', fone, perto: null, chamando: conexao.situacao === 'conectando', perfil: perfis.ativo, perfil_fixo: Boolean(perfis.ativo),
  tocando: null, microfone_mudo: null, buscando, ouvindo: ouvir.ativa, troca_ocupada: false, tem_original: Boolean(original), versao: VERSAO, atualizacao: { fase: 'parada' }, config, ambiente: ambiente.situacao,
});
function mudou() {
  if (pintando) return;
  pintando = true;
  queueMicrotask(() => { pintando = false; avisos.icone(fone); emite('visao', visao()); });
}
const envia = c => envio.poe(c);
const manda = (nome, ...dados) => envia(comando(nome, ...dados));

const envio = new Envio({
  escreve: q => conexao.escreve(q),
  enviado: p => emite('enviado', { chave: p.chave }),
  venceu: p => { fone = pede('repoe', { chave: p.chave, valor: p.antes }); mudou(); erro(p.chave, tr('O fone não respondeu. O ajuste voltou ao que era.')); },
});
const perfis = new Perfis(valor, (k, v) => ajusta(k, v));
const ouvir = new Ouvir(() => mudou());
const ambiente = new Ambiente({ config, gerados: GERADOS, mudou: () => mudou(), falhou: () => erro('ambiente', tr('Não consegui baixar o som. Confira a internet e tente de novo.')) });
const estojo = new Estojo();
const carga = new Carga();
const cabeca = new Cabeca({ envia, age: a => age(a), aviso: avisos.postura, mudou });
const conexao = new Conexao({
  mudou, chegou: b => pede('recebe', { bytes: [...b] }).forEach(recebe),
  abriu: () => { abertoEm = agora(); },
  saiu: () => ambiente.perdeuOFone(),
  caiu: () => { if (conexao.longe) ambiente.perdeuOFone(); fone = pede('caiu'); envio.limpa(); cabeca.desligou(); perfis.desligou(); carga.desligou(); ouvir.desliga(); buscando = avisouBateria = false; mudou(); },
});

function guardaOriginal() {
  if (original || !fone.sincronizado || envio.ocupado) return;
  original = structuredClone(fone.ajustes);
  grava('original', original);
}
export function ajusta(chave, v) {
  if (!fone.sincronizado) return erro(chave, tr('O fone não está conectado.'));
  guardaOriginal();
  const antes = valor(chave);
  let r;
  try { r = pede('ajusta', { chave, valor: v }); } catch (e) { return erro(chave, tr(e.message)); }
  fone = r.estado;
  r.comandos.forEach(envia);
  const u = r.comandos.at(-1);
  if (u) envio.aguarda(chave, u, antes, valor(chave));
  emite('enviando', { chave });
  mudou();
}
export function usuario(chave, v) { perfis.usuarioMudou(chave); ajusta(chave, v); }

function primeira() {
  ['identifica', 'ler_eq', 'multiponto', 'diagnostico', 'estojo', 'serie', 'ciclos'].forEach(c => manda(c));
  bandasEm = agora();
  avisos.conectado(fone);
  ambiente.voltouOFone();
}
function reaplica() {
  if (fone.ajustes.eq !== 7 || !fone.ajustes.eq_bandas || agora() - bandasEm < 700) return;
  bandasEm = agora();
  pede('ajusta', { chave: 'eq_bandas', valor: fone.ajustes.eq_bandas }).comandos.forEach(envia);
}
function confereBateria() {
  const soltos = [[fone.bateria_e, fone.carregando_e, fone.lugar_e], [fone.bateria_d, fone.carregando_d, fone.lugar_d]].filter(([b, c, l]) => b != null && !c && !noEstojo(l)).map(([b]) => b);
  if (!soltos.length) return;
  const menor = Math.min(...soltos);
  if (menor <= config.alerta_bateria && !avisouBateria) { avisouBateria = true; avisos.bateriaBaixa(fone); } else if (menor > config.alerta_bateria + 5) avisouBateria = false;
}
function recebe(n) {
  if (n.tipo === 'cabeca') return cabeca.moveu(n.q);
  const antes = fone;
  fone = n.estado;
  if (n.tipo === 'completo' && !antes.sincronizado) primeira();
  if (n.tipo === 'bandas') guardaOriginal();
  if (n.tipo === 'modo') reaplica();
  if (n.tipo === 'busca_parou') buscando = false;
  if (n.tipo === 'encaixe') { manda('encaixe', false); emite('encaixe', { e: n.e, d: n.d }); }
  if (n.tipo === 'autoteste') emite('autoteste', { erros: n.erros });
  if (n.tipo === 'acao') age(n.lado === 'e' ? config.segurar_e : config.segurar_d);
  if (n.tipo === 'bixby') age(config.bixby_acao);
  if (n.tipo === 'quente') emite('aviso', { texto: tr('O fone está quente. Tire-o do ouvido por alguns minutos.') });
  if (n.tipo === 'confirmado') {
    const p = envio.confirma(n.id);
    if (p && igual(valor(p.chave), p.posto)) emite('confirmado', { chave: p.chave });
    else if (p) erro(p.chave, p.chave === 'modo' && noOuvido(fone) === 1 ? tr('Com um fone só, este modo não liga. Coloque o outro, ou ligue “Controlar ruído com um fone só” em Som.') : p.chave === 'modo' ? tr('O controle de ruído só liga com os fones no ouvido.') : tr('O fone não aceitou este ajuste agora.'));
    if (n.id === 0x78 && antes.ajustes.modo !== fone.ajustes.modo) reaplica();
  }
  if (antes.bateria_e !== fone.bateria_e || antes.bateria_d !== fone.bateria_d) confereBateria();
  if (estojo.confere(fone, config.alerta_bateria)) avisos.estojoBaixo();
  const cheios = carga.confere(fone);
  if (cheios && config.aviso_de_carga) avisos.carregado(...cheios);
  if (antes.multiponto?.aqui && fone.multiponto && !fone.multiponto.aqui) ouvir.desliga();
  mudou();
}

function busca(lado) {
  if (!fone.sincronizado) return erro('busca', tr('O fone não está conectado.'));
  if (noOuvido(fone) || [fone.lugar_e, fone.lugar_d].includes('desconhecido')) return erro('busca', tr('Tire os fones do ouvido antes de tocar.'));
  manda('busca'); manda('mudo', lado === 'd', lado === 'e');
  buscando = true; mudou();
}
function paraBusca() { manda('para_busca'); buscando = false; mudou(); }

async function ouve(quer) {
  if (quer && !fone.sincronizado) return erro('ouvir', tr('O fone não está conectado.'));
  try { if (quer) await ouvir.liga(); else ouvir.desliga(); } catch (e) { erro('ouvir', e.message); }
  mudou();
}
const inverte = chave => { if (typeof valor(chave) === 'boolean') usuario(chave, !valor(chave)); };
const ACOES = {
  nada() {},
  ruido: () => usuario('modo', (fone.ajustes.modo + 1) % 4),
  modo: n => usuario('modo', +n),
  conversa: () => inverte('conversa'),
  eq: () => usuario('eq', [0, 1, 2, 3, 4, 5].find(n => n > fone.ajustes.eq) ?? 0),
  mistura: nome => { const m = config.ambiente_perfis.find(p => p.nome === nome); if (!m) return erro('ambiente', tr('Não encontrei esse perfil de som.')); configura({ ambiente_sons: m.sons }); if (!ambiente.situacao.ligado) ambiente.liga(fone.sincronizado); },
  ambiente: q => { if (q ? q === 'sim' : !ambiente.situacao.ligado) ambiente.liga(fone.sincronizado); else ambiente.desliga(); },
  ouvir: q => ouve(q ? q === 'sim' : !ouvir.ativa && !ouvir.abrindo),
  trazer: () => fone.sincronizado ? manda('traz_audio') : conexao.pede(),
  conectar: () => conexao.pede(), tentar: () => conexao.pede(), desconectar: () => conexao.solta(),
  esquecer_fone: () => conexao.esquece(),
  pareamento: () => manda('pareamento'),
  buscar: busca, parar_busca: paraBusca,
  encaixe: () => manda('encaixe', true), parar_encaixe: () => manda('encaixe', false),
  autoteste: () => manda('autoteste'),
  informacoes: () => { if (fone.sincronizado) ['sku', 'serie', 'estojo', 'ciclos', 'tipo_bateria', 'diagnostico'].forEach(c => manda(c)); },
  testar_cabeca: () => cabeca.testa(),
  ensinar: q => cabeca.ensina(q === 'sim', noOuvido(fone) > 0),
  esquecer_movimentos: () => { junta({ eixo_sim: null, eixo_nao: null }); cabeca.prepara(); mudou(); },
  centralizar: () => cabeca.centraliza(),
  perfil: nome => { if (!fone.sincronizado) return erro('perfil', tr('O fone não está conectado.')); perfis.troca(nome || null); mudou(); },
  abrir: alvo => { if (alvo.startsWith('https://')) open(alvo, '_blank', 'noopener'); },
  painel: async () => { const { alterna } = await import('./flutuante.js'); alterna(age); },
  janela: () => window.focus(),
};
export function age(acao) {
  const [nome, ...resto] = acao.split(':'), f = ACOES[nome];
  if (!f) return erro('acao', tr('Esta ação não existe na versão do navegador.'));
  return f(resto.join(':'));
}
function aplicaDaqui() {
  for (const [chave, v] of [['modo', config.daqui_modo], ['eq', config.daqui_eq]]) {
    const cabe = v === null || chave !== 'modo' || pede('aceita_modo', { modo: v });
    if (v !== null && !perfis.segura(chave, v) && cabe && valor(chave) !== v) ajusta(chave, v);
  }
}
export function configura(partes, importada, passando) {
  const mic = config.escuta_microfone;
  try { junta(partes, passando); } catch (e) { return erro('config', e.message); }
  if (!importada && config.daqui_ligado && fone.sincronizado && fone.multiponto?.aqui !== false && Object.keys(partes).some(k => k.startsWith('daqui_'))) aplicaDaqui();
  ambiente.configurou(partes);
  if ('escuta_volume' in partes) ouvir.volume();
  if (ouvir.ativa && mic !== config.escuta_microfone) { ouvir.desliga(); ouve(true); }
  mudou();
}
export function desfazTudo() {
  if (!fone.sincronizado) return erro('desfazer', tr('O fone não está conectado.'));
  if (!original) return erro('desfazer', tr('Ainda não há uma configuração original guardada.'));
  perfis.desligou();
  const r = pede('desfaz', { original });
  fone = r.estado;
  r.comandos.forEach(envia);
  emite('aviso', { texto: tr('Configuração original enviada ao fone.') });
  mudou();
}
export function fabrica(texto) {
  if (!fone.sincronizado) return erro('fabrica', tr('O fone não está conectado.'));
  if (noOuvido(fone)) return erro('fabrica', tr('Tire os fones do ouvido antes de restaurar.'));
  let c;
  try { c = comando('fabrica', texto); } catch (e) { return erro('fabrica', tr(e.message)); }
  envio.limpa(); envia(c);
  emite('aviso', { texto: tr('Restauração enviada. O fone vai desconectar; pareie de novo nas configurações do sistema.') });
}

const abas = new BroadcastChannel('meus-buds'), PEDIDO_VALE = 15_000;
let pedido = null;
function guardaPedido(acao) {
  if (!/^modo:[0-3]$/.test(acao ?? '')) return;
  pedido = { acao, ate: agora() + PEDIDO_VALE };
  if (fone.sincronizado) atendePedido();
}
function atendePedido() {
  if (!pedido) return;
  const { acao, ate } = pedido;
  if (conexao.situacao === 'outra_aba') { pedido = null; return abas.postMessage({ acao }); }
  if (!(fone.sincronizado && original) && agora() < ate) return;
  pedido = null;
  if (fone.sincronizado) age(acao); else erro('modo', tr('O fone não está conectado.'));
}

cada(1000, () => {
  if (pede('som_chegou', { t: agora() / 1000 }) && config.daqui_ligado) aplicaDaqui();
  cabeca.tique(fone, noOuvido(fone) > 0);
  if (buscando && noOuvido(fone)) { paraBusca(); erro('busca', tr('Um fone voltou ao ouvido. O som foi interrompido.')); }
  if (abertoEm && agora() - abertoEm > 8000) guardaOriginal();
  atendePedido();
  anota(fone);
});
ligaAtalhos(age);
navigator.serviceWorker?.addEventListener('message', e => { if (conexao.situacao !== 'outra_aba') guardaPedido(e.data?.acao); });
abas.onmessage = e => { if (conexao.situacao !== 'outra_aba') guardaPedido(e.data?.acao); };
window.launchQueue?.setConsumer(p => { if (p.targetURL) guardaPedido(new URL(p.targetURL).searchParams.get('acao')); });
const endereco = new URL(location.href), doEndereco = endereco.searchParams.get('acao');
if (doEndereco) {
  endereco.searchParams.delete('acao');
  history.replaceState(history.state, '', endereco);
  guardaPedido(doEndereco);
}
conexao.comeca();
