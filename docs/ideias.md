# Meus Locais — ideias e próximos passos

Lista de melhorias e funcionalidades levantadas depois da versão 1.0.0. Cada ideia tem impacto e esforço estimados e um estado. Quando uma ideia for implementada, troque o estado aqui e descreva o resultado em [arquitetura.md](arquitetura.md).

O estado é um de: **A fazer**, **Em andamento**, **Feito**, **Descartada** (com o motivo, para ninguém reavaliar de novo).

## O que o app já tem, para não repetir

Cadastro, edição e exclusão de locais; rota de carro com um toque; favoritos; busca por nome; reordenação por arrastar; grade de 2, 3 ou 4 colunas; temas Noite e Dia; cenário que cresce até 26 locais; backup automático do Google (`allowBackup` com regras para o banco e as preferências). Recebe o texto do "Compartilhar" do Maps (ideia 1, feita) e cada local abre a rota no seu modo de transporte: carro, a pé, transporte público ou bicicleta (ideia 2, feita). Todo o texto usa a fonte pixel Press Start 2P. Tem atalhos do launcher: os favoritos no toque longo no ícone do app e qualquer local fixado na tela inicial (ideia 3, feita). Tem um widget com os favoritos (ideia 4, feita). Procura e instala versões novas pelo botão "Verificar atualizações" dos Ajustes (ideia 15, feita). Não tem exportação manual.

## Ordem sugerida

As ideias 1, 2, 3, 4 e 15 estão feitas. A próxima é a 9, que corrige um problema real em telas largas. O resto fica por demanda.

## Maior impacto no uso

| # | Ideia | Impacto | Esforço | Estado |
|---|---|---|---|---|
| 1 | Receber o link direto pelo "Compartilhar" do Google Maps | Alto | Baixo | Feito |
| 2 | Modo de transporte por local | Médio | Baixo | Feito |
| 3 | Atalhos do launcher (toque longo no ícone e local fixado na tela inicial) | Alto | Médio | Feito |
| 4 | Widget com os favoritos | Médio | Alto | Feito |
| 15 | Atualização pelo próprio app (botão "Verificar atualizações") | Médio | Médio | Feito |

