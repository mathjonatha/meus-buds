import * as THREE from '/vendor/three.module.min.js';
import { RoomEnvironment } from '/vendor/addons/environments/RoomEnvironment.js';
import { Gesto } from './gesto.js';
import { carrega } from './modelo.js';
import { pinta } from './materiais.js';

const g = Math.PI / 180;
const LENTE = 9, LONGE = Math.tan(13 * g) / Math.tan(LENTE / 2 * g);
const curva = k => 1 - (1 - k) ** 3;
const mistura = (a, b, k) => a + (b - a) * k;
const p = new THREE.Vector3(), q = new THREE.Quaternion(), s = new THREE.Vector3(), alvo = new THREE.Quaternion(), eu = new THREE.Euler();

export class Cena {
  constructor(tela) {
    this.tela = tela;
    this.r = new THREE.WebGLRenderer({ canvas: tela, alpha: true, antialias: true, powerPreference: 'low-power' });
    this.r.toneMapping = THREE.ACESFilmicToneMapping;
    this.cena = new THREE.Scene();
    this.camera = new THREE.PerspectiveCamera(LENTE, 1, .1, 100);
    this.ilumina();
    this.cena.environmentIntensity = .62;
    const luz = new THREE.DirectionalLight(0xffffff, 1.6); luz.position.set(-3, 6, 8);
    this.cena.add(luz, new THREE.HemisphereLight(0xffffff, 0x3c4043, 1.0));
    this.giro = 0; this.olhar = { x: 0, y: 0 }; this.olho = { x: 0, y: 0 }; this.unico = null; this.lateral = 0;
  }
  ilumina() {
    const pm = new THREE.PMREMGenerator(this.r), sala = new RoomEnvironment();
    this.cena.environment = pm.fromScene(sala, .04).texture;
    sala.dispose(); pm.dispose();
  }
  async abre() {
    const m = await carrega();
    const estojo = m.estojo.clone();
    this.estojo = new THREE.Group(); this.estojo.add(estojo); this.cena.add(this.estojo);
    this.tampa = estojo.getObjectByName('Lid'); this.tampaFechada = this.tampa.rotation.x;
    this.fones = [['e', m.esquerdo.clone(), -1], ['d', m.direito.clone(), 1]].map(([lado, no, s]) => {
      const casa = new THREE.Object3D(); casa.position.copy(no.position); casa.quaternion.copy(no.quaternion); no.quaternion.identity(); this.estojo.add(casa);
      const eixo = new THREE.Group(); no.position.set(0, 0, 0); eixo.add(no); this.cena.add(eixo);
      return { lado, s, no, eixo, casa, fora: 0, foraAlvo: 0 };
    });
    this.abertura = 0; this.aberturaAlvo = 0; this.recuo = 1; this.recuoAlvo = 1; this.veEstojo = 0; this.veEstojoAlvo = 0;
  }
  cor(c) { this.escuro = c === 'Black'; pinta(this.cena, c); this.gesto?.fundo(this.escuro); }

  arruma({ e, d, estojo, aberto }) {
    this.fones[0].foraAlvo = e ? 1 : 0; this.fones[1].foraAlvo = d ? 1 : 0;
    this.veEstojoAlvo = estojo ? 1 : 0; this.aberturaAlvo = aberto ? 1 : 0;
    this.recuoAlvo = estojo && (e || d) ? 1 : 0;
  }
  instala() {
    for (const f of this.fones) f.fora = f.foraAlvo;
    this.veEstojo = this.veEstojoAlvo; this.abertura = this.aberturaAlvo; this.recuo = this.recuoAlvo;
  }
  deLado(lado) {
    this.unico = lado; this.lateral = 0; this.giro = 0;
    if (lado) { this.montaLado(lado); this.arruma({ e: true, d: true, estojo: false, aberto: false }); this.instala(); }
    this.mostraLado(Boolean(lado));
  }
  montaLado(lado) {
    if (this.gesto) return;
    this.gesto = new Gesto(this.fones.find(f => f.lado === lado).no, lado);
    this.gesto.fundo(this.escuro ?? true);
    const contorno = new THREE.DirectionalLight(0xffffff, 3.2), frente = new THREE.DirectionalLight(0xffffff, 1.8);
    contorno.position.set(-6, 5, -3); frente.position.set(4, 2, 7);
    this.luzes = [contorno, frente]; this.cena.add(...this.luzes);
  }
  mostraLado(sim) {
    this.luzes?.forEach(l => { l.visible = sim; });
    this.gesto?.mostra(sim);
  }
  async aquece() {
    if (this.unico) return;
    this.montaLado('e');
    this.mostraLado(true);
    const pronto = this.r.compileAsync(this.cena, this.camera);
    this.mostraLado(false);
    await pronto;
  }
  gira(voltas = 1) { this.giro += voltas * 360; }

