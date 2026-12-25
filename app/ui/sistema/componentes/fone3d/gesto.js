import * as THREE from '/vendor/three.module.min.js';

const MEIO_Y = .68, APERTAR_Z = 1.0, DESLIZAR = [.86, .3];
const LATERAIS = { e: [-.2, .41], d: [-.41, .2] };

function placa(largura, altura, raio) {
  const s = new THREE.Shape(), l = largura / 2, a = altura / 2;
  s.moveTo(-l + raio, -a); s.lineTo(l - raio, -a); s.absarc(l - raio, -a + raio, raio, -Math.PI / 2, 0);
  s.lineTo(l, a - raio); s.absarc(l - raio, a - raio, raio, 0, Math.PI / 2);
  s.lineTo(-l + raio, a); s.absarc(-l + raio, a - raio, raio, Math.PI / 2, Math.PI);
  s.lineTo(-l, -a + raio); s.absarc(-l + raio, -a + raio, raio, Math.PI, Math.PI * 1.5);
  return new THREE.ShapeGeometry(s, 10);
}

export class Gesto {
  constructor(no, lado) {
    this.marca = new THREE.MeshBasicMaterial({ transparent: true, opacity: 0, depthWrite: false, toneMapped: false });
    this.sulco = new THREE.MeshStandardMaterial({ color: 0x0b0c0d, roughness: .9, transparent: true, opacity: .5, depthWrite: false });
    this.grupos = [];
    this.discos = LATERAIS[lado].map((x, i) => {
      const s = i ? 1 : -1, g = new THREE.Group(); this.grupos.push(g);
      g.position.set(x, 0, 0); g.rotation.y = s * Math.PI / 2; no.add(g);
      const rebaixo = new THREE.Mesh(placa(.98, .25, .12), this.sulco); rebaixo.position.set(-s * .78, MEIO_Y, .004); g.add(rebaixo);
      const d = new THREE.Mesh(new THREE.CircleGeometry(.2, 40), this.marca); d.position.set(-s * APERTAR_Z, MEIO_Y, .012); g.add(d);
      return { d, s };
    });
    this.t = null;
  }
  cor(c) { this.marca.color.set(c); }
  fundo(escuro) { this.sulco.opacity = escuro ? .5 : .13; }
  mostra(sim) { this.grupos.forEach(g => { g.visible = sim; }); this.t = null; this.marca.opacity = 0; }
  faz(n) { this.tipo = n; this.t = 0; }

  passo(dt) {
    if (this.t == null) return false;
    this.t += dt;
    const { t, tipo } = this, onda = k => Math.sin(Math.min(1, Math.max(0, k)) * Math.PI);
    let forca = 0, escala = 1, z = APERTAR_Z, dura;
    if (tipo === 'segura') {
      dura = 1.7; forca = Math.min(1, t / .18, (dura - t) / .25); escala = 1.25 - Math.min(1, t / .25) * .45;
    } else if (tipo === 'desliza') {
      dura = 1.9; const k = (1 - Math.cos(t / dura * Math.PI * 2)) / 2;
      z = DESLIZAR[0] + (DESLIZAR[1] - DESLIZAR[0]) * k; forca = Math.min(1, t / .2, (dura - t) / .2); escala = .85;
    } else {
      const passo = .34; dura = tipo * passo + .1; const k = (t % passo) / passo;
      forca = t < tipo * passo ? onda(k) : 0; escala = 1.35 - onda(k) * .5;
    }
    for (const { d, s } of this.discos) { d.position.x = -s * z; d.scale.setScalar(escala); }
    this.marca.opacity = Math.max(0, forca) * .92;
    if (t >= dura) { this.t = null; this.marca.opacity = 0; }
    return true;
  }
}
