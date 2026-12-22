const VERSAO = '__VERSAO__', ARQUIVOS = __ARQUIVOS__;

addEventListener('install', e => {
  skipWaiting();
  e.waitUntil(caches.open(VERSAO).then(c => c.addAll(ARQUIVOS.map(a => new Request(a, { cache: 'reload' })))));
});
addEventListener('activate', e => e.waitUntil((async () => {
  for (const k of await caches.keys()) if (k.startsWith('meus-buds-') && k !== VERSAO) await caches.delete(k);
  await clients.claim();
})()));
addEventListener('fetch', e => {
  const { request: p } = e;
  if (p.method !== 'GET' || new URL(p.url).origin !== location.origin) return;
  if (p.mode === 'navigate') { e.respondWith(fetch(p).catch(() => caches.match('./', { ignoreSearch: true }))); return; }
  e.respondWith(caches.open(VERSAO).then(c => c.match(p, { ignoreSearch: true })).then(r => r ?? fetch(p)));
});
addEventListener('notificationclick', e => {
  e.notification.close();
  e.waitUntil((async () => {
    const [aberta] = await clients.matchAll({ type: 'window', includeUncontrolled: true });
    if (!e.action) return aberta ? aberta.focus() : clients.openWindow('./');
    aberta?.postMessage({ acao: e.action });
  })());
});
