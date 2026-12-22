export function combinacao(e) {
  const m = [e.ctrlKey && 'Ctrl', e.altKey && 'Alt', e.shiftKey && 'Shift', e.metaKey && 'Super'].filter(Boolean);
  const t = /^Key(\w)$|^Digit(\d)$|^(F\d+)$/.exec(e.code), tecla = t ? t[1] ?? t[2] ?? t[3] : { Space: 'Space', ArrowUp: 'Up', ArrowDown: 'Down', ArrowLeft: 'Left', ArrowRight: 'Right' }[e.code];
  return tecla && (m.length || t?.[3]) ? [...m, tecla].join('+') : '';
}
