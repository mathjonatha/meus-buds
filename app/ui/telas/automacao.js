import { WEB } from '../nucleo/plataforma.js';
import { nomeDoPerfil } from '../nucleo/textos.js';
import { horaDaPausa } from '../sistema/componentes/pausa/pausa.js';
import { DAQUI } from './daqui.js';
import { ECONOMIA, ligaEconomia } from './economia.js';
import { tr } from '../nucleo/idioma.js';

const PAUSA_DO_FONE = `<b4-chave campo="pausa_auto" titulo="${tr('Pausar ao tirar um fone')}" descricao="${tr('Feito pelo próprio fone, em qualquer aparelho')}"></b4-chave>`;
const CONTINUA = `<b4-chave campo="conexao_continua" titulo="${tr('Conexão contínua')}" descricao="${tr('Conecta a outro aparelho sem precisar desconectar deste')}"></b4-chave>`;

export const TROCA = {
  titulo: tr('Troca entre aparelhos'), resumo: v => !WEB && v.config.troca_automatica ? tr('Automática') : tr('Só pelo botão'),
  html: (WEB ? `<section><b4-rota></b4-rota>
    <p class="nota">${tr('No navegador, o som só vem quando você pede. A troca automática existe nos aplicativos.')}</p>
    ${PAUSA_DO_FONE}${CONTINUA}</section>` : `<section><b4-rota></b4-rota>
    <b4-chave config="troca_automatica" titulo="${tr('Troca automática')}" descricao="${tr('Traz o som quando algo começa a tocar aqui, menos durante uma chamada no outro aparelho. Desligada, o som só vem quando você tocar em “Trazer áudio para cá”')}"></b4-chave>
    <b4-chave config="chamar_ao_tocar" quando="config.troca_automatica" titulo="${tr('Chamar o fone mesmo desconectado')}" descricao="${tr('Ao dar play aqui, conecta o fone que está no celular. Nesse caso o app não sabe se há uma chamada nele')}"></b4-chave>
    <b4-chave config="pausar_ao_perder" titulo="${tr('Pausar aqui quando o fone sair')}"></b4-chave>
    ${CONTINUA}</section>`) + DAQUI,
};
export const PERFIS = {
  titulo: tr('Perfis'), resumo: v => v.perfil ? tr('Usando {0}', nomeDoPerfil(v.perfil)) : v.config.perfis.map(p => nomeDoPerfil(p.nome)).join(', ') || tr('Mudam vários ajustes de uma vez'),
  html: `<section><b4-perfis></b4-perfis>
    <b4-chave config="perfis_voltam" titulo="${WEB ? tr('Voltar ao que era ao parar de usar o perfil') : tr('Voltar ao que era ao sair do programa')}"></b4-chave></section>`,
};
export const PAUSA = {
  titulo: tr('Bateria e pausa'), resumo: v => v.pausa ? horaDaPausa(v.pausa) : v.economia.ativa ? tr('Economizando bateria') : tr('Economia e pausar a música'),
  html: `${ECONOMIA}
  <section><h2 class="parte">${tr('Pausar a música')}</h2><b4-pausa opcoes="pausas" titulo="${tr('Pausar depois de')}"></b4-pausa>
    ${PAUSA_DO_FONE}
    <b4-chave config="tirar_pausa" titulo="${tr('Pausar tudo no computador ao tirar os dois')}"></b4-chave>
    <b4-chave config="colocar_retoma" quando="config.tirar_pausa" titulo="${tr('Retomar ao colocar de volta')}"></b4-chave>
    <b4-chave config="tirar_bloqueia" titulo="${tr('Bloquear a tela ao tirar os dois')}"></b4-chave></section>`,
  liga: ligaEconomia,
};
