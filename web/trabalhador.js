const VERSAO = '__VERSAO__', ARQUIVOS = __ARQUIVOS__;
const INICIO = new URL('./', location.href).pathname, ANTIGA = /^meus-buds-[0-9a-f]{12}$/;
const nossas = async () => (await caches.keys()).filter(k => k.startsWith('meus-buds-') && k !== VERSAO);

async function guarda() {
  const nova = await caches.open(VERSAO), velhas = await Promise.all((await nossas()).map(k => caches.open(k)));
  await Promise.all(ARQUIVOS.map(async a => {
    for (const v of velhas) { const r = await v.match(a); if (r) return nova.put(a, r); }
    return nova.add(new Request(a, { cache: 'reload' }));
  }));
}

addEventListener('install', e => {
  skipWaiting();
  e.waitUntil(guarda());
});
addEventListener('activate', e => e.waitUntil((async () => {
  const velhas = await nossas();
  for (const k of velhas) await caches.delete(k);
  await clients.claim();
  if (velhas.some(k => ANTIGA.test(k))) for (const c of await clients.matchAll({ type: 'window' })) c.navigate(c.url).catch(() => {});
})()));
addEventListener('fetch', e => {
  const { request: p } = e, { origin, pathname } = new URL(p.url);
  if (p.method !== 'GET' || origin !== location.origin) return;
  const alvo = p.mode === 'navigate' && [INICIO, INICIO + 'index.html'].includes(pathname) ? INICIO : p;
  e.respondWith(caches.open(VERSAO).then(c => c.match(alvo, { ignoreSearch: true })).then(r => r ?? fetch(p)));
});
addEventListener('notificationclick', e => {
  e.notification.close();
  e.waitUntil((async () => {
    const abertas = await clients.matchAll({ type: 'window', includeUncontrolled: true });
    if (!e.action) return abertas.length ? abertas[0].focus() : clients.openWindow('./');
    if (!abertas.length) return clients.openWindow(`./?acao=${e.action}`);
    for (const c of abertas) c.postMessage({ acao: e.action });
  })());
});
