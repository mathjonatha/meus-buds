const guarda = navigator.serviceWorker, HORA = 3_600_000, MINUTO = 60_000;
let nova = false, mexeu = false, tinha = Boolean(guarda?.controller);

const ocupada = () => {
  const v = window.motorDosBuds?.visao();
  return Boolean(v?.ouvindo || v?.buscando || v?.ambiente?.ligado || window.documentPictureInPicture?.window || document.querySelector('dialog[open]'));
};
const tenta = () => { if (nova && (!mexeu || document.hidden) && !ocupada()) location.reload(); };

export async function renova() {
  for (const e of ['pointerdown', 'keydown']) addEventListener(e, () => { mexeu = true; }, { capture: true, once: true });
  guarda.addEventListener('controllerchange', () => { nova = tinha; tinha = true; tenta(); });
  const registro = await guarda.register('trabalhador.js', { updateViaCache: 'none' }), procura = () => registro.update().catch(() => {});
  document.addEventListener('visibilitychange', () => { if (document.hidden) tenta(); else procura(); });
  setInterval(procura, HORA);
  setInterval(tenta, MINUTO);
  procura();
}