  tamanho(w, h) {
    this.r.setPixelRatio(Math.min(2, devicePixelRatio || 1)); this.r.setSize(w, h, false);
    this.camera.aspect = w / h;
    this.longe = LONGE * Math.max(this.unico ? 7.6 : 10.2, (this.unico ? 1.45 : 3) / (Math.tan(13 * g) * this.camera.aspect));
    this.camera.updateProjectionMatrix();
  }

  passo(dt, t) {
    const v = Math.min(1, dt * 4.2), perto = (a, b) => Math.abs(a - b) < .002 ? b : mistura(a, b, v);
    const o = this.olho, w = Math.min(1, dt * 11), segue = (a, b) => Math.abs(a - b) < .002 ? b : mistura(a, b, w);
    const antes = [o.x, o.y, this.lateral, this.abertura, this.veEstojo, this.recuo, this.giro, ...this.fones.map(f => f.fora)].join();
    o.x = segue(o.x, this.olhar.x); o.y = segue(o.y, this.olhar.y);
    this.abertura = perto(this.abertura, this.aberturaAlvo);
    this.veEstojo = perto(this.veEstojo, this.veEstojoAlvo);
    this.recuo = perto(this.recuo, this.recuoAlvo);
    this.giro = Math.abs(this.giro) < .3 ? 0 : this.giro * (1 - Math.min(1, dt * 2.6));

    const gesticula = this.gesto?.passo(dt) ?? false;
    this.lateral = this.unico ? perto(this.lateral, 1) : 0;

    const e = this.estojo, k = this.veEstojo;
    e.visible = k > .01;
    e.scale.setScalar(Math.max(.001, k * mistura(.49, .41, this.recuo)));
    e.position.set(0, mistura(-.75, -1.55, this.recuo), mistura(0, -1.6, this.recuo));
    const semFones = this.fones.every(f => f.fora < .5);
    e.rotation.set((38 + o.y * 6) * g, (semFones ? this.giro : 0) * g + o.x * .25 + Math.sin(t * .5) * .12, 0);
    this.tampa.rotation.x = this.tampaFechada - this.abertura * 97 * g;
    e.updateMatrixWorld(true);

    for (const f of this.fones) {
      if (f.foraAlvo ? this.abertura > .6 || this.veEstojoAlvo === 0 : true) f.fora = perto(f.fora, f.foraAlvo);
      f.casa.matrixWorld.decompose(p, q, s);
      const m = curva(f.fora), sobe = Math.sin(m * Math.PI) * .5, bal = Math.sin(t * 1.1 + f.s) * .05 * m;
      f.eixo.position.set(mistura(p.x, f.s * 1.18 * (1 - this.lateral), m), mistura(p.y, this.recuo * .5 + .02, m) + sobe + bal, mistura(p.z, 0, m));
      eu.set((90 + o.y * 9) * g, 0, (this.giro + f.s * 4 + o.x * 16 - f.s * 82 * this.lateral) * -g, 'XZY');
      alvo.setFromEuler(eu);
      f.eixo.quaternion.slerpQuaternions(q, alvo, m);
      f.eixo.scale.setScalar(mistura(s.x, 1, m));
      f.eixo.visible = this.unico ? f.lado === this.unico : f.fora > .02 || k > .3;
    }
    this.camera.position.z = this.longe * (1 + .16 * k);
    this.r.render(this.cena, this.camera);
    return gesticula || antes !== [o.x, o.y, this.lateral, this.abertura, this.veEstojo, this.recuo, this.giro, ...this.fones.map(f => f.fora)].join();
  }
}
