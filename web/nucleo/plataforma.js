import { $ } from './dom.js';
import { instala, instalado, ouveInstalacao, podeInstalar } from '../motor/instala.js';
import { DAQUI } from '../telas/daqui.js';
import { ligaPreferencias, PREFERENCIAS } from '../telas/preferencias.js';
import { tr } from './idioma.js';

const BAIXAR = 'https://github.com/mathjonatha/meus-buds/releases/latest/download/';
export const WEB = true;
export const FORA_DAS_ACOES = ['microfone', 'tocar', 'proxima', 'anterior', 'bloquear', 'janela', ...('documentPictureInPicture' in window ? [] : ['painel'])];
export const LISTAS_PROPRIAS = {};
export const NOTA_DOS_ATALHOS = tr('Funcionam enquanto esta página ou a janela flutuante estiver em uso.');
export const PADRAO_DO_MICROFONE = tr('Padrão do sistema');

export const SITUACOES_PROPRIAS = { nao_pareado: tr('Sem fones'), ocupado: tr('Em uso por outro programa'), sem_suporte: tr('Navegador sem suporte'), outra_aba: tr('Aberto em outra aba') };
const DEMO = ['demonstracao', tr('Conhecer sem os fones')];
export const AUSENTE_PROPRIO = {
  nao_pareado: [tr('Conecte seus fones'), tr('Pareie os Buds4 Pro no Bluetooth do computador, uma vez. Depois escolha os fones na lista do navegador.'), [['conectar', tr('Escolher os fones')], DEMO]],
  desconectado: [tr('Fones desconectados'), tr('Tire-os do estojo perto do computador. A conexão volta sozinha quando o sistema os reconhecer.'), [['conectar', tr('Conectar agora')], DEMO]],
  ocupado: [tr('Outro programa está usando os fones'), tr('Feche o Meus Buds do Windows, o app da Samsung ou outro programa dos fones neste computador.'), [['tentar', tr('Tentar de novo')], DEMO]],
  sem_suporte: [tr('Este navegador não conversa com os fones'), tr('Abra no Chrome ou no Edge em um computador. No celular e no Windows, os aplicativos têm tudo isso e mais.'), [DEMO, [`abrir:${BAIXAR}MeusBuds-instalador.exe`, tr('Baixar para Windows')], [`abrir:${BAIXAR}MeusBuds-android.apk`, tr('Baixar para Android')]]],
  outra_aba: [tr('O Meus Buds já está aberto'), tr('Só uma aba por vez conversa com os fones. Feche a outra e esta assume sozinha.'), []],
};

