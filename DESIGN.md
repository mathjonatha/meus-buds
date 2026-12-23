# Design system do Meus Buds

Regras para manter o app coerente. O código está em `app/ui/sistema/`. Para ver tudo funcionando, abra `catalogo.html`.

## 1. A ideia

**O ruído de fora chega até você, e o fone decide quanto passa.** As linhas do fundo mostram isso, com um efeito para cada modo (seção 3b).

O visual vem do próprio Buds4 Pro: grafite, metal escovado e a forma da haste. Há **uma** cor de destaque por vez.

## 2. Regras que não se quebram

1. **Cor só em `tokens.css`.** Nenhum outro arquivo CSS ou tela define cor. Exceções: as amostras de cor em Ajustes e os materiais do modelo 3D.
2. **Destaque é para o que está ativo ou para a ação principal.** Nunca para enfeite. Um botão `cheio` por grupo.
3. **Metal (`--aco`) só no puxador do nível.** A bateria usa a linha de carga, na cor de destaque.
4. **Todo ajuste mostra se o fone confirmou.** Quem estende `Vinculado` ganha isso pronto.
5. **Nada é escrito no fone ao abrir uma tela.** Só quando o usuário muda algo.
6. **Ação perigosa** (`perigo`) pede confirmação e explica a consequência antes.
7. Funciona com teclado, em tema claro e escuro, e com "reduzir animações" ligado.
8. **Nenhum comentário no código.**
9. **Os dois apps andam juntos.** Mudou um componente em um, muda no outro. Os equivalentes estão na seção 4b.
10. **Textos em português, curtos, sem termos técnicos** fora de Ajustes. O botão diz o que acontece: "Trazer para cá", não "OK". Só a primeira letra maiúscula.

## 3. Tokens

| Grupo | Tokens |
|---|---|
| Superfícies | `--fundo` janela, `--alto` o que flutua, `--toque` controle em repouso, `--fio` divisórias |
| Texto | `--tinta` principal, `--apagado` secundário, `--alerta` erro e bateria baixa |
| Destaque | `--cor`, `--sobre-cor` (texto por cima dela) |
| Metal | `--aco` |
| Raios | `--r-p` 8, `--r-m` 12, `--r-g` 14 |
| Texto | `--t-nota` 13, `--t-texto` 15, `--t-valor` 17, `--t-titulo` 20, `--t-numero` 52 |
| Fontes | `--fonte` e `--fonte-titulo`: Segoe UI Variable, a do Windows 11 |
| Movimento | `--mola` para o que o dedo move, `--sai` para o que aparece; `--rapido`, `--normal`, `--lento` |

Tema: `data-theme="dark|light"` na raiz, ou nada para seguir o sistema. Cor: `data-cor="pessego|gelo|rosa|aco|windows"`.

## 3b. Peças que dão identidade

**Linha de carga.** Um traço vertical fino ao lado do número, na cor de destaque, com um ponto de luz no nível. Sobe junto com o número. Carregando, uma luz percorre o traço; com pouca carga, fica em `--alerta` e o ponto pulsa. Nada de anel nem barra grossa. Alturas: 104 px no Início, 48 no painel e no estojo, 44 nos cartões.

**Ondas.** São o ruído de fora chegando aos fones. As contas são as mesmas nos dois apps (`campo/ondas.js` e `pecas/Ondas.kt`).

| Modo | O que as linhas fazem |
|---|---|
| Desligado | Passam iguais, sem cor |
| ANC | Batem em um escudo e se apagam perto dos fones |
| Ambiente | São puxadas para dentro e crescem ao chegar |
| Adaptativo | Só uma faixa atravessa, e ela passeia |

Ao trocar, o modo novo se espalha a partir dos fones em 1,25 s. Atrás dos números e do controle, as ondas somem em um halo da cor do fundo, para o texto ficar legível.

**Fones em 3D.** Lente longa de 9°, como nas fotos do produto. Cores em `materiais.js` e `Materiais.kt`, com os mesmos valores. No Android, as cores claras usam mais exposição (`clareza`). O sulco do toque é mais fraco nos fones claros.

**Estojo em 3D.** Mesma escala dos fones: 51 × 51 × 28 mm. Aro da tampa na cor do corpo, vidro fumê, interior fosco com berços em gota, canaletas com 0,5 mm de folga e pinos dourados. A tampa abre 97°. Sem marca escrita. Dentro do estojo, o fone inclina 4,5° para a haste assentar na canaleta.

