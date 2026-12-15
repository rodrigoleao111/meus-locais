# Meus Locais — arquitetura

Aplicativo Android nativo, offline-first, sem login e sem backend. O usuário salva destinos (link do Google Maps, nome e ícone pixel art) e abre a rota até eles com um toque. Este documento descreve como o código está organizado, como a integração com o Google Maps funciona e como compilar e testar.

## Módulos

O projeto tem três módulos Gradle. A direção das dependências é sempre `app → data → domain` e `app → domain`; o `domain` não conhece ninguém.

| Módulo | Tipo | Responsabilidade |
|---|---|---|
| `:domain` | Kotlin/JVM puro | Modelo `Location`, contratos de repositório, interpretação de links do Maps e todos os casos de uso. Não tem Android, Room, Hilt nem Compose no classpath. |
| `:data` | Biblioteca Android | Room (`meus_locais.db`), DataStore (tema e colunas da grade), resolvedor de links curtos e cliente das releases do GitHub, os dois por `HttpURLConnection`. Expõe só `DataGraph`, que esconde Room, DataStore e a rede do resto do app. |
| `:app` | Aplicativo | Telas em Compose, ViewModels, navegação, design system pixel art e injeção de dependências (Hilt). |

Pacote raiz: `com.rodrigoleao.meuslocais`. O `:domain` não usa Hilt; os casos de uso são construídos por `@Provides` em `app/.../di/AppModule.kt`.

## Camadas e fluxo de dados

```
Composable (tela)  →  ViewModel  →  caso de uso  →  repositório (interface, :domain)
                                                         ↑
                                         implementação Room/DataStore (:data)
```

- As telas têm duas partes: `XScreen` (liga ao ViewModel com Hilt e trata efeitos como toast e navegação) e `XContent` (sem ViewModel, só recebe estado e devolve eventos). Os testes de UI exercitam os `XContent`.
- O estado vem de `StateFlow` com `WhileSubscribed`. Eventos de uma vez só (salvou, link inválido) saem por `Channel` → `Flow`.
- Resultados entre telas (ícone escolhido, "novo destino desbloqueado", "local atualizado") passam pelo `savedStateHandle` do `NavBackStackEntry` e são consumidos ao serem lidos.
- O formulário guarda nome, link e ícone no próprio `SavedStateHandle`, então sobrevivem à morte do processo.

## Telas

Splash, Início (grade, busca e reordenação por arrastar), Cadastro/Edição (mesma tela), Seleção de ícone, Detalhes, Favoritos e Ajustes (com "Gerenciar locais" e "Verificar atualizações"). Barra inferior em Início, Favoritos e Ajustes.

## Cenário que cresce

A faixa de cenário no topo da Home é uma cidade em pixel art que ganha **uma peça a cada local salvo**. Quem tem 3 locais vê as 3 primeiras peças; ao excluir um local o cenário encolhe, porque ele é sempre calculado a partir da quantidade atual e não guarda nada no banco.

- **Regras (`:domain`, `model/City.kt`).** `CityGrowth` guarda a sequência fixa de peças e `CityGrowth.stageFor(n)` devolve um `CityStage` com as `n` primeiras. É Kotlin puro, sem nada de desenho, e é testado em `CityGrowthTest`.
- **Desenho (`:app`).** `ScenicBanner` recebe o `CityStage` e desenha céu, nuvens, calçada, rua e a cidade (`CityScene.kt`). Os sprites estão em `SceneArt.kt` e as variações de cor (carros, casas, prédios, pessoas) saem de `Sprite.recolored`. `tools/sprite_preview.py` mostra os desenhos.
- **Ordem do crescimento.**

| Locais | O que aparece |
|---|---|
| 1 a 3 | uma pessoa andando na calçada, uma casa, um carro passando |
| 4 a 7 | o primeiro prédio nasce (térreo) e ganha um andar por local; um poste de luz |
| 8 a 10 | segunda pessoa, segundo carro, o prédio chega a 4 andares |
| 11 a 19 | segundo prédio, segunda casa, mais um poste, terceiro carro e terceira pessoa; o primeiro prédio chega a 5 andares |
| 20 a 26 | terceiro prédio, outro poste e os dois últimos prédios chegam a 5 andares |

