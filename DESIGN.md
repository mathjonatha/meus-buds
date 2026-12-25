# Design system do Meus Buds

Regras para manter o app coerente. O código está em `app/ui/sistema/`. Para ver tudo funcionando, abra `catalogo.html`.

## 1. A ideia

**O ruído de fora chega até você, e o fone decide quanto passa.** As linhas do fundo mostram isso, com um efeito para cada modo (seção 3b).

O visual vem do próprio Buds4 Pro: grafite, metal escovado e a forma da haste. Há **uma** cor de destaque por vez.

## 2. Regras que não se quebram

1. **Cor só em `tokens.css`.** Nenhum outro arquivo CSS ou tela define cor. Exceções: as amostras de cor em Ajustes e os materiais do modelo 3D.
2. **Destaque é para o que está ativo ou para a ação principal.** Nunca para enfeite. Um botão `cheio` por grupo.
3. **Toda barra é uma linha de luz.** Bateria e nível usam o mesmo desenho: linha fina, cor que nasce apagada e um ponto brilhante no valor. Sem puxador vertical nem metal, nos três apps.
4. **Todo ajuste mostra se o fone confirmou, em um lugar só:** ao lado do nome do fone, no topo da janela. Nada de "✓" ao lado da opção, nem em listas ou outras telas. Enquanto envia, o título da opção fica mais claro; se falhar, a linha treme e volta.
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
| Raios | `--r-p` 8, `--r-m` 12, `--r-g` 14 |
| Texto | `--t-nota` 13, `--t-texto` 15, `--t-valor` 17, `--t-titulo` 20, `--t-pagina` 26, `--t-numero` 52 |
| Fontes | `--fonte` e `--fonte-titulo`: Segoe UI Variable, a do Windows 11 |
| Movimento | `--mola` para o que o dedo move, `--sai` para o que aparece; `--rapido`, `--normal`, `--lento` |

Tema: `data-theme="dark|light"` na raiz, ou nada para seguir o sistema. Cor: `data-cor="pessego|gelo|rosa|aco|windows"`.

## 3b. Peças que dão identidade

**Linha de carga.** Um traço vertical fino ao lado do número, na cor de destaque, com um ponto de luz no nível. Sobe junto com o número. Carregando, uma luz percorre o traço; com pouca carga, fica em `--alerta` e o ponto pulsa. Nada de anel nem barra grossa. Alturas: 104 px no Início, 48 no painel e no estojo, 44 nos cartões.

**Linha de nível.** A linha de carga deitada, para arrastar. Vale para todo ajuste de escala. Linha de 4 dp em `--toque`; a parte cheia vai de 10% da cor até a cor inteira; no valor, um ponto de 14 dp com brilho em volta (50% da cor, até 2,6 vezes o raio). Ao arrastar, o ponto cresce 16%. No balanço, a luz nasce no centro. Com até cinco passos, marcas de 1 dp mostram só os que faltam. Área de toque de 28 dp ou mais. Android: `pecas/Nivel.kt`; Windows e web: `componentes/nivel/`.

**Menu principal** (escolhido pelo usuário em 25/12, entre cinco opções). O mesmo nos três apps: ícone, nome embaixo e, no item atual, o fundo em `--cor` com o ícone em `--sobre-cor`. **No computador, o topo é transparente:** as ondas do Início passam por trás dele. Nunca pôr fundo no topo. No celular, a barra fica embaixo, no tom do fundo.

**Chave e marcadores** (escolhidos pelo usuário em 25/12, entre três opções de cada). Acendem com a mesma luz das barras (`--luz`).
- **Chave:** cápsula cheia de 48 × 26. Desligada, em `--toque`, com a bolinha apagada à esquerda. Ligada, a luz enche a cápsula da esquerda para a direita e a bolinha brilha, com um aro de `--fundo` em volta.
- **Marcador único:** anel com a bolinha de luz dentro. Só para opções **à mostra na tela** em que vale **uma**.
- **Marcador múltiplo:** quadrado de cantos arredondados que se enche de cor enquanto o visto se desenha. Só quando dá para marcar **várias**.
- **Lista que abre (drop) nunca leva marcador** (`b4-menu`, `b4-procura`, `Escolha`, `EscolhaComBusca`): ela já é de escolha única, e o item atual colorido basta. Regra do usuário, 25/12.
- **Nunca usar o checkbox do navegador nem o do sistema.** Um teste confere.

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

