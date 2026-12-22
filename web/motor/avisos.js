import { config } from './config.js';

const pct = n => n == null ? 'sem dado' : n + '%';
const MODOS = [['modo:1', 'ANC'], ['modo:2', 'Ambiente']];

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
export const conectado = f => config.cartao_ao_conectar && notifica('Buds4 Pro conectado', `Esquerdo ${pct(f.bateria_e)}, direito ${pct(f.bateria_d)}, estojo ${pct(f.bateria_estojo)}`, { silent: true, actions: MODOS.map(([action, title]) => ({ action, title })) });
export const bateriaBaixa = f => notifica('Bateria acabando', `Esquerdo ${pct(f.bateria_e)}, direito ${pct(f.bateria_d)}. Coloque os fones no estojo quando puder.`);
export const postura = () => notifica('Hora de endireitar o pescoço', 'Sua cabeça está inclinada há alguns minutos.', { tag: 'postura' });

let antes;
export function icone(f) {
  const soltos = [f.bateria_e, f.bateria_d].filter(b => b != null), n = config.icone_bateria && f.sincronizado && soltos.length ? Math.min(...soltos) : null;
  if (n === antes) return;
  antes = n;
  (n == null ? navigator.clearAppBadge?.() : navigator.setAppBadge?.(n))?.catch(() => {});
}