- **Cidade completa.** Com 26 locais todas as peças estão no cenário (3 prédios de 5 andares, 2 casas, 3 postes, 3 carros, 3 pessoas). Salvar mais locais não muda o cenário.
- **Terreno.** A faixa é dividida em 7 lotes; os lotes das pontas ficam sempre com pinheiros, e os pinheiros dos lotes 1 e 5 dão lugar ao terceiro prédio e à segunda casa. Com o mapa vazio o cenário é o mesmo de antes (só os 4 pinheiros).
- **Animação.** Carros e pessoas se movem em passos de um pixel do cenário e as pessoas alternam dois quadros de passada; os relógios são lidos só na fase de camada, então a Home não recompõe a cada quadro. Ao salvar um local, o cadastro devolve o sinal "novo destino desbloqueado" e a peça acrescentada (`CityStage.newest`) cai do céu em degraus; no caso de um andar de prédio, o telhado cai junto com ele.
- **Acessibilidade.** A faixa é descrita como "Sua cidade cresce a cada local salvo: N de 26 construções."

## Integração com o Google Maps

Um local guarda o link colado, um destino normalizado (texto e/ou latitude e longitude) e o modo de transporte, e nada mais sobre a rota. A rota é montada na hora de abrir, pela URL oficial de direções:

```
https://www.google.com/maps/dir/?api=1&destination=<destino>&travelmode=<modo>
```

A origem é **omitida** de propósito: o Google Maps usa a localização atual do aparelho, então o app não pede nenhuma permissão de localização.

### Modo de transporte

Cada local tem o seu modo, escolhido no formulário (seletor 2x2 "Como ir"): carro (`driving`, o padrão), a pé (`walking`), transporte público (`transit`) e bicicleta (`bicycling`). O `TravelMode` (`:domain`) tem o `id` igual ao valor que o parâmetro `travelmode` aceita, e é esse `id` que o banco guarda; renomeá-lo faria os locais já salvos voltarem ao padrão. `TravelMode.fromId` é tolerante: ausente ou desconhecido vira carro, em vez de quebrar a leitura.

O modo não aparece no card da grade, que já está apertado: ele aparece nos detalhes ("Como ir") e, claro, na rota que o toque abre. Como o Início, os Favoritos, o Gerenciar e os Detalhes montam a rota com o mesmo `BuildDirectionsUrlUseCase`, o modo vale em todos eles. Editar um local sem informar o modo mantém o que estava salvo (`UpdateLocationUseCase`).

### Ao salvar

1. `ValidateMapsLinkUseCase` extrai a URL do texto colado (aceita o texto de "Compartilhar" do Maps e links sem `https://`).
2. Link curto (`maps.app.goo.gl`, `goo.gl/maps`) é resolvido pela rede (`HttpMapsLinkResolver`): até 5 redirecionamentos, 8 s de timeout, e só conecta a esses hosts.
3. `MapsLinkParser` lê a URL longa na ordem de confiança: pino `!3d!4d` → parâmetros `destination`/`daddr`/`q`/`query` → texto do caminho (`/place/`, `/search/`, `/dir/`) → `@lat,lng` somente em `/place/`.
4. Um link que só mostra uma região do mapa, um `place_id` sem coordenadas ou um domínio que não é do Google **não** vira destino. O app prefere recusar a abrir uma rota errada. Não há geocodificador próprio.

### Ao abrir

`BuildDirectionsUrlUseCase` prefere latitude/longitude quando existem e usa o texto do destino caso contrário. Um local sem destino utilizável não tem rota: o toque mostra um aviso em vez de abrir algo errado.

`ExternalLaunchers.openRoute` tenta primeiro um `ACTION_VIEW` restrito ao pacote `com.google.android.apps.maps` e, se o Maps não estiver instalado, repete sem o pacote (abre no navegador). Não precisa de `<queries>`. O manifesto tem só duas permissões: `INTERNET`, para resolver links curtos e para a atualização, e `REQUEST_INSTALL_PACKAGES`, só para a atualização (próxima seção).

