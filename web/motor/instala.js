let convite = null;
const ouvintes = new Set(), avisa = () => ouvintes.forEach(f => f());
addEventListener('beforeinstallprompt', e => { e.preventDefault(); convite = e; avisa(); });
addEventListener('appinstalled', () => { convite = null; avisa(); });

export const instalado = () => matchMedia('(display-mode:standalone),(display-mode:window-controls-overlay)').matches;
export const podeInstalar = () => Boolean(convite);
export async function instala() { const c = convite; convite = null; await c?.prompt(); avisa(); }
export function ouveInstalacao(f) { ouvintes.add(f); f(); return () => ouvintes.delete(f); }