**Idiomas.** Português, inglês e espanhol. O app segue o idioma do sistema até a pessoa escolher; depois vale a escolha. Sistema em outro idioma abre em inglês. Nos três, Idioma fica sozinho no fim da lista de Ajustes, fora dos grupos, para ser achado por quem abriu o app na língua errada; e o projeto e a versão ficam no fim de Ajustes > Sobre.

Toda frase passa por `tr("…")`, com o português como origem. As traduções ficam só em `app/ui/idiomas/en.json` e `es.json`, usadas pelos três apps. Valores entram por `{0}`, `{1}`. **Frase nova, alterada ou apagada: revisar os dois dicionários na mesma mudança.** Nas telas estreitas, conferir se o texto cabe nos três idiomas.

**Cara de aplicativo.** Na versão do Windows não há menu do botão direito, texto selecionável nem atalhos do navegador. Só os campos de digitar aceitam seleção.

**Movimento**

| Momento | Animação |
|---|---|
| Trocar de tela | Desliza para o lado da aba escolhida |
| Trocar tema ou cor | As cores passam uma para a outra em 0,32 s |
| Ajuste que depende de outro | Abre e fecha em altura (`quando`, `Quando`). Só depois de meio segundo com a página aberta (`assentada`): ao abrir, nada cresce |
| Níveis de cada modo | Um some enquanto o outro aparece, no mesmo lugar (classe `pilha`, `AnimatedContent`) |
| Botão, chave e puxador | Cedem ao toque |
| Áudio entre aparelhos | A luz corre pelo fio até quem ficou com o som |
| Cartão | A caixinha gira, a tampa abre, os fones saem e a bateria entra em sequência |

Tudo respeita "reduzir animações".

## 4. Componentes

Todos são elementos HTML próprios com prefixo `b4-`. **A tela só declara; o componente cuida do estado.**

| Componente | Para quê | Atributos próprios |
|---|---|---|
| `b4-abas` | Menu principal: ícone em um fundo colorido e o nome embaixo. No Android, `NavigationBar` e `NavigationRail`, com os mesmos ícones | `itens` |
| `b4-segmento` | Só o modo de ruído | `opcoes`, `grande` |
| `b4-menu` | Escolher 1 opção, com qualquer quantidade | `opcoes`; `amostra` mostra a bolinha da cor |
| `b4-procura` | Escolher 1 opção em lista longa, com campo de busca. A lista entra por `opcoes`, a escolha por `valor`, e avisa com `change`. A busca ignora acentos, espaços e hifens. No Android, `EscolhaComBusca`, em uma folha | `titulo`, `dica` |
| `b4-chave` | Ligar e desligar | – |
| `b4-marcas` | Marcar opções **à mostra na tela**, uma por linha: várias (guarda a lista) ou, com `unica`, uma só. No Android, uma `Marca` por item | `opcoes`, `unica` |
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
| `b4-pausa` | Pausar a música depois de um tempo. Estende o `b4-menu`; não existe na web | `opcoes` |
| `b4-versao` | Número da versão e atualização, no fim de Sobre, logo abaixo do GitHub. Na web, "Ver novidades" ou "Recarregar" | – |

**Curvas salvas.** Ficha com três botões: usar, copiar o link e apagar. "Adicionar por link" abre `telas/curva.js`, a mesma janela que aparece quando um link é aberto. No Android, tocar na ficha abre o menu Usar, Enviar link e Apagar (`telas/Curvas.kt`).