### Ao receber um local pelo "Compartilhar"

O app é destino de compartilhamento de texto (`ACTION_SEND`, `text/plain`) e a `MainActivity` é `singleTask`: com o app fechado ele abre numa tarefa própria e, com o app aberto, o texto chega por `onNewIntent` sem criar outra instância. O caminho do texto:

1. `MainActivity` lê `EXTRA_TEXT` e o entrega a `MainViewModel.sharedText`. Na criação isso só acontece quando não é recriação (rotação), para o mesmo intent não abrir o cadastro de novo.
2. `AppRoot` espera a abertura terminar (rota diferente de `splash`) e navega para `add?shared=<texto codificado>`, voltando antes à Home (`popUpTo(HOME)`): um compartilhamento novo tem prioridade sobre qualquer tela ou cadastro que estivesse aberto. Depois avisa `onSharedTextHandled`.
3. `LocationFormViewModel` lê o argumento uma única vez. O sinalizador `sharedApplied` fica no `SavedStateHandle`, então, se o sistema matar o processo, o que o usuário já editou vale mais que o texto compartilhado. `SharedPlaceParser` (`:domain`) separa o link e sugere o nome a partir da primeira linha que não é o link, cortada em 24 caracteres sem partir uma palavra quando dá. O nome é só uma sugestão, editável. Um texto sem link do Maps abre o cadastro vazio com um aviso.
4. Salvar é o fluxo de sempre: a validação e a resolução do link curto acontecem ao salvar, não ao receber.

Para abrir o cadastro use `Routes.add()`, não `Routes.ADD`: este é o padrão da rota, com `{shared}` literal, e navegar para ele entregaria esse texto como se fosse o compartilhado.

## Atalhos do launcher

Há dois tipos de atalho, e os dois abrem a mesma `RouteShortcutActivity`:

- **Toque longo no ícone do app (dinâmicos):** os favoritos, na ordem da grade, até 4. `PlanShortcutsUseCase` (`:domain`) decide, e o app passa o menor entre 4 e o limite do sistema (`getMaxShortcutCountPerActivity`). Os que passam do limite ficam de fora.
- **Local fixado na tela inicial:** o botão "Fixar na tela inicial" nos Detalhes pede ao launcher um atalho para qualquer local, favorito ou não. O botão só aparece se o launcher aceita fixar (`isRequestPinShortcutSupported`), e quem confirma é o usuário, numa janela do próprio launcher. Se o local já está fixado, o app avisa em vez de pedir de novo.

O atalho guarda só o **id** (`local-<id>`, em `LauncherShortcuts.shortcutId`). A `RouteShortcutActivity` lê o local do banco a cada toque, monta a rota com o `BuildDirectionsUrlUseCase` e a abre por `ExternalLaunchers.openRoute`, então editar o link ou o modo de transporte vale também para quem já fixou o local. Ela não mostra tela (tema translúcido, `noHistory`, fora dos recentes), não é exportada (só o próprio app e os atalhos chegam nela) e avisa por toast quando não dá para abrir: local excluído, link sem destino ou nada que abra o link.

Só o nome e o ícone ficam gravados no atalho. `LauncherShortcutsSync`, um singleton iniciado em `MeusLocaisApp`, observa `GetLocationsUseCase` enquanto o processo vive (espera 300 ms de calma, para o arrastar da grade não republicar a cada passo, e ignora planos iguais) e aplica o `ShortcutPlan`: troca os dinâmicos, atualiza nome e ícone dos fixados que ainda existem e desativa os fixados de locais excluídos, com uma mensagem. Nenhuma tela ou ViewModel precisa lembrar de atualizar atalhos. O app não pode remover um atalho fixado, só desativá-lo.

Um favorito fixado está nas duas listas, e o atalho é o mesmo. O `updateShortcuts` dele precisa levar o mesmo rank que tem nos dinâmicos; com o rank padrão 0 ele pularia para o topo do toque longo (`LauncherShortcuts.infosFor` cuida disso, e há teste).

