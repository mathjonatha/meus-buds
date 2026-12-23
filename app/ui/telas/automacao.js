import { AUTOMACAO_PROPRIA } from '../nucleo/plataforma.js';
import { DAQUI } from './daqui.js';
import { tr } from '../nucleo/idioma.js';

export const html = AUTOMACAO_PROPRIA ?? `
<section><h1>${tr('Áudio entre aparelhos')}</h1><b4-rota></b4-rota>
  <b4-chave config="troca_automatica" titulo="${tr('Troca automática')}" descricao="${tr('Traz o som quando algo começa a tocar aqui, menos durante uma chamada no outro aparelho. Desligada, o som só vem quando você tocar em “Trazer áudio para cá”')}"></b4-chave>
  <b4-chave config="chamar_ao_tocar" quando="config.troca_automatica" titulo="${tr('Chamar o fone mesmo desconectado')}" descricao="${tr('Ao dar play aqui, conecta o fone que está no celular. Nesse caso o app não sabe se há uma chamada nele')}"></b4-chave>
  <b4-chave config="pausar_ao_perder" titulo="${tr('Pausar aqui quando o fone sair')}"></b4-chave></section>
${DAQUI}
<section><b4-perfis></b4-perfis>
  <b4-chave config="perfis_voltam" titulo="${tr('Voltar ao que era ao sair do programa')}"></b4-chave></section>
<section><h1>${tr('Regras')}</h1>
  <b4-chave campo="pausa_auto" titulo="${tr('Pausar ao tirar um fone')}" descricao="${tr('Feito pelo próprio fone, em qualquer aparelho')}"></b4-chave>
  <b4-chave config="tirar_pausa" titulo="${tr('Pausar tudo no computador ao tirar os dois')}"></b4-chave>
  <b4-chave config="colocar_retoma" quando="config.tirar_pausa" titulo="${tr('Retomar ao colocar de volta')}"></b4-chave>
  <b4-chave config="tirar_bloqueia" titulo="${tr('Bloquear a tela ao tirar os dois')}"></b4-chave>
  <b4-chave config="postura" titulo="${tr('Lembrete de postura')}" descricao="${tr('Avisa se a cabeça ficar inclinada por 3 minutos. Usa o sensor de movimento')}"></b4-chave>
  <b4-nivel config="postura_graus" quando="config.postura" min="10" max="60" passo="5" formato="°" titulo="${tr('Inclinação para avisar')}"></b4-nivel></section>`;
