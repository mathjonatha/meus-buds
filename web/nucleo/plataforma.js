import { $ } from './dom.js';
import { instala, instalado, ouveInstalacao, podeInstalar } from '../motor/instala.js';

const BAIXAR = 'https://github.com/mathjonatha/meus-buds/releases/latest/download/';
export const WEB = true;
export const FORA_DAS_ACOES = ['microfone', 'tocar', 'proxima', 'anterior', 'bloquear', 'janela', ...('documentPictureInPicture' in window ? [] : ['painel'])];
export const LISTAS_PROPRIAS = {};
export const NOTA_DOS_ATALHOS = 'Funcionam enquanto esta página ou a janela flutuante estiver em uso.';
export const PADRAO_DO_MICROFONE = 'Padrão do sistema';

export const SITUACOES_PROPRIAS = { nao_pareado: 'Sem fones', ocupado: 'Em uso por outro programa', sem_suporte: 'Navegador sem suporte', outra_aba: 'Aberto em outra aba' };
const DEMO = ['demonstracao', 'Conhecer sem os fones'];
export const AUSENTE_PROPRIO = {
  nao_pareado: ['Conecte seus fones', 'Pareie os Buds4 Pro no Bluetooth do computador, uma vez. Depois escolha os fones na lista do navegador.', [['conectar', 'Escolher os fones'], DEMO]],
  desconectado: ['Fones desconectados', 'Tire-os do estojo perto do computador. A conexão volta sozinha quando o sistema os reconhecer.', [['conectar', 'Conectar agora'], DEMO]],
  ocupado: ['Outro programa está usando os fones', 'Feche o Meus Buds do Windows, o app da Samsung ou outro programa dos fones neste computador.', [['tentar', 'Tentar de novo'], DEMO]],
  sem_suporte: ['Este navegador não conversa com os fones', 'Abra no Chrome ou no Edge em um computador. No celular e no Windows, os aplicativos têm tudo isso e mais.', [DEMO, [`abrir:${BAIXAR}MeusBuds-instalador.exe`, 'Baixar para Windows'], [`abrir:${BAIXAR}MeusBuds-android.apk`, 'Baixar para Android']]],
  outra_aba: ['O Meus Buds já está aberto', 'Só uma aba por vez conversa com os fones. Feche a outra e esta assume sozinha.', []],
};

