const NOME = 'meus-buds.idioma';

export const lingua = async () => { try { return localStorage.getItem(NOME); } catch { return null; } };
export const guardaLingua = async id => localStorage.setItem(NOME, id);
