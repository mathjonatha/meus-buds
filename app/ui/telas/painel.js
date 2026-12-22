import '../sistema/sistema.js';
import { corDoFone } from '../nucleo/aparencia.js';
import { $, $$ } from '../nucleo/dom.js';
import { ouve } from '../nucleo/loja.js';
import { age, escuta, janela } from '../nucleo/ponte.js';
import { ondeEsta } from '../sistema/componentes/rota/rota.js';
import { opcoesHtml } from '../sistema/componentes/menu/menu.js';

const folha = $('.folha'), perfil = $('#perfil');

function abre() {
  folha.classList.remove('abre', 'assentada'); void folha.offsetWidth; folha.classList.add('abre');
  setTimeout(() => { folha.classList.remove('abre'); folha.classList.add('assentada'); }, 620);
}
$$('[data-acao]').forEach(b => { b.onclick = () => age(b.dataset.acao); });
$('#trazer').onclick = () => age(document.body.classList.contains('ligado') ? 'trazer' : 'conectar');
$('#abrir').onclick = () => { janela('principal'); janela('fechar'); };
$('#ajustes').onclick = () => { janela('ajustes'); janela('fechar'); };
perfil.onchange = () => age('perfil:' + perfil.value);
addEventListener('keydown', e => { if (e.key === 'Escape' && !document.querySelector('select:open')) janela('fechar'); });

let lista = '';
ouve(v => {
  const ligado = v.fone.sincronizado, onde = ondeEsta(v), aqui = onde === 'Este computador', t = v.tocando;
  document.body.classList.toggle('ligado', ligado);
  $('#nome').textContent = v.nome.replace(/^Galaxy /, '');
  $('#foto').src = `img/${corDoFone(v)}-e.png`;
  $('#host').textContent = !ligado ? v.perto ? 'Por perto, sem conexão' : 'Desconectado' : aqui ? 'Som neste computador' : 'Conectado. Som no outro aparelho';
  $('#sem-ruido').style.opacity = !ligado || !v.fone.ajustes.modo ? 1 : 0;
  $('#sem-ruido').textContent = ligado ? 'Sem controle de ruído' : 'Conecte para mudar o som';
  $('#faixa').textContent = t ? [t.titulo, t.artista].filter(Boolean).join(', ') : 'Nada tocando';
  $('#toca').setAttribute('d', t?.tocando ? 'M9 6v12M15 6v12' : 'm8 5 11 7-11 7z');
  $$('.midia .icone:not(#mic)').forEach(b => { b.disabled = !t; });
  $('#mic').setAttribute('aria-pressed', Boolean(v.microfone_mudo));
  $('#mic').hidden = v.microfone_mudo == null;

  const nomes = v.config.perfis.map(p => p.nome), chave = JSON.stringify(nomes);
  if (chave !== lista) { lista = chave; perfil.innerHTML = opcoesHtml([['', 'Automático'], ...nomes.map(n => [n, n])]); }
  if (!perfil.matches(':open')) perfil.value = v.perfil_fixo ? v.perfil : '';
  perfil.disabled = !ligado || !nomes.length;
  if (!nomes.length) perfil.options[0].textContent = 'Nenhum criado';
  else perfil.options[0].textContent = v.perfil && !v.perfil_fixo ? `Automático: ${v.perfil}` : 'Automático';

  const b = $('#trazer');
  b.disabled = ligado && aqui || v.chamando;
  b.textContent = v.chamando ? 'Conectando…' : !ligado ? 'Conectar' : aqui ? 'O som já está aqui' : 'Trazer para cá';
});
escuta('abriu', abre);
abre();
setTimeout(() => janela('pronta'));
