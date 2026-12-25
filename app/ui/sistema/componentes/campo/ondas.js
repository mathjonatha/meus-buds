const suave = (a, b, v) => { const k = Math.min(1, Math.max(0, (v - a) / (b - a))); return k * k * (3 - 2 * k); };
const mistura = (a, b, k) => a + (b - a) * k;
const sino = (x, largura) => Math.exp(-((x / largura) ** 2));

export const faixa = (h, t) => sino(h - .5 - .3 * Math.sin(t * .55), .13);

export const LINHA = [
  () => () => .66,
  (h, t, n) => {
    const r = .40 + .10 * n, calado = .34 * (1 - n * .97), treme = (.35 + .3 * Math.sin(t * 5 + h * 9)) * (.4 + .6 * n);
    return d => mistura(calado, 1, suave(r - .10, r + .16, d)) + (Math.abs(d - r) < .22 ? sino(d - r, .055) * treme : 0);
  },
  (h, t, n) => {
    const cresce = .45 + 1.05 * n, fase = t * 2.6;
    return d => .5 + (1 - d) * cresce * (.72 + .28 * Math.sin(d * 7 + fase));
  },
  (h, t) => {
    const r = .38 + .08 * Math.sin(t * .8), dentro = mistura(.10, 1.25, faixa(h, t));
    return d => mistura(dentro, .85, suave(r - .10, r + .22, d));
  },
];
export const FORCA = LINHA.map(f => (d, h, t, n) => f(h, t, n)(d));
export const COR = [() => 0, (h, t, n) => .25 + .25 * n, () => 1, (h, t) => faixa(h, t)];
export const RITMO = [1, .8, 1.7, 1.15];
export { mistura, sino, suave };
