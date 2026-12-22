export const FREQ = ['63', '125', '250', '500', '1 k', '2 k', '4 k', '8 k', '16 k'];
export const PRONTOS = {
  0: [0, 0, 0, 0, 0, 0, 0, 0, 0], 1: [7, 6, 4, 2, 0, 0, 0, 0, 0], 2: [1, 1, 0, -1, -2, -2, -3, -3, -3],
  3: [5, 3, 0, -2, -1, 1, 3, 5, 4], 4: [-2, -2, -1, 1, 3, 5, 5, 3, 2], 5: [-1, -1, 0, 0, 1, 3, 5, 7, 7],
};
export const bandasDe = a => (a.eq === 7 ? a.eq_bandas : PRONTOS[a.eq]) ?? PRONTOS[0];

export function traco(v, fx, fy) {
  return v.map((_, i) => {
    if (!i) return `M${fx(0)} ${fy(v[0])}`;
    const p = [v[i - 2] ?? v[i - 1], v[i - 1], v[i], v[i + 1] ?? v[i]], a = fx(i - 1), b = fx(i), t = (b - a) / 3;
    return `C${a + t} ${fy(p[1] + (p[2] - p[0]) / 6)} ${b - t} ${fy(p[2] - (p[3] - p[1]) / 6)} ${b} ${fy(p[2])}`;
  }).join('');
}