O ícone (`ShortcutIcons`) é o sprite do card sobre o creme do encaixe de ícone, num bitmap adaptativo: o launcher recorta no formato que quiser, então o sprite fica na área segura. O sistema reduz o que passa do tamanho que aceita, o que borraria o pixel art; por isso o bitmap já sai no máximo do aparelho para ícones adaptativos (o `getIconMaxWidth` vezes 1,5, como a documentação do próprio método manda) e o sprite é ampliado por fator inteiro.

## Widget dos favoritos

Um widget de tela inicial mostra os favoritos em cards, na ordem da grade, e um toque em um card abre a rota do local no Maps, pela mesma `RouteShortcutActivity` dos atalhos (então editar o link ou o modo de transporte vale também para o widget). Não usa Glance nem biblioteca nova: é um `AppWidgetProvider` (`FavoritesWidgetProvider`, não exportado) com `RemoteViews`. Um widget só aceita as views básicas, que não usam a fonte nem o desenho do app, então cada card é uma **imagem** desenhada em `Canvas` por `WidgetCards`: o sprite do local sobre o creme, a borda amarela de favorito e o nome na Press Start 2P. Valem os mesmos cuidados dos ícones dos atalhos: sprite ampliado por fator inteiro, sem suavização, letra em múltiplos de 8 px. O painel é sempre o azul escuro com moldura creme e não acompanha o tema Noite ou Dia.

A grade vem do tamanho: `WidgetGrid.forSize(larguraDp, alturaDp)` (puro, testado na JVM) dá de 1 a 4 colunas e de 1 a 3 linhas. O layout `widget_favorites.xml` tem as 12 células e o código esconde as que não cabem; cada card ocupa 72x84 dp, e o `padding` do layout tem de ser igual a `WidgetGrid.PADDING_DP`. O widget não rola: mostra os primeiros favoritos que cabem. Sem favoritos, mostra um aviso (também uma imagem) e o toque abre o app.

O tamanho pede cuidado: `OPTION_APPWIDGET_MIN_HEIGHT` é a altura **na horizontal**, menor que a do retrato, e usá-la fazia o widget perder uma linha. `FavoritesWidget.sizesOf` lê a lista `OPTION_APPWIDGET_SIZES` (Android 12 em diante), um tamanho por orientação; antes disso, usa o par da orientação atual. Quando a grade difere entre as orientações (um tablet que gira), `responsiveViews` entrega um `RemoteViews` por tamanho e o launcher escolhe sozinho, sem esperar o app. Se a grade é a mesma, é um desenho só, porque cada card é uma imagem e elas contam para o limite de memória do widget.

Quem mantém o widget em dia é o `FavoritesWidgetSync`, um singleton iniciado em `MeusLocaisApp` ao lado do `LauncherShortcutsSync`: observa os favoritos, redesenha quando muda id, nome, ícone ou ordem (espera 300 ms de calma e ignora estados iguais) e não faz nada se não há widget na tela. O `FavoritesWidgetProvider` desenha quando o widget é colocado, no reinício do aparelho e quando o usuário o redimensiona (com `goAsync`, porque lê o banco). `updatePeriodMillis` é 0. Mudar só o link ou o modo de transporte não redesenha nada: o card não os mostra, e o toque lê o local do banco.

Duas armadilhas. Cada card tem o seu `PendingIntent` com o **id do local como código de requisição**: o sistema ignora os extras ao comparar, e sem isso todos os cards abririam a rota do último criado. E forçar a parada do app (`am force-stop` ou "Forçar parada" nas configurações) cancela os `PendingIntent`s, então o widget fica sem resposta até o app rodar de novo, quando o `FavoritesWidgetSync` os recria; é comportamento do Android, não do app.

A prévia do seletor de widgets é `res/drawable-nodpi/widget_preview.png`: o layout real renderizado com locais fictícios. Se mudar o desenho do card, gere de novo.

## Atualização pelo próprio app