**No navegador.** Mesmas telas e componentes do Windows. Some o que o navegador não faz, em vez de aparecer desligado. Sem fone, o primeiro botão é sempre o próximo passo possível. A janela flutuante mostra só bateria e modos.

**Idiomas.** Português, inglês e espanhol. O app segue o idioma do sistema até a pessoa escolher; depois vale a escolha. Sistema em outro idioma abre em inglês. No Windows e na web, a linha **Idioma** (nome e seleção, sem ícone) e o link do projeto ficam fixos no fim da coluna dos Ajustes, separados da lista por uma linha; em tela estreita, no rodapé. No Android, são os dois últimos itens da tela.

Toda frase passa por `tr("…")`, com o português como origem. As traduções ficam só em `app/ui/idiomas/en.json` e `es.json`, usadas pelos três apps. Valores entram por `{0}`, `{1}`. **Frase nova, alterada ou apagada: revisar os dois dicionários na mesma mudança.** Nas telas estreitas, conferir se o texto cabe nos três idiomas.

**Cara de aplicativo.** Na versão do Windows não há menu do botão direito, texto selecionável nem atalhos do navegador. Só os campos de digitar aceitam seleção.

**Movimento**

| Momento | Animação |
|---|---|
| Trocar de tela | Desliza para o lado da aba escolhida |
| Trocar tema ou cor | As cores passam uma para a outra em 0,32 s |
| Ajuste que depende de outro | Abre e fecha em altura (`quando`, `Quando`) |
| Níveis de cada modo | Um some enquanto o outro aparece, no mesmo lugar (classe `pilha`, `AnimatedContent`) |
| Botão, chave e puxador | Cedem ao toque |
| Áudio entre aparelhos | A luz corre pelo fio até quem ficou com o som |
| Cartão | A caixinha gira, a tampa abre, os fones saem e a bateria entra em sequência |

Tudo respeita "reduzir animações".

## 4. Componentes

Todos são elementos HTML próprios com prefixo `b4-`. **A tela só declara; o componente cuida do estado.**

| Componente | Para quê | Atributos próprios |
|---|---|---|
| `b4-segmento` | Escolher 1 entre 2 a 4 opções | `opcoes`, `grande` |
| `b4-menu` | Escolher 1 entre 5 ou mais | `opcoes` |
| `b4-chave` | Ligar e desligar | – |
| `b4-nivel` | Valor em uma escala. No formato `de`, conta de 1 a 5 e mostra as marcas | `min`, `max`, `passo`, `formato` (`de`, `lados`, `%`, `°`), `solto` |
| `b4-ciclo` | Modos que o toque longo percorre | – |
| `b4-acao` | O que um gesto ou toque faz | `solto` |
| `b4-atalho` | Gravar combinação de teclas | `acao` |
| `b4-bateria` | Nível de um fone ou do estojo | `lado` (`e`, `d`, `c`), `pequena` |
| `b4-equalizador` | Curva de nove bandas | `mini` |
| `b4-rota` | Onde está o áudio | – |
| `b4-grafico` | Histórico de bateria | `horas` |
| `b4-perfis` | Lista e edição de perfis | – |
| `b4-escuta` | Ouvir no fone o que um microfone do computador capta | – |
| `b4-campo` | Linhas do fundo | – |
| `b4-fone3d` | Fones e estojo em 3D | `cena` (`livre`, `gesto`). `gesto(n)` mostra um toque |
| `b4-pausa` | Pausar a música depois de um tempo. Estende o `b4-segmento`; não existe na web | `opcoes` |
| `b4-versao` | Número da versão e atualização, no fim dos Ajustes, logo abaixo do GitHub. Na web, "Ver novidades" ou "Recarregar" | – |

**Curvas salvas.** Ficha com três botões: usar, copiar o link e apagar. "Adicionar por link" abre `telas/curva.js`, a mesma janela que aparece quando um link é aberto. No Android, tocar na ficha abre o menu Usar, Enviar link e Apagar (`telas/Curvas.kt`).

**Ajustes deste aparelho.** Uma chave e duas escolhas que começam em "Não mudar" (`telas/daqui.js`, igual no Windows e na web; `Aparelhos.kt` no Android).

**Nome do outro aparelho.** `nomeDoOutro` (`rota.js`) e `nomeDoOutro` (`Textos.kt`). "Outro aparelho" só quando não se sabe qual é.

