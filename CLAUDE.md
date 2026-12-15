# Meus Locais

App Android nativo (Kotlin, Jetpack Compose) em português do Brasil: o usuário salva destinos do Google Maps como atalhos numa grade e um toque abre a rota a partir da localização atual. Offline-first, sem login, sem backend e sem permissão de localização. O repositório é **público**.

Leia primeiro [docs/arquitetura.md](docs/arquitetura.md) (como o código está organizado, a integração com o Maps, o cenário que cresce, as colunas da grade e as decisões) e [docs/ideias.md](docs/ideias.md) (o que vem a seguir e o estado de cada ideia). O [README](README.md) é a vitrine do projeto.

## Módulos

`:domain` (Kotlin/JVM puro) ← `:data` (Room, DataStore, resolvedor de link curto) ← `:app` (Compose, ViewModels, navegação, design system, Hilt). A dependência vai sempre para dentro: `:app` conhece `:data` e `:domain`, `:data` conhece `:domain`, e o `:domain` não conhece ninguém.

- **O `:domain` não pode ter Android, Room, Hilt nem Compose no classpath.** Regras de negócio, interpretação de links e casos de uso ficam lá e são testados na JVM.
- **Hilt só no `:app`.** Os casos de uso são construídos por `@Provides` em `app/.../di/AppModule.kt`; um caso de uso novo precisa entrar ali.
- Pacote raiz: `com.rodrigoleao.meuslocais`. Identificadores de código em inglês; textos da interface, KDoc, comentários, nomes de teste e mensagens de commit em português.

## Comandos

Precisa de JDK 17 em `JAVA_HOME` e do Android SDK (plataforma 37). Na raiz do projeto, no PowerShell:

