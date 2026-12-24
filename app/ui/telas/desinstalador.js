import { $ } from '../nucleo/dom.js';
import { chama, escuta, janela } from '../nucleo/ponte.js';
import { tr } from '../nucleo/idioma.js';
import { botao, casa, chega, espera, fase, guarda, progresso } from './janela_de_instalar.js';

const apaga = $('.opcao input');

async function desinstala() {
  progresso(0); fase('desinstala', tr('Desinstalando…'));
  const [ok] = await Promise.all([chama('desinstalar', { preferencias: apaga.checked }), guarda()]);
  if (!ok) { fase('erro', tr('Não foi possível desinstalar.'), tr('Tentar de novo')); return chega(true); }
  progresso(100); await espera(520);
  fase('pronto', tr('Desinstalado. Até a próxima!'), tr('Fechar'));
  botao.classList.replace('perigo', 'cheio');
  botao.onclick = () => janela('fechar');
}

$('.fecha').onclick = () => janela('fechar');
botao.onclick = desinstala;
await escuta('progresso', progresso);
fase('inicio', tr('Os fones continuam pareados com o computador.'), tr('Desinstalar'));
chega(true);
janela('pronta');
