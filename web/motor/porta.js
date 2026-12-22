export const UUID = '2e73a4ad-332d-41fc-90e2-16bef06523f2';
export const suporta = () => 'serial' in navigator;
const doFone = p => p.getInfo().bluetoothServiceClassId?.toLowerCase() === UUID;

export const escolhe = () => navigator.serial.requestPort({ allowedBluetoothServiceClassIds: [UUID], filters: [{ bluetoothServiceClassId: UUID }] });
export const lembrada = async () => (await navigator.serial.getPorts()).find(doFone) ?? null;
export const presente = p => p?.connected !== false;
export function vigia(chegou, saiu) {
  navigator.serial.addEventListener('connect', e => { if (doFone(e.target)) chegou(e.target); });
  navigator.serial.addEventListener('disconnect', e => { if (doFone(e.target)) saiu(e.target); });
}

export class Ligacao {
  static async abre(porta, chegou, caiu) {
    await porta.open({ baudRate: 115200, bufferSize: 4096 });
    const l = new Ligacao();
    l.porta = porta; l.viva = true; l.escritor = porta.writable.getWriter();
    l.fim = l.le(chegou).finally(async () => {
      const surpresa = l.viva;
      l.viva = false;
      try { l.escritor.releaseLock(); } catch {}
      try { await porta.close(); } catch {}
      if (surpresa) caiu();
    });
    return l;
  }
  async le(chegou) {
    while (this.viva && this.porta.readable) {
      this.leitor = this.porta.readable.getReader();
      try {
        for (;;) {
          const { value, done } = await this.leitor.read();
          if (done) return;
          chegou(value);
        }
      } catch (e) {
        if (!['BufferOverrunError', 'FramingError', 'ParityError', 'BreakError'].includes(e.name)) return;
      } finally { this.leitor.releaseLock(); }
    }
  }
  async envia(bytes) {
    if (!this.viva) return false;
    try { await this.escritor.write(new Uint8Array(bytes)); return true; } catch { return false; }
  }
  async fecha() {
    if (!this.viva) return;
    this.viva = false;
    try { await this.leitor?.cancel(); } catch {}
    await this.fim;
  }
}