**1. Receber o link pelo "Compartilhar".** Hoje o usuário copia o link no Maps, abre o app e cola. Com um filtro de `ACTION_SEND` (`text/plain`) no manifesto, ele toca em Compartilhar no Maps, escolhe Meus Locais e o formulário já abre com o link preenchido. O `ValidateMapsLinkUseCase` já aceita o texto que o Maps compartilha, que vem com o nome do lugar e a URL; o nome pode ser sugerido a partir dele. É o maior atrito do fluxo. **Feito:** o fluxo está em [arquitetura.md](arquitetura.md#ao-receber-um-local-pelo-compartilhar). Foi testado no emulador com intents que imitam o texto do Maps (nome, endereço e link; só o link; texto que não é do Maps; app fechado, aberto e com o cadastro já aberto; processo morto com o cadastro editado), mas **não** com o botão Compartilhar do app real do Google Maps, então vale conferir o formato do texto num aparelho com o Maps logado.

**2. Modo de transporte.** O Maps aceita `driving`, `walking`, `transit` e `bicycling` no `travelmode`, e a rota era sempre de carro. **Feito:** cada local tem o seu modo (campo `travelMode` em `Location`, migração 1 → 2 do Room que leva os locais antigos para carro), escolhido num seletor 2x2 do formulário e mostrado nos detalhes; a rota de qualquer tela abre nesse modo. Detalhes em [arquitetura.md](arquitetura.md#modo-de-transporte). A decisão de deixar o modo fora do card: ele já está apertado em 4 colunas, e um ícone a mais competiria com a estrela e o "i". A migração é coberta por `MigrationTest`, que cria um banco na versão 1 com dados e confere que nada se perde. Também foi conferida no emulador: com o APK da release 1.0.0 instalado e um local salvo, a versão nova foi instalada por cima (`adb install -r`), o local continuou lá, ficou em "Carro" e a rota saiu com `travelmode=driving`.

**3. Atalhos do launcher.** Um toque longo no ícone do app mostraria os favoritos, e o usuário poderia fixar um local como ícone na tela inicial, abrindo a rota sem passar pelo app. Isso cumpre melhor o propósito declarado do produto. Atenção: o Android limita a poucos atalhos dinâmicos, então o critério de escolha (os favoritos, os mais usados) precisa ser definido. **Feito:** o toque longo mostra os favoritos, na ordem da grade, até 4 (o que os launchers costumam exibir; se o sistema aceitar menos, vale o limite dele). "Mais usados" ficou para a ideia 8, que precisa guardar uma contagem. Nos Detalhes, o botão "Fixar na tela inicial" pede ao launcher um atalho para qualquer local, favorito ou não. Os dois tipos abrem a rota direto no Maps, sem mostrar tela do app, e o local é lido do banco a cada toque: editar o link ou o modo de transporte vale também para quem já fixou. Nome e ícone dos atalhos acompanham as edições, e o atalho fixado de um local excluído é desativado. Detalhes em [arquitetura.md](arquitetura.md#atalhos-do-launcher). Foi conferido no emulador (Android 15): toque longo com o app aberto e com o processo morto, atalho fixado na tela inicial, favoritar, renomear e excluir. Só nesse launcher: os de fabricantes podem mostrar os atalhos de outro jeito.

**4. Widget.** Dá o mesmo resultado dos atalhos num formato maior. Custa mais porque widgets em Compose (Glance) não desenham em `Canvas`; os sprites teriam de virar bitmaps. **Feito:** o widget "Favoritos" mostra os favoritos em cards, até 4 colunas por 3 linhas conforme o tamanho que o usuário dá a ele, e um toque abre a rota no modo de transporte do local, sem passar pelo app. Em vez do Glance (que traria uma dependência e não usa a fonte do app), é um `AppWidgetProvider` com `RemoteViews` e cada card desenhado como imagem, sem biblioteca nova. Detalhes em [arquitetura.md](arquitetura.md#widget-dos-favoritos). Foi conferido no emulador (Android 15): colocar pelo seletor de widgets (com prévia), o toque de cada card abrindo o Maps com o `travelmode` certo, favoritar e desmarcar atualizando o widget na hora, o aviso sem favoritos (que abre o app ao toque), e aumentar e diminuir a largura. **Não** foi conferido: diminuir a altura pelo próprio launcher (o gesto não respondeu ao `adb`; a regra das linhas está nos testes de tamanho), a rotação de um tablet com o widget na tela e outros launchers além do do emulador.

**15. Atualização pelo próprio app.** Pedida depois da release 1.1.0: um botão para o app se atualizar quando houver release nova. **Feito:** "Verificar atualizações" nos Ajustes procura a última release do GitHub, avisa (versão nova, a instalada e o tamanho), baixa o APK com barra de andamento, confere o tamanho e o SHA-256 e abre o instalador do Android. Não é automático de verdade: um app comum não instala em silêncio, então o usuário libera "Instalar apps desconhecidos" na primeira vez e confirma cada instalação no diálogo do sistema. Só age quando o usuário toca, nunca sozinho. Chegou na release 1.2.0; a 1.1.0 não tem o botão, então a passagem dela para a 1.2.0 é manual e, dali em diante, o botão atualiza. Detalhes, segurança e limites em [arquitetura.md](arquitetura.md#atualização-pelo-próprio-app). Foi conferido de ponta a ponta no emulador (Android 15), com a rede de verdade: uma build de release 1.0.9, assinada com a mesma chave, achou a release 1.1.0 no GitHub, avisou, baixou (1,5 MB), levou à tela "Instalar apps desconhecidos" quando a liberação faltava, percebeu a liberação ao voltar, abriu o instalador, que a reconheceu como atualização, e o app ficou na 1.1.0. Também foram vistos o "em dia" e a falha sem internet com "Tentar de novo". A barra de andamento foi vista num teste descartável, porque o download real termina rápido demais para a captura. **Não** foi conferido: cancelar no meio de um download real (a regra está nos testes do ViewModel e o arquivo parcial é apagado num `finally`), outros aparelhos e launchers, e o caso do Android 12 em diante em que o sistema pode dispensar a confirmação nas atualizações seguintes (o app não conta com isso). **Conflito com a Play Store:** a loja não aceita um app que instala atualizações por fora dela, então esta função sai do app na publicação (itens 12 a 14).

## Organização

| # | Ideia | Impacto | Esforço | Estado |
|---|---|---|---|---|
| 5 | Categorias ou grupos com filtro na grade | Médio | Médio | A fazer |
| 6 | Nota curta e horário por local | Baixo | Médio | A fazer |
| 7 | Exportar e importar a lista em arquivo | Médio | Médio | A fazer |

**5. Categorias.** Casa, Trabalho, Lazer. Só vale quando a lista passa de umas 15 locais; abaixo disso a busca basta.

**6. Nota e horário.** Algo como "portão B, ligar antes". O card já está apertado em 4 colunas, então a nota ficaria só na tela de detalhes.

**7. Exportar e importar.** O backup automático do Google já cobre a troca de aparelho. Um arquivo permitiria compartilhar a lista com outra pessoa; só vale se o app for usado por mais gente. Tem de decidir o que acontece com duplicados na importação.

## Acabamento

| # | Ideia | Impacto | Esforço | Estado |
|---|---|---|---|---|
| 8 | Ordenar por mais usados, com contador de aberturas | Médio | Médio | A fazer |
| 9 | Colunas conforme a largura da tela (tablet e paisagem) | Médio | Baixo | A fazer |
| 10 | Conquistas do cenário (por favoritar ou usar um local) | Baixo | Médio | A fazer |
| 11 | Segundo idioma (inglês) | Médio | Médio | A fazer |

**8. Mais usados.** Combina com o cenário: o crescimento hoje depende só da quantidade de locais salvos e poderia também recompensar o uso. Exige guardar a contagem, o que precisa de uma migração do Room.

**9. Largura da tela.** A grade usa `GridCells.Fixed`, e em tablet o resultado são cards muito largos (a verificar visualmente). A ideia é derivar o número de colunas da largura disponível, mantendo a escolha do usuário como um máximo.

**10. Conquistas.** Peças bônus no cenário por favoritar ou abrir locais, para dar mais motivo de voltar ao app. Cuidar para não tornar o cenário dependente do que já foi usado: hoje ele é calculado só pela quantidade atual e não guarda nada no banco.

**11. Inglês.** O app está só em português. Os textos já estão em `strings.xml`, o que ajuda; o trabalho é traduzir, revisar os nomes dos ícones e conferir que as frases mais longas ainda cabem nos cards.

## Para publicar na Play Store

| # | Ideia | Impacto | Esforço | Estado |
|---|---|---|---|---|
| 12 | Chave de publicação própria | Necessário | Baixo | A fazer |
| 13 | Política de privacidade hospedada | Necessário | Baixo | A fazer |
| 14 | Pipeline de release no GitHub Actions | Médio | Médio | A fazer |

**12. Chave de publicação.** Os APKs das releases 1.0.0, 1.1.0 e 1.2.0 estão assinados com a chave de debug padrão do Android. Para a Play Store é preciso uma chave própria, guardada fora do repositório. Quem instalou o APK assinado com a chave de debug terá de desinstalar antes de instalar uma versão com a nova, o que apaga os dados locais. A atualização pelo próprio app (ideia 15) também só funciona entre APKs da mesma chave, então essa troca a quebra uma vez, e ela inteira sai do app que for para a Play Store.

**13. Política de privacidade.** A tela já existe no app, mas a Play exige uma URL pública. O conteúdo é curto: o app não coleta nada, não tem conta e só usa a rede para abrir links curtos do Maps.

**14. GitHub Actions.** Rodar os testes de JVM a cada push e, numa tag, montar e anexar o APK à release. Os testes de UI precisam de emulador e ficariam de fora no começo.

## Problemas pequenos conhecidos

- **Maiúsculas acentuadas na fonte pixel.** A Press Start 2P desenha Á, É, Ô e as outras com a altura das minúsculas, então os cabeçalhos e botões em maiúsculas mostram "iCONE" e "PRéVIA" em vez de "ÍCONE" e "PRÉVIA". É o desenho da fonte, não um erro de código. Contornar pediria escrever esses rótulos sem acento (o que erra a ortografia) ou trocar de fonte; por ora foi aceito.
- **Atalho fixado de um local excluído.** O app não pode remover um atalho que o usuário fixou, só desativá-lo: ele fica cinza na tela inicial até o usuário arrastá-lo para fora. O app deixa a mensagem "Este local foi excluído do Meus Locais.", mas o launcher do emulador mostrou a frase genérica dele ("Shortcut isn't available"). Aceito: é o que o Android permite.
- **Nomes longos no card de 4 colunas.** Com a fonte monoespaçada a 6sp cabem cerca de 10 caracteres por linha, em até três linhas; uma palavra mais longa que isso é quebrada no meio. Aceito.
