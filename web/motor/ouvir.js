import { config } from './config.js';
import { tr } from '../nucleo/idioma.js';

const DO_FONE = /buds/i;
const aparelhos = async tipo => (await navigator.mediaDevices?.enumerateDevices() ?? []).filter(d => d.kind === tipo);

export async function microfones() {
  return (await aparelhos('audioinput')).filter(d => d.label && !DO_FONE.test(d.label) && !['default', 'communications'].includes(d.deviceId)).map(d => ({ id: d.deviceId, nome: d.label }));
}

export class Ouvir {
  constructor(parou) { this.parou = parou; }
  get ativa() { return Boolean(this.audio); }
  volume() { if (this.ganho) this.ganho.gain.value = config.escuta_volume / 100; }

  async liga() {
    if (this.audio || this.abrindo) return;
    this.abrindo = true;
    try {
      const pedido = id => ({ audio: { deviceId: id ? { exact: id } : undefined, echoCancellation: false, noiseSuppression: false, autoGainControl: false } });
      this.fonte = await navigator.mediaDevices.getUserMedia(pedido(config.escuta_microfone));
      if (DO_FONE.test(this.fonte.getAudioTracks()[0].label)) {
        const outro = (await microfones())[0];
        this.solta();
        if (!outro) throw new Error(tr('O único microfone encontrado é o do próprio fone, e ele piora o som.'));
        this.fonte = await navigator.mediaDevices.getUserMedia(pedido(outro.id));
      }
      const saida = (await aparelhos('audiooutput')).find(d => DO_FONE.test(d.label) && !/hands|headset/i.test(d.label));
      if (!saida) { this.solta(); throw new Error(tr('Escolha os fones como saída de som do sistema antes de ouvir pelo microfone.')); }
      this.audio = new AudioContext({ latencyHint: 'interactive' });
      await this.audio.setSinkId?.(saida.deviceId);
      this.ganho = this.audio.createGain(); this.volume();
      this.audio.createMediaStreamSource(this.fonte).connect(this.ganho).connect(this.audio.destination);
      this.fonte.getAudioTracks()[0].onended = () => { this.desliga(); this.parou(); };
    } catch (e) {
      this.desliga();
      throw new Error(e.name === 'NotAllowedError' ? tr('Permita o microfone para este site.') : e.name === 'NotFoundError' || e.name === 'OverconstrainedError' ? tr('O microfone escolhido não foi encontrado.') : e.message);
    } finally { this.abrindo = false; }
  }
  solta() { this.fonte?.getTracks().forEach(t => t.stop()); this.fonte = null; }
  desliga() { this.solta(); this.audio?.close(); this.audio = this.ganho = null; }
}
