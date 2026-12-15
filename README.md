# Meus Locais

**Salve. Acesse. Chegue mais rápido!**

App Android nativo que guarda seus destinos como atalhos numa grade. Cole o link de um lugar do Google Maps, dê um nome e escolha um ícone pixel art; depois, um toque no atalho abre a rota no Google Maps a partir de onde você está. Funciona offline, sem conta, sem login e sem servidor, e não pede permissão de localização.

## Screenshots

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/01_inicio_2_colunas.png" width="150"/><br/>
      <sub><b>Início, 2 colunas</b><br/>Grade de atalhos com busca, o cenário que cresce a cada local salvo e o botão flutuante de adicionar. Favoritos têm borda amarela e estrela cheia.</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/02_inicio_3_colunas.png" width="150"/><br/>
      <sub><b>3 colunas</b><br/>Os cards encolhem e a estrela e o "i" passam para uma fileira acima do ícone.</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/03_inicio_4_colunas.png" width="150"/><br/>
      <sub><b>4 colunas</b><br/>Mais locais por tela, com o nome em até três linhas.</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/04_ajustes.png" width="150"/><br/>
      <sub><b>Ajustes</b><br/>Tema Noite ou Dia, número de colunas da grade e gerenciamento dos locais.</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/05_modo_de_transporte.png" width="150"/><br/>
      <sub><b>Como ir</b><br/>Cada local abre a rota no seu modo: carro, a pé, transporte público ou bicicleta.</sub>
    </td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/06_widget.png" width="420"/><br/>
  <sub><b>Widget dos favoritos</b><br/>Os favoritos na tela inicial; um toque abre a rota. O número de colunas e de linhas acompanha o tamanho do widget.</sub>
</p>

> Screenshots do app com locais fictícios de exemplo. A imagem do widget é o layout real do widget desenhado com locais fictícios.

## Funcionalidades

- **Salvar destinos:** link do Google Maps (longo ou encurtado, e também o texto do "Compartilhar"), nome de até 24 caracteres e um entre 17 ícones pixel art. Dá para editar e excluir.
- **Compartilhar direto do Maps:** no Google Maps, toque em Compartilhar e escolha Meus Locais. O cadastro abre com o link e o nome do lugar já preenchidos.
- **Rota com um toque:** abre o Google Maps pela URL oficial de direções, sem origem, então ele usa a localização atual do aparelho. Se o Maps não estiver instalado, abre no navegador.
- **Modo de transporte por local:** carro, a pé, transporte público ou bicicleta, escolhido no cadastro. A rota abre no modo do local.
- **Atalhos do launcher:** o toque longo no ícone do app mostra os favoritos e abre a rota direto, e qualquer local pode ser fixado na tela inicial pelos Detalhes.
- **Widget dos favoritos:** coloque pelo seletor de widgets do launcher; ele mostra os favoritos em cards, de 1 a 4 colunas e de 1 a 3 linhas conforme o tamanho que você der a ele, e um toque abre a rota no modo de transporte do local.
- **Atualização pelo próprio app:** em Ajustes, "Verificar atualizações" procura a release mais nova no GitHub, avisa, baixa o APK e abre o instalador do Android. O Android ainda pede a sua confirmação e, na primeira vez, que você libere "Instalar apps desconhecidos" para o app. Só age quando você toca no botão.
- **Favoritos** numa aba própria, **busca** por nome (ignora acentos e maiúsculas) e **reordenação** arrastando os cards.
- **Grade de 2, 3 ou 4 colunas**, escolhida nos Ajustes, com o card se ajustando à largura de cada opção.
- **Cenário que cresce:** a cada local salvo, o banner da Home ganha uma peça (uma pessoa, uma casa, um carro, um prédio que ganha andares, postes), até 26 locais.
- **Temas Noite e Dia**, com um design system pixel art próprio, sem Material, e a fonte Press Start 2P em todos os textos.
- **Offline:** tudo fica no aparelho. A rede só é usada quando você pede: para abrir links curtos (`maps.app.goo.gl` e `goo.gl/maps`) na hora de salvar e para "Verificar atualizações" (GitHub).

O app prefere recusar a abrir uma rota errada: um link que só mostra uma região do mapa, um `place_id` sem coordenadas ou um domínio que não é do Google não vira destino.

## Stack

| Camada | Tecnologia |
|---|---|
| Linguagem | Kotlin 2.5 |
| UI | Jetpack Compose (BoM 2026.09.00) com design system próprio |
| Arquitetura | Clean Architecture em 3 módulos + MVVM |
| Injeção de dependência | Hilt (só no `:app`) |
| Banco de dados | Room |
| Preferências | DataStore |
| Navegação | Navigation Compose |
| Assíncrono | Coroutines e Flow |
| Reordenar | `sh.calvin.reorderable` |
| Testes | JUnit 4, MockK, Truth, Compose UI test e Espresso |
| Build | AGP 9.5.3, Gradle 9.6.1, KSP, JDK 17 |
| minSdk / targetSdk / compileSdk | 26 (Android 8.0+) / 36 / 37 |

## Estrutura

| Módulo | Responsabilidade |
|---|---|
| `:domain` | Kotlin/JVM puro: modelo, contratos de repositório, interpretação de links do Maps e casos de uso |
| `:data` | Room, DataStore e o resolvedor de links curtos |
| `:app` | Telas em Compose, ViewModels, navegação, design system e Hilt |

As dependências vão sempre de `:app` para `:data` e `:domain`, e de `:data` para `:domain`; o `:domain` não conhece ninguém. O fluxo de dados, a integração com o Google Maps, o cenário que cresce e as decisões do projeto estão em [docs/arquitetura.md](docs/arquitetura.md).

## Como compilar e testar

Precisa de JDK 17 e do Android SDK com a plataforma 37. Aponte `JAVA_HOME` para o JDK 17 e rode na raiz do projeto (no Windows, `.\gradlew.bat`).

```
./gradlew :app:assembleDebug
./gradlew :domain:test :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest :data:connectedDebugAndroidTest
./gradlew :app:assembleRelease
```

O segundo comando roda na JVM (domínio e ViewModels). O terceiro precisa de um aparelho ou emulador conectado (UI em Compose, Room e DataStore) e desinstala o app ao terminar. O build de debug usa o sufixo `.debug` no pacote, então convive com o de release no mesmo aparelho.

### Assinatura do release

O `assembleRelease` lê um `keystore.properties` na raiz do projeto, que fica fora do git, com estas chaves:

```
storeFile=meu-keystore.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Sem esse arquivo, o APK de release sai sem assinar e não instala. O R8 e o encolhimento de recursos ficam ligados no release.

## Créditos

A fonte Press Start 2P, de CodeMan38 (The Press Start 2P Project Authors), é usada sob a SIL Open Font License 1.1. A licença completa está em [docs/licenses/PressStart2P-OFL.txt](docs/licenses/PressStart2P-OFL.txt).

## Licença

O código é distribuído sob a licença MIT, em [LICENSE](LICENSE). A fonte mantém a licença própria, citada acima.
