import { DONOS, EQ, MODOS, nomeDe } from '../nucleo/textos.js';
import { chama } from '../nucleo/ponte.js';
import { $ } from '../nucleo/dom.js';
import { WEB } from '../nucleo/plataforma.js';
import { tr } from '../nucleo/idioma.js';
import { PAUSA, PERFIS, TROCA } from './automacao.js';
import { abaDePaginas, junta } from './paginas.js';

const AUTO = WEB ? {} : { automatico: (await import('./automatico.js')).AUTOMATICO };

const nomeDaCurva = v => DONOS[v.ia?.curva] ?? nomeDe(EQ, v.fone.ajustes.eq);
const pronto = (v, texto) => v.fone.sincronizado && texto;

const equalizador = {
  titulo: tr('Equalizador'), resumo: v => junta(pronto(v, nomeDaCurva(v)), tr('Curvas e balanço')),
  html: `<section><b4-equalizador></b4-equalizador>
    <b4-nivel solto campo="balanco" min="0" max="32" formato="lados" titulo="${tr('Balanço')}"></b4-nivel>
    <b4-chave campo="eq_adaptativo" titulo="${tr('Equalizador adaptativo')}" descricao="${tr('Corrige o som conforme o encaixe no seu ouvido')}"></b4-chave></section>`,
};
const ruido = {
  titulo: tr('Ruído e som ambiente'), resumo: v => junta(pronto(v, nomeDe(MODOS, v.fone.ajustes.modo)), tr('Voz, sirenes e sons altos')),
  html: `<section>
    <b4-segmento campo="modo" opcoes="modos" grande aria-label="${tr('Modo de ruído')}"></b4-segmento>
    <b4-nivel solto campo="nivel_anc" titulo="${tr('Intensidade do ANC')}"></b4-nivel>
    <b4-nivel campo="nivel_adaptativo" titulo="${tr('Resposta adaptativa')}"></b4-nivel>
    <b4-chave campo="volume_adaptativo" titulo="${tr('Volume adaptativo')}" descricao="${tr('Ajusta o volume ao barulho em volta')}"></b4-chave>
    <b4-chave campo="sons_altos" titulo="${tr('Reduzir sons altos')}" descricao="${tr('Protege de barulhos repentinos')}"></b4-chave>
    <b4-chave campo="um_fone" titulo="${tr('Controlar ruído com um fone só')}"></b4-chave></section>
  <section><h2 class="parte">${tr('Som ambiente')}</h2>
    <b4-nivel solto campo="volume_ambiente" titulo="${tr('Volume do ambiente')}"></b4-nivel>
    <b4-chave campo="amb_extra" titulo="${tr('Volume extra')}" descricao="${tr('Amplifica além do normal')}"></b4-chave>
    <b4-chave campo="amb_ligado" titulo="${tr('Personalizar')}" descricao="${tr('Ajusta cada lado em separado')}"></b4-chave>
    <b4-nivel campo="amb_e" quando="amb_ligado" titulo="${tr('Lado esquerdo')}"></b4-nivel>
    <b4-nivel campo="amb_d" quando="amb_ligado" titulo="${tr('Lado direito')}"></b4-nivel>
    <b4-chave campo="amb_voz" quando="amb_ligado" titulo="${tr('Realçar conversas')}" descricao="${tr('Destaca vozes à sua frente')}"></b4-chave>
    <b4-nivel campo="amb_reducao" quando="amb_ligado&amb_voz" max="14" formato="" titulo="${tr('Reduzir ruído de fundo')}"></b4-nivel></section>
  <section><h2 class="parte">${tr('Ouvir o que importa')}</h2>
    <b4-chave campo="conversa" titulo="${tr('Detectar minha voz')}" descricao="${tr('Abre o som ambiente quando você fala')}"></b4-chave>
    <b4-menu campo="conversa_tempo" quando="conversa" opcoes="tempos" titulo="${tr('Voltar depois de')}"></b4-menu>
    <b4-chave campo="sirene" titulo="${tr('Detectar sirenes')}" descricao="${tr('Deixa passar alarmes e sirenes')}"></b4-chave></section>`,
};
const chamadas = {
  titulo: tr('Chamadas e vídeos'), resumo: () => tr('Minha voz e baixa latência'),
  html: `<section>
    <b4-chave campo="propria_voz" titulo="${tr('Ouvir minha voz em chamadas')}"></b4-chave>
    <b4-chave campo="caminho_chamada" titulo="${tr('Passar a chamada para o fone ao colocar')}" descricao="${WEB ? tr('E de volta ao aparelho ao tirar') : tr('E de volta ao celular ao tirar')}"></b4-chave>
    <b4-chave campo="chamada_nitida" titulo="${tr('Som de chamada mais nítido')}"></b4-chave></section>
  <section><h2 class="parte">${tr('Jogos e vídeos')}</h2>
    <b4-chave campo="baixa_latencia" titulo="${tr('Baixa latência')}" descricao="${tr('Menos atraso em jogos e vídeos')}"></b4-chave>
    <b4-chave campo="espacial" titulo="${tr('Áudio 360')}" descricao="${tr('Ativa no fone. O efeito completo depende de um aparelho Galaxy')}"></b4-chave>
    ${WEB ? '' : `<label class="linha"><span class="rotulo">${tr('Forçar codec SBC no Windows')}<small>${tr('Menos atraso, um pouco menos de qualidade. Vale para todos os fones deste computador e pede permissão de administrador')}</small></span><input type="checkbox" role="switch" class="chave" id="sbc"></label>`}</section>`,
  liga(el) {
    const s = $('#sbc', el);
    if (!s) return;
    chama('sbc').then(x => { s.checked = x; });
    s.onchange = async () => { s.disabled = true; if (!await chama('definir_sbc', { ligado: s.checked })) s.checked = !s.checked; s.disabled = false; };
  },
};
const escuta = {
  titulo: tr('Ouvir pelo microfone'), resumo: v => v.ouvindo ? tr('Ligado') : tr('Ouça de longe o que o computador capta'),
  html: '<section><b4-escuta></b4-escuta></section>',
};

export const { classe, html, liga } = abaDePaginas(tr('Som'), [
  [tr('Ouvir'), ['equalizador', ...Object.keys(AUTO), 'ruido', 'chamadas', 'escuta']],
  [tr('Automação'), WEB ? ['troca', 'perfis'] : ['troca', 'perfis', 'pausa']],
], { equalizador, ...AUTO, ruido, chamadas, escuta, troca: TROCA, perfis: PERFIS, pausa: PAUSA });
