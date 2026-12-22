import './telas/janela.js';
import { $ } from './nucleo/dom.js';
import { age, noApp } from './nucleo/ponte.js';

const flutuante = $('#flutuante');
flutuante.hidden = !('documentPictureInPicture' in window);
flutuante.onclick = () => age('painel');
$('.demonstracao').hidden = noApp;
$('.demonstracao button').onclick = () => age('sair_demonstracao');
if ('serviceWorker' in navigator && !new URLSearchParams(location.search).has('sem-guardar')) navigator.serviceWorker.register('trabalhador.js').catch(e => console.warn('sem uso fora da internet', e));
