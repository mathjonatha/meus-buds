import { config } from './config.js';
import { tr } from '../nucleo/idioma.js';

const DO_FONE = /buds/i;
const aparelhos = async tipo => (await navigator.mediaDevices?.enumerateDevices() ?? []).filter(d => d.kind === tipo);

export async function microfones() {
  return (await aparelhos('audioinput')).filter(d => d.label && !DO_FONE.test(d.label) && !['default', 'communications'].includes(d.deviceId)).map(d => ({ id: d.deviceId, nome: d.label }));
}

export class Ouvir {
  constructor(parou) { Object.assign(this, { parou, vez: 0, abrindo: false }); }
  get ativa() { return Boolean(this.audio); }
  volume() { if (this.ganho) this.ganho.gain.value = config.escuta_volume / 100; }

  async liga() {
    if (this.audio || this.abrindo) return;
    this.abrindo = true;
    let audio;
    const vez = ++this.vez, desistiu = () => vez !== this.vez;
    const abre = async id => {
      const fonte = await navigator.mediaDevices.getUserMedia({ audio: { deviceId: id ? { exact: id } : undefined, echoCancellation: false, noiseSuppression: false, autoGainControl: false } });
      if (desistiu()) fonte.getTracks().forEach(t => t.stop()); else this.fonte = fonte;
    };
    try {
      await abre(config.escuta_microfone);
      if (desistiu()) return;
      if (DO_FONE.test(this.fonte.getAudioTracks()[0].label)) {
        const outro = (await microfones())[0];
        if (desistiu()) return;
        this.solta();
        if (!outro) throw new Error(tr('O único microfone encontrado é o do próprio fone, e ele piora o som.'));
        await abre(outro.id);
        if (desistiu()) return;
      }
      const saida = (await aparelhos('audiooutput')).find(d => DO_FONE.test(d.label) && !/hands|headset/i.test(d.label));
      if (desistiu()) return;
      if (!saida) throw new Error(tr('Escolha os fones como saída de som do sistema antes de ouvir pelo microfone.'));
      audio = new AudioContext({ latencyHint: 'interactive' });
      await audio.setSinkId?.(saida.deviceId);
      if (desistiu()) return void audio.close();
      this.audio = audio;
      this.ganho = audio.createGain(); this.volume();
      audio.createMediaStreamSource(this.fonte).connect(this.ganho).connect(audio.destination);
      this.fonte.getAudioTracks()[0].onended = () => { this.desliga(); this.parou(); };
    } catch (e) {
      if (audio && audio !== this.audio) audio.close();
      if (desistiu()) return;
      this.desliga();
      throw new Error(e.name === 'NotAllowedError' ? tr('Permita o microfone para este site.') : e.name === 'NotFoundError' || e.name === 'OverconstrainedError' ? tr('O microfone escolhido não foi encontrado.') : e.message);
    } finally { if (!desistiu()) this.abrindo = false; }
  }
  solta() { this.fonte?.getTracks().forEach(t => t.stop()); this.fonte = null; }
  desliga() { this.vez++; this.abrindo = false; this.solta(); this.audio?.close(); this.audio = this.ganho = null; }
}
