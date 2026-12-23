const nativo = () => window.__TAURI__.core.invoke('idioma');
const espera = ms => new Promise(pronto => setTimeout(pronto, ms));

export const lingua = async () => window.__TAURI__ ? nativo() : new URLSearchParams(location.search).get('idioma') ?? sessionStorage.getItem('idioma');
export async function guardaLingua(id) {
  if (!window.__TAURI__) return sessionStorage.setItem('idioma', id);
  await window.__TAURI__.core.invoke('configurar', { partes: { idioma: id } });
  for (let i = 0; i < 20 && await nativo() !== id; i++) await espera(50);
}