Em Ajustes, "Verificar atualizações" procura a release mais recente no GitHub e, se ela for mais nova que a instalada, avisa, baixa o APK e abre o instalador do Android. Só age quando o usuário toca: o app não consulta a rede sozinho, nem ao abrir nem em segundo plano. O Android não deixa um app comum instalar nada em silêncio, então o usuário ainda confirma a instalação no diálogo do sistema e, na primeira vez, libera "Instalar apps desconhecidos" para o Meus Locais. O app fecha durante a instalação e é aberto de novo pelo usuário.

O caminho é `UpdateViewModel` (estados em `UpdateUiState`) → `CheckForUpdateUseCase` e `DownloadUpdateUseCase` → `UpdateRepository` (`:domain`) → `GitHubUpdateRepository` (`:data`). Quem decide se há versão nova é o `AppVersion` (`major.minor.patch`; lê `1.1.0`, `v1.2.0` e `1.1.0-debug`, ignora o que vem depois do número e compara em números, então 1.10.0 vem depois de 1.9.0). O `UpdateDialog` é um só diálogo que muda de conteúdo a cada etapa: procurando, versão nova (com o tamanho), baixando (com barra e porcentagem), pronto para instalar e as duas falhas, cada uma com "Tentar de novo". O `ApkInstaller` guarda o que é do Android: saber se a instalação está liberada, abrir a tela que a libera e abrir o instalador. Sem a liberação, o botão "Instalar" leva à tela "Instalar apps desconhecidos" do próprio app e o diálogo explica o passo; ao voltar (`ON_RESUME`) ele lê a liberação de novo e tira a explicação.

Rede e segurança. O `GitHubUpdateRepository` pede `GET /repos/{dono}/{repo}/releases/latest` e o `GitHubReleaseParser` pega o primeiro anexo `.apk`, com o tamanho e o `digest` SHA-256 que o GitHub calcula para cada anexo. Só são acessados os endereços de `UpdateHosts`: `api.github.com`, `github.com` e o servidor de arquivos para onde o download redireciona (hoje `release-assets.githubusercontent.com`, antes `objects.githubusercontent.com`), em HTTPS; cada um dos até 5 redirecionamentos passa pela mesma lista. O APK é gravado em `cache/updates/` como `.part` e só vira `meus-locais-<versão>.apk` se o tamanho e o SHA-256 baterem (`Sha256Copy` calcula o resumo durante a cópia, sem guardar o arquivo na memória); cancelar, falhar ou não conferir apaga o parcial. Por cima disso o Android recusa uma atualização assinada com chave diferente da instalada, o que barra um APK adulterado. O arquivo chega ao instalador por um `FileProvider` que expõe só essa pasta (`res/xml/update_file_paths.xml`).

Limites. A atualização só funciona entre APKs assinados pela mesma chave: as releases até agora usam a chave de debug padrão, e quando o app passar para a chave própria (ideia 12) quem tem a antiga terá de desinstalar uma vez de qualquer jeito. O build de debug tem outro `applicationId`, então ali o botão avisa, mas o APK baixado é o da release, que se instalaria ao lado como outro app. E a Play Store não aceita apps que instalam atualizações por fora dela: ao publicar lá, esta parte (a linha dos Ajustes, a permissão `REQUEST_INSTALL_PACKAGES`, o `FileProvider` e o acesso ao GitHub) tem de sair do app.

## Persistência

- Room, versão 2, esquema exportado em `data/schemas/` (versionado: `1.json` e `2.json`). Ordem salva em `sortOrder`; um novo local entra no fim.
- Migrações em `data/.../local/Migrations.kt`, nunca destrutivas. A 1 → 2 acrescenta a coluna `travelMode TEXT NOT NULL DEFAULT 'driving'`, então quem tinha locais salvos continua indo de carro, como antes. `MigrationTest` (instrumentado) cria um banco na versão 1 com dados, migra, valida o esquema contra o `2.json` e abre pelo Room; o `build.gradle.kts` do `:data` expõe `data/schemas` como assets dos testes por causa disso.
- DataStore (arquivo `settings`) guarda o tema (padrão Noite) e o número de colunas da grade (`grid_columns`, padrão 2). Um valor fora de 2, 3 e 4, ou ausente, volta ao padrão (`GridColumns.fromCount`).
- Backup: `allowBackup=true` com `backup_rules.xml` e `data_extraction_rules.xml` incluindo o banco (e `-wal`/`-shm`) e o diretório do DataStore. Isso não estava no briefing; foi acrescentado para que trocar de aparelho não perca os locais.