```powershell
.\gradlew.bat :domain:test :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest :data:connectedDebugAndroidTest
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

- O primeiro roda na JVM e basta para o domínio e os ViewModels. Um teste só: `:domain:test --tests "*MapsLinkParserTest"`.
- O segundo precisa de aparelho ou emulador conectado e **desinstala o app ao terminar**. Uma classe só: `-Pandroid.testInstrumentationRunnerArguments.class=<classe completa>`.
- O debug tem o sufixo `.debug` no `applicationId` e convive com o release no mesmo aparelho.
- Depois de mexer em código, compile também os testes (`compileDebugAndroidTestKotlin`, `compileDebugUnitTestKotlin`), que quebram em silêncio quando uma assinatura muda.

## Convenções do código

- **Telas em duas partes:** `XScreen` liga ao ViewModel (Hilt) e trata efeitos como toast e navegação; `XContent` é sem estado de ViewModel, só recebe `UiState` e devolve eventos. Os testes de UI exercitam os `XContent`.
- Estado em `StateFlow` com `WhileSubscribed`. Eventos de uma vez só (salvou, link inválido) saem por `Channel` → `Flow`. Resultados entre telas (ícone escolhido, "local atualizado") passam pelo `savedStateHandle` do `NavBackStackEntry` e são consumidos ao serem lidos.
- O formulário guarda nome, link e ícone no `SavedStateHandle`, para sobreviver à morte do processo.
- **Design system próprio, sem Material 3.** Componentes em `core/designsystem` (`PixelButton`, `PixelFab`, `PixelTextField`, `LocationCard`, `PixelDialog`...). Reaproveite-os em vez de criar variações; cores vêm de `PixelColors` (tema Noite e Dia), e **todos** os textos usam a Press Start 2P (`PixelTypography`): é monoespaçada, tem um peso só (sem negrito, o destaque é um passo de tamanho) e não se usa outra fonte.
- Textos da interface em `strings.xml`, nunca no código.
- Navegue para o cadastro com `Routes.add()`, nunca com `Routes.ADD`: a constante é o padrão da rota, com `{shared}` literal. O "Compartilhar" do Maps chega por `MainActivity` (`singleTask`) → `MainViewModel.sharedText` → `AppRoot` → `add?shared=`.
- Mudou um campo de `Location`? Suba a versão do Room e **escreva a migração**; o esquema exportado em `data/schemas/` é versionado e precisa ir no commit. Hoje a versão é 2. A migração entra em `data/.../local/Migrations.kt` (e em `ALL_MIGRATIONS`), com teste em `MigrationTest`; nunca use `fallbackToDestructiveMigration()`.

## Integração com o Maps (não relaxar)

- A rota é montada na hora por `BuildDirectionsUrlUseCase`, na URL oficial de direções, **sem origem**: o Maps usa a localização atual e o app não pede permissão de localização. O `travelmode` vem do `TravelMode` do local (`driving`, `walking`, `transit` ou `bicycling`), cujo `id` é o valor que o Maps aceita e o que o banco guarda: não o renomeie. O manifesto tem só duas permissões: `INTERNET` (links curtos e atualização) e `REQUEST_INSTALL_PACKAGES` (só a atualização, ver abaixo).
- `MapsLinkParser` lê o link na ordem de confiança descrita em `docs/arquitetura.md`. **O app prefere recusar a abrir uma rota errada:** link que só mostra uma região, `place_id` sem coordenadas ou domínio que não é do Google não vira destino. Não há geocodificador, e não deve haver.
- O `HttpMapsLinkResolver` só conecta a `maps.app.goo.gl` e `goo.gl/maps` (até 5 redirecionamentos, 8 s). Não amplie a lista de hosts sem motivo.

## Atalhos do launcher

- O atalho guarda só o id do local (`local-<id>`, `LauncherShortcuts.shortcutId`); o destino é a `RouteShortcutActivity`, que lê o local do banco a cada toque e monta a rota pelo `BuildDirectionsUrlUseCase`. Ela **não é exportada**: não a exporte nem ponha a URL da rota dentro do atalho, ou o atalho fixado deixa de acompanhar as edições.
- Quem mantém os atalhos em dia é o `LauncherShortcutsSync`, iniciado em `MeusLocaisApp`. **Nenhuma tela nem ViewModel publica atalho.** Quem decide o que publicar é o `PlanShortcutsUseCase` (`:domain`).
- O `updateShortcuts` de um favorito fixado leva o mesmo rank que ele tem nos dinâmicos (`LauncherShortcuts.infosFor`); com o rank padrão ele pula para o topo do toque longo.

## Widget dos favoritos

- É `AppWidgetProvider` + `RemoteViews`, sem Glance. Cada card é uma **imagem** desenhada por `WidgetCards` (a fonte pixel e o desenho do app não valem em `RemoteViews`): não ponha `TextView` nem cor de tema no layout. O painel é sempre azul escuro.
- O toque abre `RouteShortcutActivity.intent(...)` num `PendingIntent` cujo **código de requisição é o id do local**; sem isso todos os cards abririam a rota do último. O provedor não é exportado.
- **Nenhuma tela nem ViewModel atualiza o widget:** quem faz isso é o `FavoritesWidgetSync`, iniciado em `MeusLocaisApp`. O que cabe vem de `WidgetGrid.forSize`; o `padding` de `widget_favorites.xml` tem de ser igual a `WidgetGrid.PADDING_DP`.
- Leia o tamanho por `FavoritesWidget.sizesOf`, nunca direto de `OPTION_APPWIDGET_MIN_HEIGHT`: é a altura na horizontal e faz o widget perder linhas no retrato.
- Mudou o desenho do card? Gere de novo `res/drawable-nodpi/widget_preview.png`, só com locais fictícios.

## Atualização pelo próprio app

- **É manual:** só o toque em "Verificar atualizações" (Ajustes) consulta o GitHub. Não consulte a rede ao abrir o app nem em segundo plano.
- Os endereços que ela acessa são os de `UpdateHosts` (`:data`): a API do GitHub, `github.com` e o servidor de arquivos de onde o download é servido, só em HTTPS, e cada redirecionamento passa pela mesma lista. Não a amplie sem motivo. O repositório consultado está em `GitHubUpdateRepository.LATEST_RELEASE_URL`.
- O APK só é entregue ao instalador depois que o tamanho e o SHA-256 da release batem; não pule essa conferência. Quem entrega o arquivo é o `FileProvider`, que expõe só `cache/updates/`: `res/xml/update_file_paths.xml` e a pasta de `DataGraph.updateRepository` têm de continuar iguais.
- O app **não instala sozinho**: abre o instalador do Android (`ApkInstaller`), que pede a confirmação, e antes disso o usuário libera "Instalar apps desconhecidos" para o app. Quem decide se há versão nova é o `AppVersion` (`:domain`), em números.
- A atualização só vale entre APKs assinados pela mesma chave. A Play Store **não aceita** essa função: ao publicar lá (ideias 12 a 14), tire a linha dos Ajustes, a permissão `REQUEST_INSTALL_PACKAGES`, o `FileProvider` e o acesso ao GitHub.
- Para conferir o fluxo inteiro no emulador, instale uma build de release com `versionCode`/`versionName` **menores** que os da última release publicada (mude os dois em `app/build.gradle.kts` só para isso, assine com a mesma chave das releases e desfaça a mudança), libere a instalação com `adb shell appops set <pacote> REQUEST_INSTALL_PACKAGES allow` e toque no botão: ele baixa a release de verdade e o Android pergunta se quer atualizar.

## Testes

- `domain/src/testFixtures` tem `FakeLocationRepository`, `FakeSettingsRepository` e `FakeUpdateRepository`, compartilhados entre o `:domain` e os ViewModels do `:app`. Prefira-os a mocks de repositório.
- ViewModels: MockK e `MainDispatcherRule`. UI: `createComposeRule()` permite **um** `setContent` por teste, então mude o estado com `mutableStateOf` em vez de recompor. Os testes de UI não podem depender da altura da tela (o tablet em paisagem tem ~600dp): quem clica ou confere algo abaixo da dobra de uma tela que rola chama `performScrollTo()` antes.
- Testes instrumentados **não escrevem no `ShortcutManager`**: o app publica os atalhos dele ao subir e os dois se atropelariam. Teste os `ShortcutInfo` montados (`infosFor`, `info`) e confira a publicação no emulador com `adb shell dumpsys shortcut`.
- Os testes do widget montam o `RemoteViews` e o inflam (`apply`), sem launcher: o que eles não cobrem (o toque de cada card, o gesto de redimensionar) confira no emulador, colocando o widget pelo seletor do launcher. `am force-stop` no app cancela os `PendingIntent`s do widget; abra o app de novo antes de tocar nele.
- Um pai clicável funde a semântica dos filhos: para medir um `Text` dentro de um card use `useUnmergedTree = true`.
- Os fixtures de URL do Maps devem ser lugares públicos e conhecidos ou links inventados. Nunca cole um link real de uma pessoa.
- Ao criar ou remover testes, atualize as contagens em `docs/arquitetura.md` (seção "Como compilar e testar").

## Armadilhas conhecidas

- **KSP instável:** `kspDebugKotlin` e `kspReleaseKotlin` às vezes falham com "Number of loaded files in snapshots differs" ou erro de cache. Rode o mesmo comando de novo; se persistir, apague as pastas `kspCaches` em `build/`.
- Espresso fixado em 3.7.0 nos testes de UI: o que vem com o Compose test falha no Android 17.
- O processador do Hilt 2.61 lê metadados só até o Kotlin 2.4, e o projeto usa o 2.5; `app/build.gradle.kts` alinha o `kotlin-metadata-jvm` à versão do compilador. Não remova.
- `compileSdk` 37 (targetSdk 36, minSdk 26) e Compose BoM 2026.09.00: subir o BoM exige o SDK 37.1.
- Nomes longos no card de 4 colunas podem quebrar uma palavra no meio; está documentado e aceito.

## Repositório público: o que nunca entra

- Caminhos da máquina de quem desenvolve, e-mails, nomes de outros projetos ou empresas, links reais de terceiros.
- Chaves de assinatura (`*.jks`, `*.keystore`), `keystore.properties`, `local.properties`, senhas, tokens, APKs e `build/` (o `.gitignore` já cobre os arquivos; conferir o `git status` antes de commitar).
- **Assinatura:** o `assembleRelease` lê `keystore.properties` na raiz (fora do git). Sem ele, o APK sai sem assinar. Os APKs das releases 1.0.0, 1.1.0 e 1.2.0 estão assinados com a chave de debug padrão do Android, o que serve para instalar e testar, mas não para a Play Store (ver `docs/ideias.md`, item 12). Nunca reaproveite a chave de outro projeto.

## Git

Branch `main`. Mensagens de commit em português, com título curto no presente (por exemplo, "Adiciona README, licença MIT e screenshots"), com o porquê no corpo. **Só faça commit, push, release ou PR quando o dono do projeto pedir.**

## Documentação

- Mudou a arquitetura, uma regra do Maps ou o comportamento de uma tela? Atualize `docs/arquitetura.md` na mesma mudança. Mudou uma ideia de estado? Atualize `docs/ideias.md`.
- Texto em Markdown: **cada parágrafo, item de lista ou citação numa linha só**, sem quebrar em colunas; linha nova só onde a sintaxe pede (parágrafos, itens, títulos, tabelas, blocos de código).
- Screenshots do README ficam em `docs/screenshots/` e usam locais fictícios.
