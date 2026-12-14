# Meus Locais — arquitetura

Aplicativo Android nativo, offline-first, sem login e sem backend. O usuário salva destinos (link do Google Maps, nome e ícone pixel art) e abre a rota até eles com um toque. Este documento descreve como o código está organizado, como a integração com o Google Maps funciona e como compilar e testar.

## Módulos

O projeto tem três módulos Gradle. A direção das dependências é sempre `app → data → domain` e `app → domain`; o `domain` não conhece ninguém.

| Módulo | Tipo | Responsabilidade |
|---|---|---|
| `:domain` | Kotlin/JVM puro | Modelo `Location`, contratos de repositório, interpretação de links do Maps e todos os casos de uso. Não tem Android, Room, Hilt nem Compose no classpath. |
| `:data` | Biblioteca Android | Room (`meus_locais.db`), DataStore (tema e colunas da grade), resolvedor de links curtos por `HttpURLConnection`. Expõe só `DataGraph`, que esconde Room e DataStore do resto do app. |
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

Splash, Início (grade, busca e reordenação por arrastar), Cadastro/Edição (mesma tela), Seleção de ícone, Detalhes, Favoritos e Ajustes (com "Gerenciar locais"). Barra inferior em Início, Favoritos e Ajustes.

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

Um local guarda o link colado, um destino normalizado (texto e/ou latitude e longitude) e nada mais sobre a rota. A rota é montada na hora de abrir, pela URL oficial de direções:

```
https://www.google.com/maps/dir/?api=1&destination=<destino>&travelmode=driving
```

A origem é **omitida** de propósito: o Google Maps usa a localização atual do aparelho, então o app não pede nenhuma permissão de localização.

### Ao salvar

1. `ValidateMapsLinkUseCase` extrai a URL do texto colado (aceita o texto de "Compartilhar" do Maps e links sem `https://`).
2. Link curto (`maps.app.goo.gl`, `goo.gl/maps`) é resolvido pela rede (`HttpMapsLinkResolver`): até 5 redirecionamentos, 8 s de timeout, e só conecta a esses hosts.
3. `MapsLinkParser` lê a URL longa na ordem de confiança: pino `!3d!4d` → parâmetros `destination`/`daddr`/`q`/`query` → texto do caminho (`/place/`, `/search/`, `/dir/`) → `@lat,lng` somente em `/place/`.
4. Um link que só mostra uma região do mapa, um `place_id` sem coordenadas ou um domínio que não é do Google **não** vira destino. O app prefere recusar a abrir uma rota errada. Não há geocodificador próprio.

### Ao abrir

`BuildDirectionsUrlUseCase` prefere latitude/longitude quando existem e usa o texto do destino caso contrário. Um local sem destino utilizável não tem rota: o toque mostra um aviso em vez de abrir algo errado.

`ExternalLaunchers.openRoute` tenta primeiro um `ACTION_VIEW` restrito ao pacote `com.google.android.apps.maps` e, se o Maps não estiver instalado, repete sem o pacote (abre no navegador). Não precisa de `<queries>`. A única permissão do manifesto é `INTERNET`, usada apenas para resolver links curtos.

## Persistência

- Room, versão 1, esquema exportado em `data/schemas/` (versionado). Ordem salva em `sortOrder`; um novo local entra no fim.
- DataStore (arquivo `settings`) guarda o tema (padrão Noite) e o número de colunas da grade (`grid_columns`, padrão 2). Um valor fora de 2, 3 e 4, ou ausente, volta ao padrão (`GridColumns.fromCount`).
- Backup: `allowBackup=true` com `backup_rules.xml` e `data_extraction_rules.xml` incluindo o banco (e `-wal`/`-shm`) e o diretório do DataStore. Isso não estava no briefing; foi acrescentado para que trocar de aparelho não perca os locais.

## Design system

