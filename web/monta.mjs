import { execFileSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { cpSync, mkdirSync, readdirSync, readFileSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { join, relative, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

const WEB = fileURLToPath(new URL('.', import.meta.url)), UI = resolve(WEB, '../app/ui'), APP = resolve(WEB, '../app');
const SAIDA = resolve(process.argv[2] ?? join(WEB, 'pronto')), ALVO = 'wasm32-unknown-unknown';
const FORA = ['catalogo.html', 'comparar.html', 'painel.html', 'cartao.html', 'instalador.html', 'telas/instalador.js', 'telas/instalador.css', 'desinstalador.html', 'telas/desinstalador.js', 'telas/janela_de_instalar.js', 'index.html', 'nucleo/cara_de_app.js', 'telas/catalogo.js', 'telas/inteligencia.js', 'telas/automatico.js', 'telas/painel.js', 'telas/painel.css', 'telas/cartao.js', 'telas/cartao.css'];
const nome = (raiz, a) => relative(raiz, a).split(sep).join('/');

rmSync(SAIDA, { recursive: true, force: true }); mkdirSync(SAIDA, { recursive: true });
cpSync(UI, SAIDA, { recursive: true, filter: a => !FORA.includes(nome(UI, a)) });
for (const a of readdirSync(WEB)) if (!['monta.mjs', 'pronto', 'testes'].includes(a)) cpSync(join(WEB, a), join(SAIDA, a), { recursive: true });

execFileSync('cargo', ['build', '--release', '-p', 'b4-web', '--target', ALVO], { cwd: APP, stdio: 'inherit' });
const { target_directory } = JSON.parse(execFileSync('cargo', ['metadata', '--format-version', '1', '--no-deps'], { cwd: APP }));
cpSync(join(target_directory, ALVO, 'release/b4_web.wasm'), join(SAIDA, 'protocolo.wasm'));

const versao = /^version = "([^"]+)"/m.exec(readFileSync(join(APP, 'Cargo.toml'), 'utf8'))[1];
for (const a of ['motor/versao.js', 'nucleo/simulador.js']) writeFileSync(join(SAIDA, a), readFileSync(join(SAIDA, a), 'utf8').replace("'0.0.0'", `'${versao}'`));

const todos = p => readdirSync(p).flatMap(a => statSync(join(p, a)).isDirectory() ? todos(join(p, a)) : [join(p, a)]);
const lista = todos(SAIDA).filter(a => !/trabalhador\.js$|\.md$|LICENSE$|\.m4a$/.test(a)).sort(), soma = createHash('sha256');
const guardados = lista.map(a => {
  const conteudo = readFileSync(a), n = nome(SAIDA, a), marca = createHash('sha256').update(conteudo).digest('hex').slice(0, 12);
  soma.update(n).update(conteudo);
  return `${n === 'index.html' ? './' : n}?v=${marca}`;
});
const t = join(SAIDA, 'trabalhador.js');
writeFileSync(t, readFileSync(t, 'utf8').replace('__VERSAO__', 'meus-buds-pagina-' + soma.digest('hex').slice(0, 12)).replace('__ARQUIVOS__', JSON.stringify(guardados)));
writeFileSync(join(SAIDA, '.nojekyll'), '');
console.log(lista.length, 'arquivos,', Math.round(lista.reduce((n, a) => n + statSync(a).size, 0) / 1024), 'KB em', SAIDA);