export const ORDEM_DAS_SECOES = ['aparencia', 'avisos', 'chamadas', 'bateria', 'ferramentas', 'navegador', 'sobre', 'restaurar'];
export const SECOES_PROPRIAS = {
  aparencia: [tr('Aparência'), `<section><h1>${tr('Aparência')}</h1>
    <b4-segmento config="tema" opcoes="temas" titulo="${tr('Tema')}"></b4-segmento>
    <div class="linha"><span class="rotulo">${tr('Cor de destaque')}</span><div class="cores" role="radiogroup" aria-label="${tr('Cor de destaque')}"></div></div>
    <b4-menu config="cor_fone" opcoes="cores_fone" titulo="${tr('Cor do fone')}"></b4-menu></section>`],
  avisos: [tr('Avisos'), `<section><h1>${tr('Avisos')}</h1>
    <b4-chave config="avisos_do_navegador" titulo="${tr('Notificações do navegador')}" descricao="${tr('Funcionam com a página aberta, mesmo em segundo plano')}"></b4-chave>
    <b4-chave config="cartao_ao_conectar" quando="config.avisos_do_navegador" titulo="${tr('Avisar ao conectar')}" descricao="${tr('Mostra a bateria e traz botões para trocar o modo')}"></b4-chave>
    <b4-nivel config="alerta_bateria" quando="config.avisos_do_navegador" min="5" max="50" passo="5" formato="%" titulo="${tr('Avisar bateria em')}"></b4-nivel>
    <b4-chave config="aviso_de_carga" quando="config.avisos_do_navegador" titulo="${tr('Avisar quando terminar de carregar')}" descricao="${tr('Com a tampa aberta ou com um fone em uso. De tampa fechada, os fones desconectam')}"></b4-chave>
    <b4-chave config="icone_bateria" titulo="${tr('Bateria no ícone do aplicativo')}" descricao="${tr('Aparece quando o Meus Buds está instalado pelo navegador')}"></b4-chave></section>`],
  chamadas: [tr('Chamadas e áudio'), `<section><h1>${tr('Chamadas')}</h1>
    <b4-chave campo="propria_voz" titulo="${tr('Ouvir minha voz em chamadas')}"></b4-chave>
    <b4-chave campo="caminho_chamada" titulo="${tr('Passar a chamada para o fone ao colocar')}" descricao="${tr('E de volta ao aparelho ao tirar')}"></b4-chave>
    <b4-chave campo="chamada_nitida" titulo="${tr('Som de chamada mais nítido')}"></b4-chave>
    <section><h1>${tr('Conexão e áudio')}</h1>
    <b4-chave campo="conexao_continua" titulo="${tr('Conexão contínua')}" descricao="${tr('Conecta a outro aparelho sem precisar desconectar deste')}"></b4-chave>
    <b4-chave campo="falar_sem_parar" titulo="${tr('Falar sem interrupção')}" descricao="${tr('Recurso de voz da Samsung. Pode não ter efeito no computador')}"></b4-chave>
    <b4-chave campo="baixa_latencia" titulo="${tr('Baixa latência')}" descricao="${tr('Menos atraso em jogos e vídeos')}"></b4-chave>
    <b4-chave campo="espacial" titulo="${tr('Áudio 360')}" descricao="${tr('Ativa no fone. O efeito completo depende de um aparelho Galaxy')}"></b4-chave></section></section>`],
  navegador: [tr('Navegador'), `<section><h1>${tr('Neste navegador')}</h1>
    <div class="linha"><span class="rotulo">${tr('Instalar como aplicativo')}<small id="r-instalar"></small></span><button class="botao cheio" id="instalar">${tr('Instalar')}</button></div>
    <div class="linha" ${'documentPictureInPicture' in window ? '' : 'hidden'}><span class="rotulo">${tr('Janela flutuante')}<small>${tr('Bateria e modos sempre por cima das outras janelas')}</small></span><button class="botao" id="flutuar">${tr('Abrir')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Esquecer estes fones')}<small>${tr('O navegador deixa de ter acesso a eles até você escolher de novo')}</small></span><button class="botao" id="esquecer-fone">${tr('Esquecer')}</button></div>
    ${PREFERENCIAS}
    <section><h1>${tr('Aplicativos')}</h1><p class="nota">${tr('Som que troca de aparelho ao dar play, perfis por programa e avisos ao abrir o estojo só existem nos aplicativos.')}</p>
    <div class="linha"><span class="rotulo">${tr('Windows 11')}</span><button class="botao" data-baixa="MeusBuds-instalador.exe">${tr('Baixar')}</button></div>
    <div class="linha"><span class="rotulo">${tr('Android 12 ou mais novo')}</span><button class="botao" data-baixa="MeusBuds-android.apk">${tr('Baixar')}</button></div></section></section>`],
};
const age = async a => (await import('./ponte.js')).age(a);
export const LIGA_PROPRIA = {
  chamadas: undefined,
  navegador(el) {
    const b = $('#instalar', el), r = $('#r-instalar', el);
    b.onclick = instala;
    $('#flutuar', el).onclick = () => age('painel');
    ligaPreferencias(el);
    $('#esquecer-fone', el).onclick = () => age('esquecer_fone');
    el.onclick = e => { const x = e.target.dataset.baixa; if (x) open(BAIXAR + x, '_blank', 'noopener'); };
    const solta = ouveInstalacao(() => { b.disabled = !podeInstalar(); r.textContent = instalado() ? tr('Já está aberto como aplicativo') : podeInstalar() ? tr('Janela própria, ícone na área de trabalho e funciona sem internet') : tr('Já instalado, ou use o menu do navegador para instalar'); });
    return () => { solta(); el.onclick = null; };
  },
};
export const AUTOMACAO_PROPRIA = `
<section><h1>${tr('Áudio entre aparelhos')}</h1><b4-rota></b4-rota>
  <p class="nota">${tr('No navegador, o som só vem quando você pede. A troca automática existe nos aplicativos.')}</p></section>
${DAQUI}
<section><b4-perfis></b4-perfis>
  <b4-chave config="perfis_voltam" titulo="${tr('Voltar ao que era ao parar de usar o perfil')}"></b4-chave></section>
<section><h1>${tr('Regras')}</h1>
  <b4-chave campo="pausa_auto" titulo="${tr('Pausar ao tirar um fone')}" descricao="${tr('Feito pelo próprio fone, em qualquer aparelho')}"></b4-chave>
  <b4-chave config="postura" titulo="${tr('Lembrete de postura')}" descricao="${tr('Avisa se a cabeça ficar inclinada por 3 minutos. Usa o sensor de movimento e as notificações')}"></b4-chave>
  <b4-nivel config="postura_graus" quando="config.postura" min="10" max="60" passo="5" formato="°" titulo="${tr('Inclinação para avisar')}"></b4-nivel></section>`;
