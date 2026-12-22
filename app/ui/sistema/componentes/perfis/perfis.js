import { Vinculado } from '../vinculado.js';
import { $, $$, seguro } from '../../../nucleo/dom.js';
import { configura } from '../../../nucleo/loja.js';
import { age, chama } from '../../../nucleo/ponte.js';
import { WEB } from '../../../nucleo/plataforma.js';
import { EQ, LISTAS, MODOS, nomeDe } from '../../../nucleo/textos.js';
import { opcoesHtml } from '../menu/menu.js';

const NADA = ['', 'Não mudar'], LIGA = [NADA, ['true', 'Ligar'], ['false', 'Desligar']];
const CAMPOS = [
  ['modo', 'Modo de ruído', [NADA, ...MODOS]],
  ['eq', 'Equalizador', [NADA, ...EQ]],
  ['conversa', 'Detectar minha voz', LIGA],
  ['propria_voz', 'Ouvir minha voz em chamadas', LIGA],
  ['baixa_latencia', 'Baixa latência', LIGA],
];
const semExe = p => p.replace(/\.exe$/, '');
const le = s => s === '' ? undefined : JSON.parse(s);

function resumo(p) {
  const a = p.ajustes, partes = [a.modo != null && nomeDe(MODOS, a.modo), a.eq != null && `equalizador ${nomeDe(EQ, a.eq)}`, a.conversa != null && `detectar voz ${a.conversa ? 'ligado' : 'desligado'}`, a.propria_voz && 'ouvir minha voz', a.baixa_latencia && 'baixa latência'].filter(Boolean);
  const texto = partes.join(', ') || 'nada muda';
  return WEB ? texto[0].toUpperCase() + texto.slice(1) : `${p.programas.map(semExe).join(', ') || 'Nenhum programa'}: ${texto}`;
}

class Perfis extends Vinculado {
  monta() {
    this.innerHTML = `<div class="topo"><h1>${WEB ? 'Perfis' : 'Perfis por aplicativo'}</h1><button type="button" class="botao novo"><svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg>Novo perfil</button></div><div class="lista"></div><dialog></dialog>`;
    [this.lista, this.dialogo] = ['.lista', 'dialog'].map(s => $(s, this));
    $('.novo', this).onclick = () => this.edita(-1);
    this.lista.onclick = e => {
      const { edita, usa } = e.target.dataset;
      if (edita) this.edita(+edita);
      if (usa) age('perfil:' + (this.perfis[usa].nome === this.visao.perfil ? '' : this.perfis[usa].nome));
    };
    this.lista.onchange = e => { const i = +e.target.dataset.liga; this.salva(this.perfis.map((p, k) => k === i ? { ...p, ativo: e.target.checked } : p)); };
  }
  salva(perfis) { configura({ perfis }); }
  mostra(_, v) {
    this.perfis = v.config.perfis;
    const chave = JSON.stringify(this.perfis) + v.perfil + v.perfil_fixo + v.fone.sincronizado;
    if (chave === this.antes) return;
    this.antes = chave;
    this.lista.innerHTML = this.perfis.map((p, i) => `<div class="perfil"><button type="button" class="elo" data-edita="${i}">${seguro(p.nome)}</button><p>${seguro(resumo(p))}</p><button type="button" class="elo" data-usa="${i}" ${!v.fone.sincronizado || (v.perfil === p.nome && !v.perfil_fixo) ? 'disabled' : ''}>${v.perfil !== p.nome ? 'Usar agora' : v.perfil_fixo ? 'Parar de usar' : 'Em uso'}</button>${WEB ? '' : `<input type="checkbox" role="switch" class="chave" data-liga="${i}" aria-label="Ativar sozinho o perfil ${seguro(p.nome)}" ${p.ativo ? 'checked' : ''}>`}</div>`).join('') || '<p class="nota">Nenhum perfil. Crie um para mudar vários ajustes de uma vez.</p>';
  }
  async edita(i) {
    const p = structuredClone(this.perfis[i] ?? { nome: '', programas: [], quando: 'na_frente', ativo: true, ajustes: {} }), d = this.dialogo;
    const abertos = await chama('programas');
    d.innerHTML = `<h1>${i < 0 ? 'Novo perfil' : 'Editar perfil'}</h1><form method="dialog">
      <div class="linha"><label class="rotulo" for="p-nome">Nome</label><input type="text" id="p-nome" maxlength="24" required style="width:220px"></div>
      <div class="so-no-app" ${WEB ? 'hidden' : ''}><div class="linha"><span class="rotulo">Programas</span><div class="fichas"></div></div>
      <div class="linha"><span class="rotulo"></span><select id="p-mais" aria-label="Adicionar programa">${opcoesHtml([['', 'Adicionar programa…'], ...abertos.map(a => [a.exe, `${semExe(a.exe)} (${a.titulo.slice(0, 34)})`]), ['?', 'Escolher no computador…']])}</select></div>
      <div class="linha"><span class="rotulo">Vale quando o programa</span><select id="p-quando" aria-label="Quando">${opcoesHtml(LISTAS.quando)}</select></div></div>
      ${CAMPOS.map(([c, t, o]) => `<div class="linha"><span class="rotulo">${t}</span><select data-c="${c}" aria-label="${t}">${opcoesHtml(o)}</select></div>`).join('')}
      <div class="fim">${i < 0 ? '' : '<button type="button" class="elo apaga">Apagar perfil</button>'}<button type="button" class="botao cancela">Cancelar</button><button class="botao cheio">Salvar</button></div></form>`;
    const nome = $('#p-nome', d), mais = $('#p-mais', d), quando = $('#p-quando', d), fichas = $('.fichas', d);
    nome.value = p.nome; quando.value = p.quando;
    $$('[data-c]', d).forEach(s => { s.value = String(p.ajustes[s.dataset.c] ?? ''); });
    const pinta = () => { fichas.innerHTML = p.programas.map((x, k) => `<span>${seguro(semExe(x))}<button type="button" data-k="${k}" aria-label="Tirar ${seguro(x)}">✕</button></span>`).join('') || '<small class="nota">Escolha abaixo</small>'; };
    pinta();
    fichas.onclick = e => { if (e.target.dataset.k) { p.programas.splice(+e.target.dataset.k, 1); pinta(); } };
    mais.onchange = async () => {
      let x = mais.value; mais.value = '';
      if (x === '?') x = (await chama('escolher_programa'))?.split('\\').pop().toLowerCase();
      if (x && !p.programas.includes(x)) { p.programas.push(x); pinta(); }
    };
    $('.cancela', d).onclick = () => d.close();
    const apaga = $('.apaga', d);
    if (apaga) apaga.onclick = () => { this.salva(this.perfis.filter((_, k) => k !== i)); d.close(); };
    $('form', d).onsubmit = e => {
      const n = nome.value.trim();
      if (this.perfis.some((q, k) => k !== i && q.nome === n)) { e.preventDefault(); nome.setCustomValidity('Já existe um perfil com esse nome'); nome.reportValidity(); nome.oninput = () => nome.setCustomValidity(''); return; }
      const ajustes = {};
      $$('[data-c]', d).forEach(s => { const x = le(s.value); if (x !== undefined) ajustes[s.dataset.c] = x; });
      for (const k in p.ajustes) if (!CAMPOS.some(([c]) => c === k)) ajustes[k] = p.ajustes[k];
      const novo = { ...p, nome: n, quando: quando.value, ajustes };
      this.salva(i < 0 ? [...this.perfis, novo] : this.perfis.map((q, k) => k === i ? novo : q));
    };
    d.showModal();
  }
}
customElements.define('b4-perfis', Perfis);
