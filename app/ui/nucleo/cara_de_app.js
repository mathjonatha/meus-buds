const DO_NAVEGADOR = new Set(['F3', 'F5', 'F7', 'F12']);
const COM_CTRL = new Set(['f', 'g', 'j', 'p', 'r', 's', 'u']);

addEventListener('contextmenu', e => e.preventDefault());
addEventListener('dragstart', e => e.preventDefault());
addEventListener('copy', e => { if (!e.target.closest?.('input')) e.preventDefault(); });
addEventListener('keydown', e => {
  const ctrl = e.ctrlKey && !e.altKey, tecla = e.key.toLowerCase();
  if (DO_NAVEGADOR.has(e.key) || ctrl && (COM_CTRL.has(tecla) || e.shiftKey && ['c', 'i'].includes(tecla))) e.preventDefault();
});