**Ajustes deste aparelho.** Uma chave e duas escolhas que começam em "Não mudar" (`telas/daqui.js`, igual no Windows e na web; `Troca.kt` no Android).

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
<b4-menu campo="conversa_tempo" quando="conversa" opcoes="tempos" titulo="Voltar depois de"></b4-menu>
```

**Classes simples:** `botao`, `botao cheio`, `botao perigo`, `elo`, `icone`, `linha` + `rotulo`, `topo`, `duas`, `nota`, `valor`, `apagado`.

**Onde a lista abre.** Sempre junto do valor tocado, alinhada à mesma borda direita, com o item atual na cor de destaque. Se não couber embaixo, abre para cima. Nunca do lado contrário ao toque. Windows e web: `::picker(select)` em `menu.css`; Android: `Escolha` em `pecas/Linha.kt`.

**Menus:** todo `<select>` já nasce estilizado por `menu/menu.css`, inclusive a lista aberta. Nunca crie um menu com `div`.

Dentro de `.duas`, `b4-nivel` e `b4-ciclo` se arrumam em duas linhas quando a coluna fica estreita.

## 4b. Equivalentes no Android

| Windows | Android (`pecas/`, salvo indicação) |
|---|---|
| `b4-segmento` | `Segmento` |
| `b4-nivel` | `Nivel` (`deCinco` para "3 de 5") |
| `b4-chave`, `b4-menu` | `Chave` (desenho em `Interruptor`), `Escolha` |
| `b4-ciclo` e fichas dos toques | `Ficha` dentro de `Fileira`, que esmaece nas bordas e leva a escolhida ao centro |
| `b4-bateria`, `.carga` | `Carga` e `Porcento`; no widget e na notificação, `DesenhoDaCarga` |
| `b4-campo` | `Linhas` e `Ondas` |
| `b4-rota` | `Rota` |
| `b4-equalizador` | `Equalizador` |
| `b4-pausa` | `telas/PausarAMusica` |
| Barras do modo (`desenho/barras.rs`) | `Barras` |
| `b4-fone3d` | `tresd/Fone3d` com `Controle3d(deLado, afasta)` |
| `.demonstra`, em Controles | `telas/Demonstracao` |
| `telas/paginas.js` | `Grupo`, `Entrada` e `Cabecalho`: listas que abrem páginas, ver 4b-2 |
| Rolagem da tela | `Rolavel`: o conteúdo passa por baixo da barra de status e esmaece |

## 4b-2. Organização das opções (Android, Windows e web)

**No Windows há uma quarta aba, Inteligência** (seção 4b-4). No Android e na web, são três.

**Regra:** o menu tem três abas. Som e Ajustes são listas curtas, de até sete linhas em dois grupos. Tocar em uma linha abre uma página com todas as funções daquele assunto. Só os widgets têm um terceiro nível, porque são uma galeria.

| Aba | Grupo | Páginas |
|---|---|---|
| Início | | Fones, baterias, modo e nível, onde o som está e "Trazer áudio para cá", troca, perfil, equalizador, estojo, achar os fones |
| Som | Ouvir | Equalizador · Som inteligente · Ruído e som ambiente · Chamadas e vídeos · Ouvir pelo microfone |
| | Automação | Troca entre aparelhos (com ajustes deste celular) · Perfis e lugares (com onde os fones ficaram) · Bateria e pausa (economia de bateria e pausar a música; vira Rotinas quando elas chegarem) |
| Ajustes | Controles | Toques na haste (com a demonstração em 3D e apertar e segurar) · Cabeça e voz |
| | Geral | Avisos e widgets · Aplicativo (aparência, permissões, exportar e importar) · Testes e restauração · Sobre |
| | *(sem grupo, no fim)* | Idioma, com a escolha na própria linha |

- **Avisos e widgets reúne tudo o que o app mostra fora dele:** notificação fixa, cartão, fone por perto, avisos de modo, microfone, postura e bateria, e a linha que abre os widgets.
- **Galeria dos widgets** (`telas/SecaoDosWidgets.kt`): um cartão por widget, com o desenho de verdade no tamanho e nas cores escolhidas, nome, o que faz, quantos já estão na tela inicial e o botão. A prévia não responde ao toque.
- **Adicionar sempre dá resposta:** o botão vira "Adicionando…" e os outros travam. Quando o widget existe de fato, o app avisa e vai para a tela inicial (o Botão passa antes pela escolha da ação). Se não entrar em 6 s, diz que não foi adicionado. Com um já posto, o botão diz "Adicionar outro".
- **Sobre reúne toda informação:** modelo, firmware, séries e saúde da bateria do fone; demonstração, apresentação e atualização do app; créditos e, no fim, os cartões do projeto e da versão.
- **No Windows e na web** (`telas/paginas.js`): com mais de 860 px, a lista fica à esquerda (280 px) e a página à direita, sem clique a mais. Mais estreito, funciona como no Android: lista, página e voltar; tocar na aba já aberta fecha a página. Diferenças de conteúdo: Ajustes tem também Atalhos do teclado; Perfis não tem lugares; a integração com o Windows fica em Avisos e widgets; o histórico de bateria fica em Sobre. Na web, entra a página Navegador e sai Pausar a música.
- **Uma página é um objeto** com `titulo`, `resumo(v)`, `html` e, se precisar, `liga(el)`. A aba declara os grupos.
- **Página com menos de quatro opções se junta a outra** do mesmo assunto, com `Secao` separando. Exceção: o que é um assunto só, como Ouvir pelo microfone.
- **Resumo na linha:** cada entrada mostra o estado de agora ("ANC", "Automática", "Avisa em 20%") ou o que há dentro.
- **Início é atalho, não cópia:** o atalho abre a mesma página, e o voltar retorna ao Início.
- **O perigoso por último:** pareamento e restauração de fábrica ficam no fim da página deles.
- **Peças:** `Grupo`, `Entrada`, `Cabecalho` e `Titulo` em `pecas/Entrada.kt`; `Seta` em `pecas/Seta.kt`.
- **Onde mudar:** `telas/Pagina.kt` tem a organização inteira; `Resumos.kt`, o texto de cada linha; `Indice.kt`, o que cada página mostra.

## 4b-5. Som de ambiente (Windows e web)

- **Quarto bloco do rodapé do Início** (`telas/ambiente.js`), no lugar do equalizador, que fica só em Som. Tem só a escolha do perfil ("Desligado" para o som) e "Escolher sons".
- **"Escolher sons" abre um `dialog` com categorias na lateral**, no mesmo desenho das páginas de Som e Ajustes. Embaixo do nome de cada categoria aparece, na cor de destaque, o que está escolhido nela. Em janela estreita, as categorias viram uma fila no alto.
- **Mesa, sempre visível embaixo:** escolhidos (tocar tira), "Salvar como perfil", volume, duração e Tocar ou Parar.
- Tocar em um som já o ouve. Até cinco juntos.
- Nomes e temas em `nucleo/sons.js`; arquivos em `web/sons`, com os créditos em `CREDITS.md`; lista e perfis prontos em `ui/sons`. Um teste confere tudo.

**Dono da curva no equalizador** (`DONOS`, em `textos.js`): a opção "Meu" aparece como "IA" com o modo com IA ligado, "Automático" quando quem mudou foi o Som inteligente sozinho ou "Imitação" quando a curva é a de outro fone. Mexeu à mão, volta a "Meu".

**Som inteligente** (`telas/automatico.js` no Windows, `telas/SomInteligente.kt` no Android): página de Som que funciona sem IA. Com ela, Som tem oito linhas, uma a mais que o limite das outras abas. Tem também **Imitar outro fone**, que é escolha da pessoa e não depende de IA. Lista em `ui/sons/estilos.json`, igual nos dois apps.

**No Android** (`telas/SonsDeAmbiente.kt`): no Início, a mesma `Escolha` de perfil e o link "Escolher sons", que abre uma página. No alto dela ficam o que está escolhido, Tocar ou Parar, duração e volume; embaixo, as categorias em `Fileira` e os sons em `Ficha` com `varias = true`, que o leitor de tela lê como caixa de marcar. A página pertence ao Início e não aparece na lista de Som.

## 4b-6. Economia de bateria (Windows e Android)

- **Seção da página Bateria e pausa** (`telas/economia.js`, `telas/EconomiaDeBateria.kt`): chave, nível de 10% a 50% e "O que desligar", com um marcador por item. Nível e itens só aparecem com a chave ligada.
- **Detectar sirenes nasce desmarcado**, com o motivo na descrição: é segurança.
- **Enquanto economiza**, o Início mostra "Economizando bateria" com "Desligar por agora", logo abaixo do modo de ruído. No Windows é uma linha de texto com `elo` (classe `poupa`); no Android, uma `Linha`. A mesma linha aparece no alto da página, com o que foi desligado.
- **Aviso:** o cartão de bateria, com o texto trocado por "Economia ligada. Desligado: …". Só lista o que estava ligado de verdade. A cápsula de modo não aparece junto.
- **Nenhuma promessa de minutos** na tela sem medição.

## 4b-4. Aba Inteligência (só no Windows)

Tudo o que usa IA fica nela, em `telas/inteligencia.js`. A web não recebe o arquivo (`web/monta.mjs`).

- **Nasce desligada.** Enquanto está assim, a aba mostra só o convite (classe `convite`): título, o que dá para fazer e um botão `cheio`. O texto não cita marcas de IA; elas só aparecem na lista do que foi encontrado e no nome de funções próprias, como os avisos do Claude Code.
- **Ativar pede permissão** em um `dialog` comum, com uma chave por permissão e a explicação do que sai do computador. Cancelar não muda nada.
- **Ligada**, usa `abaDePaginas`, como Som e Ajustes, com quatro páginas em dois grupos: Conexão · Conversa e avisos; Gravador · Som com IA.
- Ligar ou desligar redesenha a aba pelo evento `refaz`, tratado em `telas/janela.js`.
- **O que sai do computador é dito na descrição da opção**, com o destino: catálogo da Apple, IA escolhida ou Microsoft.
- **Quem abre o microfone é sempre a pessoa.** A IA nunca começa uma gravação ou conversa.

| Peça nova | Para quê |
|---|---|
| `convite` | Apresentar uma função desligada, com um botão |
| `linha entrada` | Linha que abre e fecha um item da lista (`aria-expanded`) |
| `gravacao`, `troca`, `pergunta` | Conteúdo aberto de uma gravação, pergunta com resposta e campo de perguntar |
| `progress` dentro de `linha` | Volume da gravação. Linha fina na cor de destaque, como as outras barras |

## 4b-3. Qual controle usar (Android, Windows e web)

| Situação | Peça |
|---|---|
| Escolher **uma** opção de uma lista fechada, com qualquer quantidade | `Escolha`: título à esquerda, valor atual na cor de destaque e seta à direita. A linha inteira abre a lista |
| Escolher uma **cor** | `Escolha` com `amostra`: bolinha de 16 dp ao lado do nome, na linha e na lista |
| **Modo de ruído** | `Segmento`. É o único: é o controle principal do app, usado várias vezes ao dia |
| Ligar e desligar uma função | `Chave` |
| Marcar **várias** opções, uma por linha | `b4-marcas` no Windows e na web; `Marca` (`Marcador`) no Android |
| Escolher **uma** em uma lista longa, com busca | `EscolhaComBusca` e `b4-procura`, só com texto |
| Valor em uma escala | `Nivel` |
| **Várias** marcadas ao mesmo tempo, sugestão de nome, curva salva ou demonstração | `Ficha` dentro de `Fileira` |
| Fazer algo agora | `Botao` |

A explicação da opção escolhida vai na descrição da própria `Escolha`, nunca em um texto solto embaixo.

**Tamanhos.** Dentro de uma linha, o controle é menor que o texto que ele acompanha, e a área de toque continua grande, porque a linha inteira responde ou o botão reserva 48 dp.

| Peça | Medida |
|---|---|
| Chave (`Interruptor`) | 48 × 26 dp; bolinha de 14 dp desligada e 16 dp ligada |
| Marcadores | 24 × 24 dp, fio de 2 dp |
| Botão dentro de linha | 38 dp de altura, letra `ficha` (14), raio 12 |
| Botão solto ou em janela | 48 dp de altura, letra `texto` (16), raio 14 |

**Onde o som está, sem conexão:** os dois círculos ficam apagados e a linha, sem luz. Só acende quem o app sabe que está com o som.

## 4c. Fora da janela

| Peça | O que tem |
|---|---|
| **Instalador** (`instalador.html`, `app/instalador`) | Instala e atualiza na mesma janela. 440 × 520, sem moldura, só o X. Ver 4d |
| **Painel da bandeja** (`painel.html`) | Fones, onde está o som, três baterias, modo e nível, perfil, equalizador, música, microfone, "Trazer para cá" e "Abrir app". 412 × 520 |
| **Cartão** (`cartao.html`, `popup/`) | Conectado, por perto, bateria acabando, estojo com pouca carga, carga completa, sem resposta, postura, atualização pronta e app atualizado. Um cartão mostra só os níveis que trouxe |
| **Cápsula do modo** (`letreiro.rs`, `popup/JanelaLetreiro`) | Modo que entrou, com as barras. No Android, mostra também "Perfil {nome}" |
| **Notificação do Android** (`QuadroDaNotificacao`) | Fones que giram a cada 5 s, ondas do modo atual, três baterias, os quatro modos e "Trazer para cá" quando o som está fora. Segue o tema do sistema |
| **Widgets** (`widget/`) | Seis: Completo, Bateria, Modo de ruído, Perfis, Música e som, e Botão (uma ação ou perfil à escolha). Seguem o tema do app e mudam de conteúdo com o tamanho (`nucleo/Widgets.kt`), sem esticar. Toque de 48 dp |
| **Notificação discreta** | Uma linha: modo e bateria, sem som |

## 4d. Instalar, atualizar e desinstalar (Windows)

Fundo com as ondas, estojo e fones em 3D, nome, uma linha de situação e **um** controle embaixo. Nada de etapas nem perguntas.

| Fase | Texto | Controle |
|---|---|---|
| Início | Versão | Botão **Instalar**; idioma no canto superior esquerdo |
| Instalando | Instalando… | O botão encolhe e vira a linha de luz, com o ponto no progresso |
| Pronto | Tudo pronto | Botão **Abrir** |
| Atualizando | Atualizando para a {0} | Só a linha de luz; começa sozinho e abre o app no fim |
| Desinstalar | Os fones continuam pareados com o computador. | Chave "Apagar também as minhas preferências", desligada, e botão **Desinstalar** em `--alerta` |
| Desinstalando | Desinstalando… | A linha de luz; os fones voltam ao estojo e a tampa fecha |
| Desinstalado | Desinstalado. Até a próxima! | Botão **Fechar** |
| Falhou | Não foi possível instalar. (em `--alerta`) | Botão **Tentar de novo** |

- **Movimento:** o mesmo do cartão. Estojo fechado girando, a tampa abre em 0,52 s, os fones saem girando. Mais um giro ao começar e ao terminar.
- **Idioma:** o do Windows; se não for português nem espanhol, inglês. O escolhido vale na hora e passa para o app.
- **Aparência:** na atualização, segue o tema, a cor e o idioma que a pessoa já usa no app.
- **Progresso de verdade:** conta os bytes gravados na pasta do app. Na primeira instalação, a barra dura no mínimo 2,2 s, para o movimento não ser cortado. Na atualização, nada espera pela animação: o app volta assim que os arquivos estão prontos.
- **Código:** `telas/janela_de_instalar.js` tem o que as duas telas dividem (movimento, barra e fases).
- **Cara de app:** sem botão direito, seleção de texto nem atalhos do navegador. Arrasta por qualquer parte livre.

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

Uma tela exporta `html` e, se precisar, `liga(el)`, que devolve a função de limpeza. Som e Ajustes nascem de `abaDePaginas`.

## 6. Receitas

**Novo ajuste do fone**
1. `Comando` em `nucleo/protocolo/src/comando/mod.rs`, com o byte e um teste.
2. Campo em `estado/ajustes.rs`, leitura em `estado/status.rs`, confirmação em `estado/confirmado.rs`.
3. Nome em `comando/por_nome.rs` e em `comando/diferenca.rs` (para "desfazer tudo").
4. Uma linha na tela: `<b4-chave campo="…">`. E o valor de exemplo no `simulador.js`.

**Nova preferência do app:** campo e valor padrão em `src-tauri/src/config/mod.rs`, uma linha na tela com `config="…"` e o valor no `simulador.js`.

**Toda função nova entra no MCP.** Ajuste do fone, preferência ou ação precisa de uma linha em `src-tauri/src/ia/catalogo.json`: em `ajustes`, `preferencias` ou `acoes` se a IA pode usar, ou em `fora`, com o motivo, se não pode. Os testes `todo_ajuste_do_fone_esta_no_mcp`, `toda_preferencia_esta_no_mcp` e `toda_acao_esta_no_mcp` falham enquanto faltar. Ferramenta nova: `ia/ferramentas.json` e um caso em `ia/ferramentas.rs`.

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
