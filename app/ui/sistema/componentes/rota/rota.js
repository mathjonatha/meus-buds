import { Vinculado } from '../vinculado.js';
import { age } from '../../../nucleo/ponte.js';
import { WEB } from '../../../nucleo/plataforma.js';
import { tr } from '../../../nucleo/idioma.js';

export const AQUI = tr('Este computador'), OUTRO = tr('Outro aparelho'), NENHUM = tr('Nenhum');
const NOMES = { celular: tr('Celular'), computador: tr('Outro computador') };
export const nomeDoOutro = v => NOMES[v.fone.outro] ?? OUTRO;
export const nomeDoLugar = v => { const onde = ondeEsta(v); return onde === OUTRO ? nomeDoOutro(v) : onde; };
const comOCelular = v => v.fone.outro === 'celular';
export const somNoOutro = v => comOCelular(v) ? tr('Som no celular') : tr('Som no outro aparelho');
const SEM_FONE = ['desconectado', 'nao_pareado', 'sem_bluetooth', 'sem_suporte', 'outra_aba'];
export function ondeEsta(v) {
  const m = v.fone.multiponto;
  if (SEM_FONE.includes(v.situacao)) return v.perto?.em_uso ? OUTRO : NENHUM;
  return !m || m.aqui ? AQUI : OUTRO;
}
export function notaDoLugar(v) {
  const m = v.fone.sincronizado ? v.fone.multiponto : null;
  return !m ? '' : !m.aqui ? WEB || !v.config.troca_automatica ? tr('Conectados nos dois. Toque em “Trazer para cá” para ouvir aqui') : tr('Conectados nos dois. Dê play para ouvir aqui') : !m.dois_aparelhos ? '' : comOCelular(v) ? tr('O celular também está conectado') : tr('Outro aparelho também está conectado');
}
class Rota extends Vinculado {
  monta() {
    this.innerHTML = `<div class="trilha"><div class="ponto"><span><svg viewBox="0 0 24 24"><rect x="7" y="3" width="10" height="18" rx="2"/><path d="M11 18h2"/></svg></span><b>${tr('Outro aparelho')}</b><small class="nota"></small></div><div class="ponto"><span><svg viewBox="0 0 24 24"><rect x="4" y="5" width="16" height="11" rx="1.5"/><path d="M2 19h20"/></svg></span><b>${tr('Este computador')}</b><small class="nota"></small></div></div><button type="button" class="botao">${tr('Trazer áudio para cá')}</button><p class="nota aviso" hidden>${tr('Outro programa deste computador já cuida da troca de áudio. Em notebooks Samsung, costuma ser o Configurações Samsung. O som pode não vir sozinho, mas o botão acima funciona.')}</p>`;
    [this.outro, this.este] = this.querySelectorAll('.ponto');
    this.botao = this.querySelector('.botao');
    this.botao.onclick = () => age('trazer');
  }
  mostra(_, v) {
    const m = v.fone.multiponto, onde = ondeEsta(v), aqui = onde === AQUI, faz = m?.em_chamada ? tr('Em chamada') : m?.tocando ? tr('Tocando agora') : tr('Com o áudio');
    this.este.classList.toggle('aqui', aqui);
    this.firstChild.style.setProperty('--onde', aqui ? 1 : 0);
    this.firstChild.classList.toggle('apagada', onde === NENHUM);
    this.outro.querySelector('b').textContent = nomeDoOutro(v);
    this.outro.classList.toggle('aqui', onde === OUTRO);
    this.este.lastChild.textContent = aqui ? faz : v.fone.sincronizado ? tr('Conectado') : tr('Desconectado');
    this.outro.lastChild.textContent = onde === OUTRO ? faz : m?.dois_aparelhos ? tr('Conectado') : tr('Nenhum conectado');
    this.querySelector('.aviso').hidden = !v.troca_ocupada;
    this.botao.disabled = aqui || v.chamando;
    this.botao.textContent = v.chamando ? tr('Conectando…') : aqui ? tr('O áudio já está aqui') : tr('Trazer áudio para cá');
  }
}
customElements.define('b4-rota', Rota);
