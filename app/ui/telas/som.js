import { tr } from '../nucleo/idioma.js';
import { WEB } from '../nucleo/plataforma.js';

export const html = `
<section><b4-equalizador></b4-equalizador>
  <b4-nivel solto campo="balanco" min="0" max="32" formato="lados" titulo="${tr('Balanço')}"></b4-nivel>
  <b4-chave campo="eq_adaptativo" titulo="${tr('Equalizador adaptativo')}" descricao="${tr('Corrige o som conforme o encaixe no seu ouvido')}"></b4-chave></section>
${WEB ? '' : `<section><h1>${tr('Pausar a música')}</h1><b4-pausa opcoes="pausas" aria-label="${tr('Pausar a música')}"></b4-pausa></section>`}
<div class="duas">
  <section><h1>${tr('Ruído')}</h1>
    <b4-segmento campo="modo" opcoes="modos" grande aria-label="${tr('Modo de ruído')}"></b4-segmento>
    <b4-nivel solto campo="nivel_anc" titulo="${tr('Intensidade do ANC')}"></b4-nivel>
    <b4-nivel campo="nivel_adaptativo" titulo="${tr('Resposta adaptativa')}"></b4-nivel>
    <b4-chave campo="volume_adaptativo" titulo="${tr('Volume adaptativo')}" descricao="${tr('Ajusta o volume ao barulho em volta')}"></b4-chave>
    <b4-chave campo="conversa" titulo="${tr('Detectar minha voz')}" descricao="${tr('Abre o som ambiente quando você fala')}"></b4-chave>
    <b4-segmento campo="conversa_tempo" quando="conversa" opcoes="tempos" titulo="${tr('Voltar depois de')}"></b4-segmento>
    <b4-chave campo="sirene" titulo="${tr('Detectar sirenes')}" descricao="${tr('Deixa passar alarmes e sirenes')}"></b4-chave>
    <b4-chave campo="sons_altos" titulo="${tr('Reduzir sons altos')}" descricao="${tr('Protege de barulhos repentinos')}"></b4-chave>
    <b4-chave campo="um_fone" titulo="${tr('Controlar ruído com um fone só')}"></b4-chave>
  </section>
  <section><h1>${tr('Som ambiente')}</h1>
    <b4-nivel solto campo="volume_ambiente" titulo="${tr('Volume do ambiente')}"></b4-nivel>
    <b4-chave campo="amb_extra" titulo="${tr('Volume extra')}" descricao="${tr('Amplifica além do normal')}"></b4-chave>
    <b4-chave campo="amb_ligado" titulo="${tr('Personalizar')}" descricao="${tr('Ajusta cada lado em separado')}"></b4-chave>
    <b4-nivel campo="amb_e" quando="amb_ligado" titulo="${tr('Lado esquerdo')}"></b4-nivel>
    <b4-nivel campo="amb_d" quando="amb_ligado" titulo="${tr('Lado direito')}"></b4-nivel>
    <b4-chave campo="amb_voz" quando="amb_ligado" titulo="${tr('Realçar conversas')}" descricao="${tr('Destaca vozes à sua frente')}"></b4-chave>
    <b4-nivel campo="amb_reducao" quando="amb_ligado&amb_voz" max="14" formato="" titulo="${tr('Reduzir ruído de fundo')}"></b4-nivel>
  </section>
</div>
<section><h1>${tr('Ouvir pelo microfone')}</h1><b4-escuta></b4-escuta></section>`;
