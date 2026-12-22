export const $ = (s, r = document) => r.querySelector(s);
export const $$ = (s, r = document) => [...r.querySelectorAll(s)];
export const seguro = t => String(t ?? '').replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
export const calmo = matchMedia('(prefers-reduced-motion:reduce)');
export const pct = n => n == null ? '–' : n + '%';
let n = 0;
export const novoId = () => `c${++n}`;
