import { AUTOMACAO_PROPRIA } from '../nucleo/plataforma.js';

export const html = AUTOMACAO_PROPRIA ?? `
<section><h1>Áudio entre aparelhos</h1><b4-rota></b4-rota>
  <b4-chave config="troca_automatica" titulo="Troca automática" descricao="Traz o áudio quando algo começa a tocar aqui, se você não estiver em chamada no outro aparelho"></b4-chave>
  <b4-chave config="chamar_ao_tocar" quando="config.troca_automatica" titulo="Chamar o fone mesmo desconectado" descricao="Ao dar play aqui, conecta o fone que está no celular. Nesse caso o app não sabe se há uma chamada nele"></b4-chave>
  <b4-chave config="pausar_ao_perder" titulo="Pausar aqui quando o fone sair"></b4-chave></section>
<section><b4-perfis></b4-perfis>
  <b4-chave config="perfis_voltam" titulo="Voltar ao que era ao sair do programa"></b4-chave></section>
<section><h1>Regras</h1>
  <b4-chave campo="pausa_auto" titulo="Pausar ao tirar um fone" descricao="Feito pelo próprio fone, em qualquer aparelho"></b4-chave>
  <b4-chave config="tirar_pausa" titulo="Pausar tudo no computador ao tirar os dois"></b4-chave>
  <b4-chave config="colocar_retoma" quando="config.tirar_pausa" titulo="Retomar ao colocar de volta"></b4-chave>
  <b4-chave config="tirar_bloqueia" titulo="Bloquear a tela ao tirar os dois"></b4-chave>
  <b4-chave config="postura" titulo="Lembrete de postura" descricao="Avisa se a cabeça ficar inclinada por 3 minutos. Usa o sensor de movimento"></b4-chave>
  <b4-nivel config="postura_graus" quando="config.postura" min="10" max="60" passo="5" formato="°" titulo="Inclinação para avisar"></b4-nivel></section>`;
