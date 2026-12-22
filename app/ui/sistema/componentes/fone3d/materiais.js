import * as THREE from '/vendor/three.module.min.js';

const CORES = {
  Black: { corpo: 0x24282c, ponta: 0x3b4043, haste: 0x86888f, tela: 0x626469 },
  White: { corpo: 0xf2f3f4, ponta: 0xebeced, haste: 0xe6e7e9, tela: 0xb9babd },
  Apricot: { corpo: 0xffdacb, ponta: 0xfacfc0, haste: 0xf8e0d7, tela: 0xb49a8f },
};

const AJUSTA = {
  Shell(m, c) { m.color.setHex(c.corpo); m.roughness = .42; m.metalness = 0; m.envMapIntensity = .85; },
  CaseShell(m, c) { m.color.setHex(c.corpo); m.roughness = .5; m.metalness = 0; m.envMapIntensity = .8; },
  Trim(m, c) { m.color.setHex(c.ponta); m.roughness = .8; m.metalness = 0; m.envMapIntensity = .75; },
  Blade(m, c) { m.color.setHex(c.haste); m.roughness = .4; m.metalness = .55; },
  Dark(m, c) { m.color.setHex(c.tela); m.roughness = .5; m.metalness = .4; },
  CaseDark(m) { m.color.setHex(0x16181a); m.roughness = .6; m.metalness = .2; },
  Led(m) { m.color.setHex(0x0a0c0c); },
  Lid(m) { m.color.setHex(0x3d464c); m.roughness = .06; m.transparent = true; m.opacity = .36; m.side = THREE.DoubleSide; m.depthWrite = false; },
};

export function pinta(raiz, cor) {
  const c = CORES[cor] ?? CORES.Black, feitos = new Set();
  raiz.traverse(({ material: m }) => {
    if (!m || feitos.has(m)) return;
    feitos.add(m);
    if (m.map) m.map.anisotropy = 8;
    AJUSTA[m.name]?.(m, c);
  });
}
