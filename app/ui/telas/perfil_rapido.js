import { nomeDoPerfil } from '../nucleo/textos.js';
import { age } from '../nucleo/ponte.js';
import { opcoesHtml } from '../sistema/componentes/menu/menu.js';
import { tr } from '../nucleo/idioma.js';

export function ligaPerfil(lista) {
  let antes = '';
  lista.onchange = () => age('perfil:' + lista.value);
  return v => {
    const nomes = v.config.perfis.map(p => p.nome), chave = JSON.stringify(nomes);
    if (chave !== antes) { antes = chave; lista.innerHTML = opcoesHtml([['', tr('Automático')], ...nomes.map(n => [n, nomeDoPerfil(n)])]); }
    if (!lista.matches(':open')) lista.value = v.perfil_fixo ? v.perfil : '';
    lista.disabled = !v.fone.sincronizado || !nomes.length;
    lista.options[0].textContent = !nomes.length ? tr('Nenhum criado') : v.perfil && !v.perfil_fixo ? tr('Automático: {0}', nomeDoPerfil(v.perfil)) : tr('Automático');
  };
}
