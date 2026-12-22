import { Vinculado } from '../vinculado.js';
import { age } from '../../../nucleo/ponte.js';

const SEM_FONE = ['desconectado', 'nao_pareado', 'sem_bluetooth', 'sem_suporte', 'outra_aba'];
export function ondeEsta(v) {
  const m = v.fone.multiponto;
  if (SEM_FONE.includes(v.situacao)) return v.perto?.em_uso ? 'Outro aparelho' : 'Nenhum';
  return !m || m.aqui ? 'Este computador' : 'Outro aparelho';
}
export function notaDoLugar(v) {
  const m = v.fone.sincronizado ? v.fone.multiponto : null;
  return !m ? '' : !m.aqui ? 'Conectados nos dois. Dê play para ouvir aqui' : m.dois_aparelhos ? 'Outro aparelho também está conectado' : '';
}
class Rota extends Vinculado {
  monta() {
    this.innerHTML = `<div class="trilha"><div class="ponto"><span><svg viewBox="0 0 24 24"><rect x="7" y="3" width="10" height="18" rx="2"/><path d="M11 18h2"/></svg></span><b>Outro aparelho</b><small class="nota"></small></div><div class="ponto"><span><svg viewBox="0 0 24 24"><rect x="4" y="5" width="16" height="11" rx="1.5"/><path d="M2 19h20"/></svg></span><b>Este computador</b><small class="nota"></small></div></div><button type="button" class="botao">Trazer áudio para cá</button><p class="nota aviso" hidden>Outro programa deste computador já cuida da troca de áudio. Em notebooks Samsung, costuma ser o Configurações Samsung, e os dois não funcionam juntos.</p>`;
    [this.outro, this.este] = this.querySelectorAll('.ponto');
    this.botao = this.querySelector('.botao');
    this.botao.onclick = () => age('trazer');
  }
  mostra(_, v) {
    const m = v.fone.multiponto, onde = ondeEsta(v), aqui = onde === 'Este computador', faz = m?.em_chamada ? 'Em chamada' : m?.tocando ? 'Tocando agora' : 'Com o áudio';
    this.este.classList.toggle('aqui', aqui);
    this.firstChild.style.setProperty('--onde', aqui ? 1 : 0);
    this.outro.classList.toggle('aqui', onde === 'Outro aparelho');
    this.este.lastChild.textContent = aqui ? faz : v.fone.sincronizado ? 'Conectado' : 'Desconectado';
    this.outro.lastChild.textContent = onde === 'Outro aparelho' ? faz : m?.dois_aparelhos ? 'Conectado' : 'Nenhum conectado';
    this.querySelector('.aviso').hidden = !v.troca_ocupada;
    this.botao.disabled = aqui || v.chamando || v.troca_ocupada;
    this.botao.textContent = v.chamando ? 'Conectando…' : aqui ? 'O áudio já está aqui' : 'Trazer áudio para cá';
  }
}
customElements.define('b4-rota', Rota);