## Design system

Pixel art em `core/designsystem`: sprites desenhados em código (`SpriteArt`, catálogo de 17 ícones), paleta Noite/Dia (`PixelColors`), e a fonte Press Start 2P em todos os textos (licença OFL em `docs/licenses/`; ver "Tipografia"). Componentes próprios (`PixelButton`, `PixelFab`, `PixelTextField`, `LocationCard`, `PixelDialog`, toast, barras, estados vazios). A ação principal da Home, adicionar um local, é o `PixelFab`: um botão flutuante amarelo de 64dp no canto inferior direito, por cima da grade, que afunda sobre a própria sombra ao ser tocado. A grade reserva um espaço embaixo (`FabClearance`) para o último card e a dica de reordenar passarem livres por baixo dele. O `LocationCard` é o próprio quadrado claro do ícone, com a estrela, o "i", o ícone e o nome dentro dele. Como o fundo é creme nos dois temas, o conteúdo usa a tinta escura da moldura; por isso o favorito é a estrela cheia (o amarelo some no creme) e ganha também a borda amarela. O Material 3 não é usado.

### Tipografia

Uma fonte só, a Press Start 2P (`res/font/press_start_2p.ttf`), em todos os textos do app. Ela é monoespaçada (cada caractere ocupa 1em de largura), tem um peso só e cobre todos os acentos do português, então os estilos de `PixelTypography` diferem só no tamanho: título 15sp, cabeçalho 11sp, botão 11sp, corpo 10sp, corpo em destaque 11sp (um passo maior, porque não há negrito), pequeno 8sp e pequeno em destaque 9sp. Por ser larga, o texto ocupa mais linhas que numa fonte comum; os campos de texto e as dicas quebram em mais linhas, e os cards da grade têm tamanhos próprios (abaixo).

Limitação da fonte: as maiúsculas acentuadas (Á, É, Ô...) saem do tamanho das minúsculas, então "ÍCONE" lembra "iCONE". Isso aparece nos cabeçalhos e botões, que são escritos em maiúsculas por `uppercase()`. É uma característica do desenho da fonte, e o app não a contorna: nenhuma outra fonte é usada.

### Colunas da grade

Os Ajustes têm um seletor de 2, 3 ou 4 colunas (padrão 2), que vale para o Início e para Favoritos. O número chega a cada tela pelo `UiState` (`columns`), e a tela só deixa de carregar depois de lê-lo, então a grade não pisca em 2 colunas ao abrir. A grade usa `GridCells.Fixed`, porque agora é o usuário quem escolhe a contagem, e o espaço entre cards encolhe com ela (14, 10 e 8dp; `GridColumns.cardSpacing`).

O card se ajusta à largura que recebe, não ao número de colunas (`CardLook`, escolhido por `BoxWithConstraints`), porque 3 colunas num celular de 320dp dão um card mais estreito que 3 num de 412dp. Num celular de ~390dp:

| Colunas | Largura do card | Ícone | Glifo | Nome | Estrela e "i" |
|---|---|---|---|---|---|
| 2 | ~173dp (a partir de 140dp) | 76dp | 20dp | 12sp, 2 linhas | nos cantos de cima, alvo de 44dp |
| 3 | ~113dp (de 100 a 140dp) | 59dp | 17dp | 8sp, 3 linhas | em uma fileira acima do ícone, metade da largura cada, 36dp de altura |
| 4 | ~84dp (abaixo de 100dp) | 47dp | 14dp | 6sp, 3 linhas | idem, 32dp de altura |

