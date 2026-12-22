let el, tempo;
export function recado(texto, { erro = false } = {}) {
  if (!texto) return;
  if (!el) {
    el = document.createElement('div');
    el.className = 'recado';
    el.setAttribute('role', 'status');
    document.body.append(el);
    void el.offsetWidth;
  }
  clearTimeout(tempo);
  el.textContent = texto;
  el.classList.toggle('erro', erro);
  el.classList.add('ve');
  tempo = setTimeout(() => el.classList.remove('ve'), 4200);
}
