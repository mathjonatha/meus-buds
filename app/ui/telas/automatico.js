import { $ } from '../nucleo/dom.js';
import { atual, configura, ouve } from '../nucleo/loja.js';
import { age, chama } from '../nucleo/ponte.js';
import { EQ } from '../nucleo/textos.js';
import { bandasDe } from '../sistema/componentes/equalizador/curva.js';
import { opcoesHtml } from '../sistema/componentes/menu/menu.js';
import { recado } from '../sistema/componentes/recado/recado.js';
import { tr } from '../nucleo/idioma.js';

const FONTES = { arquivo: tr('pelo arquivo'), regra: tr('pelo título'), catalogo: tr('pelo catálogo'), ia: tr('pela IA'), voce: tr('por você'), janela: tr('pela janela em uso') };

export const AUTOMATICO = {
  titulo: tr('Som inteligente'), resumo: v => v.config.auto_conteudo ? tr('Muda com a música') : tr('Pela música, hora e volume'),
  html: `<section>
    <b4-chave config="auto_conteudo" titulo="${tr('Mudar a curva pela música')}" descricao="${tr('Procura título e artista no catálogo da Apple, pela internet. Não precisa de IA')}"></b4-chave>
    <div class="linha" id="tocando"><span class="rotulo"><b></b><small></small></span><select id="tipo" aria-label="${tr('Tipo do que está tocando')}"></select></div>
    <div class="linha" id="guardar"><span class="rotulo">${tr('Usar minha curva de agora para este tipo')}<small>${tr('Ajuste em Equalizador e guarde aqui')}</small></span><button type="button" class="botao" id="guarda">${tr('Guardar')}</button></div>
    <div class="linha" id="linha-reserva"><span class="rotulo">${tr('Curva reserva')}<small>${tr('Usada quando nada é reconhecido')}</small></span><select id="reserva" aria-label="${tr('Curva reserva')}"></select></div>
    <b4-chave config="auto_so_musica" quando="config.auto_conteudo" titulo="${tr('Só mudar com música')}" descricao="${tr('Filme, jogo e podcast usam a curva reserva. Desligado, cada um tem a sua')}"></b4-chave>
    <b4-chave config="auto_janela" quando="config.auto_conteudo" titulo="${tr('Usar o programa em uso')}" descricao="${tr('Reconhece jogos da Steam e de outras lojas, e sites como YouTube e Netflix. O título da janela não sai do computador')}"></b4-chave></section>
  <section><h2 class="parte">${tr('Volume e hora')}</h2>
    <b4-chave config="auto_volume" titulo="${tr('Pelo volume')}" descricao="${tr('Com o volume baixo, reforça graves e agudos')}"></b4-chave>
    <b4-chave config="auto_hora" titulo="${tr('Pela hora')}" descricao="${tr('Som mais suave à noite')}"></b4-chave>
    <b4-menu config="auto_hora_inicio" quando="config.auto_hora" opcoes="horas" titulo="${tr('A noite começa')}"></b4-menu>
    <b4-menu config="auto_hora_fim" quando="config.auto_hora" opcoes="horas" titulo="${tr('A noite termina')}"></b4-menu></section>
  <section><h2 class="parte">${tr('Imitar outro fone')}</h2>
    <div class="linha"><span class="rotulo">${tr('Soar parecido com')}<small>${tr('Aproximação feita com medições públicas de DHRME, no mesmo aparelho em que o Buds4 Pro foi medido')}</small></span><b4-procura id="estilo" titulo="${tr('Soar parecido com')}" dica="${tr('Procurar fone')}"></b4-procura></div></section>
  <p class="nota">${tr('Perfis e chamadas valem mais. Se você mudar o equalizador à mão, ele fica até o tipo de som mudar.')}</p>`,
  liga(el) {
    const tipo = $('#tipo', el), reserva = $('#reserva', el), estilo = $('#estilo', el);
    let cat = null, opcoes = '', solta = () => {};
    const mostra = v => {
      const c = v.config, t = v.tocando, a = v.ia.conteudo, jogo = v.ia.em_uso.jogo, conhece = a && cat.categorias.some(x => x.id === a.categoria);
      $('#tocando', el).hidden = $('#linha-reserva', el).hidden = !c.auto_conteudo;
      $('#tocando b', el).textContent = jogo ? tr('Jogando') : t?.tocando ? t.titulo : tr('Nada tocando agora');
      $('#tocando small', el).textContent = jogo ? v.ia.em_uso.programa.replace(/\.exe$/, '') : !t?.tocando ? tr('Dê play em algo para ver o tipo reconhecido') : conhece ? [a.genero, FONTES[a.fonte]].filter(Boolean).join(' · ') : a ? tr('Não reconheci. Escolha o tipo ao lado') : tr('Reconhecendo…');
      tipo.hidden = jogo || !t?.tocando;
      if (!tipo.matches(':open')) tipo.value = conhece ? a.categoria : 'outro';
      $('#guardar', el).hidden = !c.auto_conteudo || jogo || !conhece || !t?.tocando || !v.fone.sincronizado;
      const lista = opcoesHtml([['', tr('A que eu estiver usando')], ...EQ.filter(([n]) => n !== 7).map(([n, x]) => [`eq:${n}`, x]), ...c.eq_salvos.map(s => [`curva:${s.nome}`, s.nome])]);
      if (lista !== opcoes) { opcoes = lista; reserva.innerHTML = lista; }
      if (!reserva.matches(':open')) { reserva.value = c.auto_reserva; if (reserva.selectedIndex < 0) reserva.selectedIndex = 0; }
      estilo.valor = v.ia.estilo ?? '';
      estilo.disabled = !v.fone.sincronizado;
    };
    chama('ia_catalogo').then(c => {
      if (!el.isConnected) return;
      cat = c;
      tipo.innerHTML = opcoesHtml([...c.categorias.map(x => [x.id, x.nome]), ['outro', tr('Outro')]]);
      estilo.opcoes = [['', tr('Meu fone, sem imitar')], ...c.estilos.map(x => [x.id, x.nome])];
      solta = ouve(mostra);
    });
    tipo.onchange = () => age('classificar:' + tipo.value);
    estilo.onchange = () => age('estilo:' + estilo.valor);
    reserva.onchange = () => configura({ auto_reserva: reserva.value });
    $('#guarda', el).onclick = () => {
      const v = atual();
      configura({ auto_tabela: { ...v.config.auto_tabela, [v.ia.conteudo.categoria]: bandasDe(v.fone.ajustes) } });
      recado(tr('Curva guardada para este tipo'));
    };
    return () => solta();
  },
};