**Aviso de microfone.** Mesma cápsula do aviso de modo, com o microfone no lugar das barras: `--alerta` quando mudo, destaque quando ligado. No Android, aviso curto do sistema.

`recado(texto, { erro })` mostra uma mensagem breve no rodapé.

**Atributos comuns**, herdados de `componentes/vinculado.js`:

| Atributo | Significado |
|---|---|
| `campo="sirene"` | Ajuste guardado no **fone**. Fica indisponível sem conexão |
| `config="postura"` | Preferência guardada no **computador** |
| `quando="amb_ligado"` | Só aparece se for verdadeiro. Aceita `modo=1,3`, `config.postura` e dois juntos com `&` |
| `titulo`, `descricao` | Rótulo e explicação curta |

Exemplo completo, sem nenhum JavaScript:

```html
<b4-chave campo="conversa" titulo="Detectar minha voz" descricao="Abre o som ambiente quando você fala"></b4-chave>
<b4-segmento campo="conversa_tempo" quando="conversa" opcoes="tempos" titulo="Voltar depois de"></b4-segmento>
```

**Classes simples:** `botao`, `botao cheio`, `botao perigo`, `elo`, `icone`, `linha` + `rotulo`, `topo`, `duas`, `nota`, `valor`, `apagado`.

**Onde a lista abre.** Sempre junto do valor tocado, alinhada à mesma borda direita, com o item atual na cor de destaque ou com o sinal de certo. Se não couber embaixo, abre para cima. Nunca do lado contrário ao toque. Windows e web: `::picker(select)` em `menu.css`; Android: `Escolha` em `pecas/Linha.kt`.

**Menus:** todo `<select>` já nasce estilizado por `menu/menu.css`, inclusive a lista aberta. Nunca crie um menu com `div`.

Dentro de `.duas`, `b4-nivel` e `b4-ciclo` se arrumam em duas linhas quando a coluna fica estreita.

## 4b. Equivalentes no Android

| Windows | Android (`pecas/`, salvo indicação) |
|---|---|
| `b4-segmento` | `Segmento` |
| `b4-nivel` | `Nivel` (`deCinco` para "3 de 5") |
| `b4-chave`, `b4-menu` | `Chave`, `Escolha` |
| `b4-ciclo`, fichas do equalizador e dos toques | `Ficha` dentro de `Fileira`, que esmaece nas bordas e leva a escolhida ao centro |
| `b4-bateria`, `.carga` | `Carga` e `Porcento`; no widget e na notificação, `DesenhoDaCarga` |
| `b4-campo` | `Linhas` e `Ondas` |
| `b4-rota` | `Rota` |
| `b4-equalizador` | `Equalizador` |
| `b4-pausa` | `telas/PausarAMusica` |
| Barras do modo (`desenho/barras.rs`) | `Barras` |
| `b4-fone3d` | `tresd/Fone3d` com `Controle3d(deLado, afasta)` |
| `.demonstra`, em Controles | `telas/Demonstracao` |
| Rolagem da tela | `Rolavel`: o conteúdo passa por baixo da barra de status e esmaece |

## 4c. Fora da janela

| Peça | O que tem |
|---|---|
| **Painel da bandeja** (`painel.html`) | Fones, onde está o som, três baterias, modo e nível, perfil, equalizador, música, microfone, "Trazer para cá" e "Abrir app". 412 × 520 |
| **Cartão** (`cartao.html`, `popup/`) | Conectado, por perto, bateria acabando, estojo com pouca carga, carga completa, sem resposta, postura, atualização pronta e app atualizado. Um cartão mostra só os níveis que trouxe |
| **Cápsula do modo** (`letreiro.rs`, `popup/JanelaLetreiro`) | Modo que entrou, com as barras. No Android, mostra também "Perfil {nome}" |
| **Notificação do Android** (`QuadroDaNotificacao`) | Fones que giram a cada 5 s, ondas do modo atual, três baterias, os quatro modos e "Trazer para cá" quando o som está fora. Segue o tema do sistema |
| **Widgets** (`widget/`) | Seis: Completo, Bateria, Modo de ruído, Perfis, Música e som, e Botão (uma ação ou perfil à escolha). Seguem o tema do app e mudam de conteúdo com o tamanho (`nucleo/Widgets.kt`), sem esticar. Toque de 48 dp |
| **Notificação discreta** | Uma linha: modo e bateria, sem som |

## 5. Organização