Pixel art em `core/designsystem`: sprites desenhados em código (`SpriteArt`, catálogo de 17 ícones), paleta Noite/Dia (`PixelColors`), fonte Press Start 2P para títulos (licença OFL em `docs/licenses/`) e fonte padrão do sistema para o corpo. Componentes próprios (`PixelButton`, `PixelFab`, `PixelTextField`, `LocationCard`, `PixelDialog`, toast, barras, estados vazios). A ação principal da Home, adicionar um local, é o `PixelFab`: um botão flutuante amarelo de 64dp no canto inferior direito, por cima da grade, que afunda sobre a própria sombra ao ser tocado. A grade reserva um espaço embaixo (`FabClearance`) para o último card e a dica de reordenar passarem livres por baixo dele. O `LocationCard` é o próprio quadrado claro do ícone, com a estrela, o "i", o ícone e o nome dentro dele. Como o fundo é creme nos dois temas, o conteúdo usa a tinta escura da moldura; por isso o favorito é a estrela cheia (o amarelo some no creme) e ganha também a borda amarela. O Material 3 não é usado.

### Colunas da grade

Os Ajustes têm um seletor de 2, 3 ou 4 colunas (padrão 2), que vale para o Início e para Favoritos. O número chega a cada tela pelo `UiState` (`columns`), e a tela só deixa de carregar depois de lê-lo, então a grade não pisca em 2 colunas ao abrir. A grade usa `GridCells.Fixed`, porque agora é o usuário quem escolhe a contagem, e o espaço entre cards encolhe com ela (14, 10 e 8dp; `GridColumns.cardSpacing`).

O card se ajusta à largura que recebe, não ao número de colunas (`CardLook`, escolhido por `BoxWithConstraints`), porque 3 colunas num celular de 320dp dão um card mais estreito que 3 num de 412dp. Num celular de ~390dp:

| Colunas | Largura do card | Ícone | Glifo | Nome | Estrela e "i" |
|---|---|---|---|---|---|
| 2 | ~173dp (a partir de 140dp) | 76dp | 20dp | 18sp | nos cantos de cima, alvo de 44dp |
| 3 | ~113dp (de 100 a 140dp) | 59dp | 17dp | 14sp | em uma fileira acima do ícone, metade da largura cada, 36dp de altura |
| 4 | ~84dp (abaixo de 100dp) | 47dp | 14dp | 11sp | idem, 32dp de altura |

Nas duas faixas estreitas a estrela e o "i" saem de cima do ícone porque os alvos de toque dos cantos invadiriam a área que abre a rota. O nome reserva sempre duas linhas (na altura do texto, que acompanha a fonte do sistema), então os cards de nome curto e longo têm a mesma altura; um nome de 24 caracteres cabe inteiro em duas linhas até com 4 colunas, mas uma palavra longa pode ser quebrada no meio ali. O ícone (16 px) e os glifos (9 px) são ampliados em escala inteira, então os tamanhos acima foram escolhidos para cair nela nas densidades comuns. O ícone do app é gerado por `tools/make_launcher_icon.py`.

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

- O primeiro comando roda na JVM (64 testes no `:domain`: casos de uso, interpretação de links, incluindo URLs reais que links curtos resolveram, as regras de crescimento do cenário e as colunas da grade; 38 nos ViewModels do `:app`, com MockK e `MainDispatcherRule`). O segundo precisa de um aparelho ou emulador conectado (51 testes de UI Compose nas telas stateless do `:app`; 13 testes de Room e DataStore no `:data`). O `connectedAndroidTest` desinstala o app do aparelho ao terminar.
- `domain/src/testFixtures` guarda o `FakeLocationRepository` e o `FakeSettingsRepository`, compartilhados entre os testes do `:domain` e dos ViewModels do `:app`.
- **Assinatura do release:** o `assembleRelease` lê `keystore.properties` na raiz (ignorado pelo git) com `storeFile`, `storePassword`, `keyAlias` e `keyPassword`. Sem esse arquivo, o APK de release sai sem assinar. O R8 e o encolhimento de recursos ficam ligados no release.
- O build de debug usa o sufixo `.debug` no `applicationId`, então convive com o release no mesmo aparelho.
