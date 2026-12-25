import { tr } from '../nucleo/idioma.js';
import { permite, situacaoDosAvisos } from './avisos.js';
import { config } from './config.js';
import { historico } from './historico.js';
import * as motor from './motor.js';
import { microfones } from './ouvir.js';
import * as preferencias from './preferencias.js';
import { emite, erro } from './sinais.js';

export { escuta } from './sinais.js';

function curva() {
  if (!location.hash.startsWith('#curva=')) return null;
  const c = location.hash.slice(1);
  history.replaceState(null, '', location.pathname + location.search);
  return c;
}
addEventListener('hashchange', () => { if (location.hash.startsWith('#curva=')) emite('curva'); });

async function configura({ partes, passando }) {
  if (partes.avisos_do_navegador && situacaoDosAvisos() !== 'granted' && !await permite()) {
    motor.configura({});
    return erro('avisos_do_navegador', tr('Permita as notificações deste site no navegador para receber os avisos.'));
  }
  motor.configura(partes, false, passando);
}
const FUNCOES = {
  visao: motor.visao,
  ajustar: ({ chave, valor }) => motor.usuario(chave, valor),
  agir: ({ acao }) => motor.age(acao),
  configurar: configura,
  desfazer_tudo: motor.desfazTudo,
  restaurar_fabrica: ({ texto }) => motor.fabrica(texto),
  historico, microfones, curva,
  programas: () => [],
  exportar_preferencias: preferencias.exporta,
  escolher_preferencias: preferencias.escolhe,
  importar_preferencias: preferencias.importa,
  descartar_preferencias: preferencias.descarta,
};
export const chama = async (nome, dados = {}) => {
  const r = await FUNCOES[nome]?.(dados);
  return r === undefined ? undefined : structuredClone(r);
};
window.motorDosBuds = { config, visao: motor.visao };