```
app/ui/
  index.html, painel.html, cartao.html   as três janelas
  catalogo.html                          componentes lado a lado
  sistema/                               design system
    tokens.css, base.css, sistema.css, sistema.js
    componentes/<nome>/<nome>.css + .js
  nucleo/                                sem aparência
    ponte.js        fala com o Rust ou com o simulador
    loja.js         o estado, única cópia
    aparencia.js    aplica tema e cor
    textos.js       nomes e listas de opções
    simulador.js    dados de exemplo para o navegador
  telas/                                 uma tela por arquivo
```

Uma tela exporta `html` e, se precisar, `liga(el)`, que devolve a função de limpeza.

## 6. Receitas

**Novo ajuste do fone**
1. `Comando` em `nucleo/protocolo/src/comando/mod.rs`, com o byte e um teste.
2. Campo em `estado/ajustes.rs`, leitura em `estado/status.rs`, confirmação em `estado/confirmado.rs`.
3. Nome em `comando/por_nome.rs` e em `comando/diferenca.rs` (para "desfazer tudo").
4. Uma linha na tela: `<b4-chave campo="…">`. E o valor de exemplo no `simulador.js`.

**Nova preferência do app:** campo e valor padrão em `src-tauri/src/config/mod.rs`, uma linha na tela com `config="…"` e o valor no `simulador.js`.

**Nova ação:** um caso em `src-tauri/src/motor/acoes.rs` e um item em `ACOES` (`nucleo/textos.js`). Passa a valer em gestos, toques, atalhos e voz.

**Novo aviso:** variante em `motor/cartoes.rs`, texto em `integracao/avisos.rs` (Windows) e em `TIPOS` (`telas/cartao.js`).

**Novo componente:** pasta em `componentes/`, estende `Vinculado`, entra em `sistema.css` e `sistema.js`, ganha um exemplo em `telas/catalogo.js` e uma linha na seção 4.

## 7. Conferir antes de concluir

- [ ] Nenhuma cor fora de `tokens.css`
- [ ] Tema claro e escuro, janela larga e com 480 px
- [ ] Só com o teclado
- [ ] Sem fone conectado
- [ ] O que o fone recusa volta ao valor anterior

## Tablet e telas largas (Android)

Abaixo de 600 dp nada muda: é o desenho do celular.

| Largura | Menu | Início | Demais telas |
|---|---|---|---|
| Até 599 dp | Embaixo | Uma coluna | Uma coluna |
| 600 a 899 dp (tablet em pé) | Embaixo, como no celular | Uma coluna, fones 30% maiores | Uma coluna, até 640 dp |
| 900 dp ou mais (tablet deitado) | Na lateral | Fones à esquerda, comandos à direita | Duas colunas equilibradas pela altura |

- Em pé, o menu na lateral ficou estranho e foi recusado: só deitado.
- Com o menu na lateral, as ondas somem aos poucos nas pontas, sem corte seco.
- As baterias nunca passam de 520 dp de largura: ficam perto dos fones.
- O cartão de conexão tem 460 dp e fica no centro, embaixo.
- Os textos dizem "tablet" no lugar de "celular", e o desenho do áudio usa um ícone de tablet.
- Código: `visual/Tela.kt` (larguras e nome do aparelho), `pecas/DuasColunas.kt`, `telas/Casa.kt` e `telas/Inicio.kt`.
- As colunas são divididas uma vez, na abertura da tela. Assim uma seção não pula de lado quando outra abre.

## Aviso de modo e barras (Windows e Android)

- Cápsula de 60 px de altura, embaixo e no centro, acima do aviso de volume. Fundo `--alto`, borda `--fio`, sombra leve.
- **Barras do modo:** cinco traços que resumem o que acontece com o ruído. Desligado: pontos iguais. ANC: alto nas pontas, quase nada no meio. Ambiente: cresce no meio. Adaptativo: irregular. Mudam de uma forma para a outra em 0,38 s.
- As mesmas barras são o ícone do modo na miniatura da barra de tarefas.
- Entra em 0,22 s subindo 16 px, fica 1,7 s e some em 0,2 s. Com animações reduzidas, só aparece e some.
- No Android, a cápsula recebe toque e fecha com ele: uma janela por cima, opaca e sem toque, bloquearia o app de baixo.
- Valores em `app/nucleo/windows/src/desenho/barras.rs` e `letreiro.rs`; cores em `integracao/letreiro.rs`, iguais às de `tokens.css`.
