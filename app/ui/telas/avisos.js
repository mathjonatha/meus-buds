import { $ } from '../nucleo/dom.js';
import { atual, ouve } from '../nucleo/loja.js';
import { age, chama } from '../nucleo/ponte.js';
import { tr } from '../nucleo/idioma.js';

export const AVISOS = {
  titulo: tr('Avisos e widgets'), resumo: () => tr('Notificação, cartão e bateria'),
  html: `<section><h2 class="parte">${tr('Mostrar na tela')}</h2>
    <b4-chave config="cartao_ao_conectar" titulo="${tr('Avisar ao conectar')}" descricao="${tr('Mostra os fones e a bateria de cada um e do estojo')}"></b4-chave>
    <b4-menu config="estilo_aviso" opcoes="avisos" titulo="${tr('Tipo de aviso')}"></b4-menu>
    <b4-menu config="posicao_cartao" quando="config.estilo_aviso=cartao" opcoes="posicoes" titulo="${tr('Lugar do cartão')}"></b4-menu>
    <b4-chave config="aviso_de_modo" titulo="${tr('Aviso ao trocar o modo de ruído')}" descricao="${tr('Aparece embaixo por um instante, como o do volume')}"></b4-chave>
    <b4-chave config="aviso_de_microfone" titulo="${tr('Aviso ao silenciar o microfone')}" descricao="${tr('Mostra se você ficou mudo, mesmo com o app fechado na bandeja')}"></b4-chave>
    <b4-chave config="postura" titulo="${tr('Lembrete de postura')}" descricao="${tr('Avisa se a cabeça ficar inclinada por 3 minutos. Usa o sensor de movimento')}"></b4-chave>
    <b4-nivel config="postura_graus" quando="config.postura" min="10" max="60" passo="5" formato="°" titulo="${tr('Inclinação para avisar')}"></b4-nivel></section>
  <section><h2 class="parte">${tr('Fone por perto')}</h2>
    <b4-chave config="proximidade" titulo="${tr('Perceber o fone por perto')}" descricao="${tr('Só ouve o anúncio que o fone já transmite. Nada é enviado')}"></b4-chave>
    <b4-menu config="alcance" quando="config.proximidade" opcoes="alcances" titulo="${tr('Distância')}"></b4-menu>
    <b4-chave config="conectar_sozinho" quando="config.proximidade" titulo="${tr('Conectar sem perguntar')}"></b4-chave>
    <b4-chave config="avisar_no_celular" quando="config.proximidade" titulo="${tr('Oferecer também quando estiver em uso no celular')}"></b4-chave></section>
  <section><h2 class="parte">${tr('Bateria')}</h2>
    <b4-nivel solto config="alerta_bateria" min="5" max="50" passo="5" formato="%" titulo="${tr('Avisar bateria em')}"></b4-nivel>
    <b4-chave config="aviso_de_carga" titulo="${tr('Avisar quando terminar de carregar')}" descricao="${tr('Com a tampa aberta ou com um fone em uso. De tampa fechada, os fones desconectam')}"></b4-chave>
    <b4-chave config="bandeja_bateria" titulo="${tr('Bateria no ícone da bandeja')}" descricao="${tr('Mostra a porcentagem do fone com menos carga')}"></b4-chave></section>
  <section><h2 class="parte">${tr('Integração com o Windows')}</h2>
    <b4-chave config="botoes_na_miniatura" titulo="${tr('Botões na miniatura da barra de tarefas')}" descricao="${tr('Anterior, tocar, próxima e modo, com a janela do app aberta')}"></b4-chave>
    <b4-chave config="paleta" titulo="${tr('Comandos na Paleta do PowerToys')}" descricao="${tr('Modos, perfis e música pela busca da Paleta de Comandos')}"></b4-chave>
    <b4-chave config="widget" titulo="${tr('Cartão no painel de Widgets')}" descricao="${tr('Bateria e modos. Adicione pelo + do painel')}"></b4-chave>
    <div class="linha" id="desenvolvedor" hidden><span class="rotulo">${tr('O cartão precisa do Modo de desenvolvedor')}<small>${tr('Regra do Windows para cartões de fora da Microsoft Store. Com ele ligado, o Windows aceita instalar programas sem verificação. Depois de ligar, reinicie o computador')}</small></span><button class="botao" id="abrir-desenvolvedor">${tr('Abrir configurações')}</button></div>
    <div class="linha" id="pacote" hidden><span class="rotulo">${tr('Falta instalar a parte da Paleta e dos Widgets')}<small id="r-pacote">${tr('Só uma vez. O Windows pede permissão de administrador')}</small></span><button class="botao cheio" id="instalar">${tr('Instalar')}</button></div></section>`,
  liga(el) {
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
};
