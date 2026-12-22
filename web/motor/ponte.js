import { permite, situacaoDosAvisos } from './avisos.js';
import { config } from './config.js';
import { historico } from './historico.js';
import * as motor from './motor.js';
import { microfones } from './ouvir.js';
import { erro } from './sinais.js';

export { escuta } from './sinais.js';

async function configura({ partes }) {
  if (partes.avisos_do_navegador && situacaoDosAvisos() !== 'granted' && !await permite()) {
    motor.configura({});
    return erro('avisos_do_navegador', 'Permita as notificações deste site no navegador para receber os avisos.');
  }
  motor.configura(partes);
}
const FUNCOES = {
  visao: motor.visao,
  ajustar: ({ chave, valor }) => motor.usuario(chave, valor),
  agir: ({ acao }) => motor.age(acao),
  configurar: configura,
  desfazer_tudo: motor.desfazTudo,
  restaurar_fabrica: ({ texto }) => motor.fabrica(texto),
  historico, microfones,
  programas: () => [],
};
export const chama = async (nome, dados = {}) => {
  const r = await FUNCOES[nome]?.(dados);
  return r === undefined ? undefined : structuredClone(r);
};
window.motorDosBuds = { config, visao: motor.visao };
