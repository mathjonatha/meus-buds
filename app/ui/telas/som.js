export const html = `
<section><b4-equalizador></b4-equalizador>
  <b4-nivel solto campo="balanco" min="0" max="32" formato="lados" titulo="Balanço"></b4-nivel>
  <b4-chave campo="eq_adaptativo" titulo="Equalizador adaptativo" descricao="Corrige o som conforme o encaixe no seu ouvido"></b4-chave></section>
<div class="duas">
  <section><h1>Ruído</h1>
    <b4-segmento campo="modo" opcoes="modos" grande aria-label="Modo de ruído"></b4-segmento>
    <b4-nivel solto campo="nivel_anc" titulo="Intensidade do ANC"></b4-nivel>
    <b4-nivel campo="nivel_adaptativo" titulo="Resposta adaptativa"></b4-nivel>
    <b4-chave campo="volume_adaptativo" titulo="Volume adaptativo" descricao="Ajusta o volume ao barulho em volta"></b4-chave>
    <b4-chave campo="conversa" titulo="Detectar minha voz" descricao="Abre o som ambiente quando você fala"></b4-chave>
    <b4-segmento campo="conversa_tempo" quando="conversa" opcoes="tempos" titulo="Voltar depois de"></b4-segmento>
    <b4-chave campo="sirene" titulo="Detectar sirenes" descricao="Deixa passar alarmes e sirenes"></b4-chave>
    <b4-chave campo="sons_altos" titulo="Reduzir sons altos" descricao="Protege de barulhos repentinos"></b4-chave>
    <b4-chave campo="um_fone" titulo="Controlar ruído com um fone só"></b4-chave>
  </section>
  <section><h1>Som ambiente</h1>
    <b4-nivel solto campo="volume_ambiente" titulo="Volume do ambiente"></b4-nivel>
    <b4-chave campo="amb_extra" titulo="Volume extra" descricao="Amplifica além do normal"></b4-chave>
    <b4-chave campo="amb_ligado" titulo="Personalizar" descricao="Ajusta cada lado em separado"></b4-chave>
    <b4-nivel campo="amb_e" quando="amb_ligado" titulo="Lado esquerdo"></b4-nivel>
    <b4-nivel campo="amb_d" quando="amb_ligado" titulo="Lado direito"></b4-nivel>
    <b4-chave campo="amb_voz" quando="amb_ligado" titulo="Realçar conversas" descricao="Destaca vozes à sua frente"></b4-chave>
    <b4-nivel campo="amb_reducao" quando="amb_ligado&amb_voz" max="14" formato="" titulo="Reduzir ruído de fundo"></b4-nivel>
  </section>
</div>
<section><h1>Ouvir pelo microfone</h1><b4-escuta></b4-escuta></section>`;
