import { GLTFLoader } from '/vendor/addons/loaders/GLTFLoader.js';

let promessa;
export function carrega() {
  promessa ??= new GLTFLoader().loadAsync(new URL('../../../modelos/buds4pro.glb', import.meta.url).href).then(g => {
    const p = n => g.scene.getObjectByName(n);
    return { esquerdo: p('BudL'), direito: p('BudR'), estojo: p('CaseRoot') };
  });
  return promessa;
}