Nas duas faixas estreitas a estrela e o "i" saem de cima do ícone porque os alvos de toque dos cantos invadiriam a área que abre a rota. O nome reserva sempre o número de linhas da faixa, numa altura fixa (altura da linha × linhas), então os cards de nome curto e longo têm a mesma altura. Como a fonte é monoespaçada e larga, o nome vai ficando menor e ganha uma linha a mais nas faixas estreitas: com 4 colunas, 6sp dá cerca de 10 caracteres por linha e um nome de 24 caracteres cabe em três; uma palavra mais longa que isso pode ser quebrada no meio, o que continua aceito. O ícone (16 px) e os glifos (9 px) são ampliados em escala inteira, então os tamanhos acima foram escolhidos para cair nela nas densidades comuns. O ícone do app é gerado por `tools/make_launcher_icon.py`.

## Decisões e desvios do briefing

- **Seleção de ícone como tela própria** (rota `icons/{icon}`), como pede a lista de 7 telas, e não como diálogo.
- **Hilt só no `:app`.** O domínio fica puro; por isso os casos de uso são fornecidos por `@Provides`.
- **Rota por coordenadas quando há.** Um link `/place/Nome/@lat,lng` abre a rota para o ponto; a tela de detalhes continua mostrando o nome do lugar.
- **Compose BoM 2026.09.00.** Versões mais novas do Compose exigem `compileSdk 37.1`, que não está instalada nesta máquina. O app compila com `compileSdk 37` (targetSdk 36, minSdk 26). Instalando o SDK 37.1 é possível subir o BoM.
- **Contorno do Hilt com Kotlin 2.5.** O processador do Hilt 2.61 traz um `kotlin-metadata-jvm` que só lê metadados até o Kotlin 2.4; `app/build.gradle.kts` alinha essa biblioteca à versão do compilador.
- **Espresso 3.7.0 nos testes de UI.** O Compose test traz o 3.5.0, que falha no Android 17 (reflexão em `InputManager.getInstance`).
- **Toolchain:** AGP 9.5.3 (Kotlin embutido), Gradle 9.6.1, Kotlin 2.5.0, KSP, JDK 17.

## Como compilar e testar

Defina `JAVA_HOME` para um JDK 17 e rode na raiz do projeto.

```powershell
.\gradlew.bat :domain:test :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest :data:connectedDebugAndroidTest
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

- O primeiro comando roda na JVM (108 testes no `:domain`: casos de uso, interpretação de links, incluindo URLs reais que links curtos resolveram, as regras de crescimento do cenário, as colunas da grade, a leitura do texto compartilhado, o modo de transporte, o plano dos atalhos do launcher e a versão e a verificação da atualização; 82 no `:app`: os ViewModels, com MockK e `MainDispatcherRule`, os ids dos atalhos e a grade do widget; 11 no `:data`: o mapeamento do banco e, da atualização, a lista de hosts e a cópia com SHA-256). O segundo precisa de um aparelho ou emulador conectado (105 testes instrumentados no `:app`: UI Compose nas telas stateless, o diálogo de atualização e o `FileProvider`, os atalhos do launcher e o widget, cujo `RemoteViews` é montado e inflado sem launcher; 27 no `:data`: Room, a migração 1 → 2, o DataStore e a leitura da resposta do GitHub, que precisa do `org.json` de verdade). O `connectedAndroidTest` desinstala o app do aparelho ao terminar.
- `domain/src/testFixtures` guarda o `FakeLocationRepository`, o `FakeSettingsRepository` e o `FakeUpdateRepository`, compartilhados entre os testes do `:domain` e dos ViewModels do `:app`.
- **Assinatura do release:** o `assembleRelease` lê `keystore.properties` na raiz (ignorado pelo git) com `storeFile`, `storePassword`, `keyAlias` e `keyPassword`. Sem esse arquivo, o APK de release sai sem assinar. O R8 e o encolhimento de recursos ficam ligados no release.
- O build de debug usa o sufixo `.debug` no `applicationId`, então convive com o release no mesmo aparelho.
