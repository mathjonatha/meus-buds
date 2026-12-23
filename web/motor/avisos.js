import { config } from './config.js';
import { tr } from '../nucleo/idioma.js';

const pct = n => n == null ? tr('sem dado') : n + '%';
const MODOS = [['modo:1', 'ANC'], ['modo:2', tr('Ambiente')]];

export const situacaoDosAvisos = () => !('Notification' in window) ? 'sem_suporte' : Notification.permission;
export async function permite() {
  if (!('Notification' in window)) return false;
  return await Notification.requestPermission() === 'granted';
}
async function notifica(titulo, corpo, extra = {}) {
  if (!config.avisos_do_navegador || situacaoDosAvisos() !== 'granted') return;
  const opcoes = { body: corpo, icon: 'icones/192.png', tag: 'fone', ...extra };
  const sw = await navigator.serviceWorker?.getRegistration();
  if (sw) await sw.showNotification(titulo, opcoes); else new Notification(titulo, { ...opcoes, actions: undefined });
}
export const conectado = f => config.cartao_ao_conectar && notifica(tr('Buds4 Pro conectado'), tr('Esquerdo {0}, direito {1}, estojo {2}', pct(f.bateria_e), pct(f.bateria_d), pct(f.bateria_estojo)), { silent: true, actions: MODOS.map(([action, title]) => ({ action, title })) });
export const bateriaBaixa = f => notifica(tr('Bateria acabando'), tr('Esquerdo {0}, direito {1}. Coloque os fones no estojo quando puder.', pct(f.bateria_e), pct(f.bateria_d)));
export const estojoBaixo = () => notifica(tr('Estojo com pouca carga'), tr('Carregue o estojo quando puder.'), { tag: 'estojo' });
export const carregado = (e, d) => notifica(e == null ? tr('Fone direito carregado') : d == null ? tr('Fone esquerdo carregado') : tr('Fones carregados'), tr('Já pode voltar a usar.'), { silent: true, tag: 'carga' });
export const postura = () => notifica(tr('Hora de endireitar o pescoço'), tr('Sua cabeça está inclinada há alguns minutos.'), { tag: 'postura' });

let antes;
export function icone(f) {
  const soltos = [f.bateria_e, f.bateria_d].filter(b => b != null), n = config.icone_bateria && f.sincronizado && soltos.length ? Math.min(...soltos) : null;
  if (n === antes) return;
  antes = n;
  (n == null ? navigator.clearAppBadge?.() : navigator.setAppBadge?.(n))?.catch(() => {});
}
