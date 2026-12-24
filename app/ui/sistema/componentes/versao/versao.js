import { Vinculado } from '../vinculado.js';
import { $ } from '../../../nucleo/dom.js';
import { age } from '../../../nucleo/ponte.js';
import { WEB } from '../../../nucleo/plataforma.js';
import { novidadesDe } from '../../../nucleo/projeto.js';
import { tr } from '../../../nucleo/idioma.js';

const FASES = {
  parada: () => [tr('Verificar atualização'), () => age('verificar_atualizacao')],
  procurando: () => [tr('Procurando…')],
  em_dia: () => [tr('Está atualizado'), () => age('verificar_atualizacao')],
  baixando: a => [tr('Baixando, {0}%', a.porcento)],
  pronta: a => [tr('Atualizar para {0}', a.versao), () => pergunta(a.versao)],
  instalando: () => [tr('Instalando…')],
  no_github: a => [tr('Baixar pelo GitHub'), () => age(novidadesDe(a.versao))],
  falhou: () => [tr('Tentar de novo'), () => age('verificar_atualizacao')],
};

function pergunta(versao) {
  const d = document.createElement('dialog');
  d.innerHTML = `<h1>${tr('Versão {0} pronta', versao)}</h1><p>${tr('O app fecha por alguns segundos e volta sozinho.')}</p>
    <div class="fim"><button type="button" class="elo novidades">${tr('Ver novidades')}</button><button type="button" class="botao depois">${tr('Depois')}</button><button type="button" class="botao cheio agora">${tr('Atualizar agora')}</button></div>`;
  document.body.append(d);
  $('.novidades', d).onclick = () => age(novidadesDe(versao));
  $('.depois', d).onclick = () => d.close();
  $('.agora', d).onclick = () => { age('atualizar'); d.close(); };
  d.onclose = () => d.remove();
  d.showModal();
}

class Versao extends Vinculado {
  monta() {
    this.innerHTML = `<button type="button" class="cartaz"><svg viewBox="0 0 24 24"><path d="M19.500 12a7.500 7.500 0 1 1-2.200-5.300M19.500 4v4h-4"/></svg><span><b></b><small></small></span></button>`;
    [this.botao, this.nome, this.nota] = ['button', 'b', 'small'].map(s => $(s, this));
    this.botao.onclick = () => this.faz?.();
    const guarda = WEB && navigator.serviceWorker;
    if (guarda?.controller) guarda.addEventListener('controllerchange', () => { this.velha = true; this.recebe(this.visao); });
  }
  mostra(_, v) {
    this.hidden = !v.versao;
    this.nome.textContent = tr('Versão {0}', v.versao);
    const [texto, faz] = !WEB ? FASES[v.atualizacao.fase](v.atualizacao) : this.velha ? [tr('Recarregar'), () => location.reload()] : [tr('Ver novidades'), () => age(novidadesDe())];
    this.nota.textContent = texto;
    this.faz = faz;
    this.botao.setAttribute('aria-disabled', !faz);
  }
}
customElements.define('b4-versao', Versao);