export const ORDEM_DAS_SECOES = ['aparencia', 'avisos', 'chamadas', 'bateria', 'ferramentas', 'navegador', 'sobre', 'restaurar'];
export const SECOES_PROPRIAS = {
  aparencia: ['Aparência', `<section><h1>Aparência</h1>
    <b4-segmento config="tema" opcoes="temas" titulo="Tema"></b4-segmento>
    <div class="linha"><span class="rotulo">Cor de destaque</span><div class="cores" role="radiogroup" aria-label="Cor de destaque"></div></div>
    <b4-menu config="cor_fone" opcoes="cores_fone" titulo="Cor do fone"></b4-menu></section>`],
  avisos: ['Avisos', `<section><h1>Avisos</h1>
    <b4-chave config="avisos_do_navegador" titulo="Notificações do navegador" descricao="Funcionam com a página aberta, mesmo em segundo plano"></b4-chave>
    <b4-chave config="cartao_ao_conectar" quando="config.avisos_do_navegador" titulo="Avisar ao conectar" descricao="Mostra a bateria e traz botões para trocar o modo"></b4-chave>
    <b4-nivel config="alerta_bateria" quando="config.avisos_do_navegador" min="5" max="50" passo="5" formato="%" titulo="Avisar bateria em"></b4-nivel>
    <b4-chave config="icone_bateria" titulo="Bateria no ícone do aplicativo" descricao="Aparece quando o Meus Buds está instalado pelo navegador"></b4-chave></section>`],
  chamadas: ['Chamadas e áudio', `<section><h1>Chamadas</h1>
    <b4-chave campo="propria_voz" titulo="Ouvir minha voz em chamadas"></b4-chave>
    <b4-chave campo="caminho_chamada" titulo="Passar a chamada para o fone ao colocar" descricao="E de volta ao aparelho ao tirar"></b4-chave>
    <b4-chave campo="chamada_nitida" titulo="Som de chamada mais nítido"></b4-chave>
    <section><h1>Conexão e áudio</h1>
    <b4-chave campo="conexao_continua" titulo="Conexão contínua" descricao="Conecta a outro aparelho sem precisar desconectar deste"></b4-chave>
    <b4-chave campo="falar_sem_parar" titulo="Falar sem interrupção" descricao="Recurso de voz da Samsung. Pode não ter efeito no computador"></b4-chave>
    <b4-chave campo="baixa_latencia" titulo="Baixa latência" descricao="Menos atraso em jogos e vídeos"></b4-chave>
    <b4-chave campo="espacial" titulo="Áudio 360" descricao="Ativa no fone. O efeito completo depende de um aparelho Galaxy"></b4-chave></section></section>`],
  navegador: ['Navegador', `<section><h1>Neste navegador</h1>
    <div class="linha"><span class="rotulo">Instalar como aplicativo<small id="r-instalar"></small></span><button class="botao cheio" id="instalar">Instalar</button></div>
    <div class="linha" ${'documentPictureInPicture' in window ? '' : 'hidden'}><span class="rotulo">Janela flutuante<small>Bateria e modos sempre por cima das outras janelas</small></span><button class="botao" id="flutuar">Abrir</button></div>
    <div class="linha"><span class="rotulo">Esquecer estes fones<small>O navegador deixa de ter acesso a eles até você escolher de novo</small></span><button class="botao" id="esquecer-fone">Esquecer</button></div>
    <section><h1>Aplicativos</h1><p class="nota">Som que troca de aparelho ao dar play, perfis por programa e avisos ao abrir o estojo só existem nos aplicativos.</p>
    <div class="linha"><span class="rotulo">Windows 11</span><button class="botao" data-baixa="MeusBuds-instalador.exe">Baixar</button></div>
    <div class="linha"><span class="rotulo">Android 12 ou mais novo</span><button class="botao" data-baixa="MeusBuds-android.apk">Baixar</button></div></section></section>`],
};
const age = async a => (await import('./ponte.js')).age(a);
export const LIGA_PROPRIA = {
  chamadas: undefined,
  navegador(el) {
    const b = $('#instalar', el), r = $('#r-instalar', el);
    b.onclick = instala;
    $('#flutuar', el).onclick = () => age('painel');
    $('#esquecer-fone', el).onclick = () => age('esquecer_fone');
    el.onclick = e => { const x = e.target.dataset.baixa; if (x) open(BAIXAR + x, '_blank', 'noopener'); };
    const solta = ouveInstalacao(() => { b.disabled = !podeInstalar(); r.textContent = instalado() ? 'Já está aberto como aplicativo' : podeInstalar() ? 'Janela própria, ícone na área de trabalho e funciona sem internet' : 'Já instalado, ou use o menu do navegador para instalar'; });
    return () => { solta(); el.onclick = null; };
  },
};
export const AUTOMACAO_PROPRIA = `
<section><h1>Áudio entre aparelhos</h1><b4-rota></b4-rota></section>
<section><b4-perfis></b4-perfis>
  <b4-chave config="perfis_voltam" titulo="Voltar ao que era ao parar de usar o perfil"></b4-chave></section>
<section><h1>Regras</h1>
  <b4-chave campo="pausa_auto" titulo="Pausar ao tirar um fone" descricao="Feito pelo próprio fone, em qualquer aparelho"></b4-chave>
  <b4-chave config="postura" titulo="Lembrete de postura" descricao="Avisa se a cabeça ficar inclinada por 3 minutos. Usa o sensor de movimento e as notificações"></b4-chave>
  <b4-nivel config="postura_graus" quando="config.postura" min="10" max="60" passo="5" formato="°" titulo="Inclinação para avisar"></b4-nivel></section>`;
