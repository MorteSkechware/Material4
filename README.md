# Material 4

Um sistema de design com visual próprio: cantos de curva contínua, cores lisas e um progresso que enche por dentro das peças e acende o contorno. Tem um módulo para Android, em Kotlin e Jetpack Compose, e uma versão web em preparação, em HTML, CSS e JavaScript.

![Ícone de app e robô enchendo em verde durante o download e esvaziando em vermelho na desinstalação](docs/img/progresso.png)

> Projeto independente de [@MorteSkechware](https://github.com/MorteSkechware), inspirado nas ideias do Material 3 Expressive. Não é um produto do Google nem tem ligação com ele.

## Instalar o app de demonstração

1. No celular, abra a página de [lançamentos](https://github.com/MorteSkechware/Material4/releases) e baixe o APK mais recente.
2. Abra o arquivo e, se o Android pedir, permita instalar apps dessa fonte.

Funciona do Android 7 em diante.

O app mostra todas as peças funcionando. O download e a desinstalação dentro dele são simulações.

## Usar como tela inicial

![Tela inicial com relógio, instalação em andamento e apps fixados; lista com busca; opções ao segurar um app; dock circular](docs/img/tela-inicial.png)

O app **Material 4 Início** substitui a tela inicial do celular:

- Arraste para cima, ou toque na busca, para ver todos os apps e buscar.
- Segure um app para abrir, fixar na tela inicial, ver as informações ou desinstalar.
- Segure e arraste para mudar de lugar. Solte um app no meio de outro para criar uma pasta.
- Segure um espaço vazio para adicionar widgets ou mudar o papel de parede. Os widgets ficam em uma pilha embaixo do relógio: deslize para o lado para trocar, e segure um deles para mudar o tamanho ou remover.
- O botão verde abre o dock circular com os apps fixados, inclusive os das pastas.
- Instalações em andamento aparecem com o ícone do app enchendo, do Android 10 em diante.

Instale, abra e toque em “Usar como tela inicial”. Para voltar à anterior, abra as configurações do Android, busque por “app de início” e escolha a outra. Cabem até 20 apps ou pastas, e as pastas não têm limite de apps. Ainda não há apps do perfil de trabalho.

![Tela com pastas, app sendo solto sobre outro, opções da pasta e pasta aberta](docs/img/pastas.png)

![Pilha de widgets, opções da tela, opções de um widget e lista de widgets, com exemplos](docs/img/widgets.png)

## O que torna o Material 4 diferente

- **Progresso sem barra reta.** A peça enche por dentro, com a superfície em onda, enquanto o contorno acende.
- **Desinstalar é o inverso.** Tudo fica vermelho, começa cheio e esvazia até 0%.
- **O ícone do app é o download.** Ele começa cinza e ganha cor de baixo para cima.
- **Ícones iguais.** Todos os apps ganham o mesmo recorte, sem caixa em volta.
- **Movimento com molas.** As formas se transformam ao toque, de modo suave.
- **Leve em aparelhos simples.** Com até 4 GB de RAM ou Android anterior ao 12, brilho, sombras e desfoque são desligados.

## Peças

![Tela inicial do app de demonstração e galeria com botões, controle deslizante, barras, lista e menu flutuante](docs/img/pecas.png)

| Grupo | Peças |
| --- | --- |
| Ações | `M4Button`, `M4GhostButton`, `M4IconButton`, `M4ButtonGroup`, `M4SplitButton`, `M4FabMenu` |
| Navegação | `M4NavigationBar`, `M4FloatingToolbar`, `M4Drawer`, `M4GhostDrawer`, `RotaryAppDockSheet` |
| Progresso | `AppIconProgress`, `AndroidHeadProgress`, `Material4UpgradeProgress`, `ProgressCaption`, `M4LoadingIndicator` |
| Avisos | `NotificationCapsule`, `M4ConfirmDialog`, `M4MessageDialog` |
| Controles e listas | `M4Switch`, `M4Slider`, `M4SegmentedList` |
| Formas | `M4MorphShape`, `m4Shape`, `M4Pill` |

### Segurar um ícone

O ícone aparece maior em um cartão logo acima, com o nome e as opções.

<img src="docs/img/segurar-icone.png" alt="Cartão com o ícone Contatos ampliado e as opções Abrir, Fixar, Informações e Desinstalar" width="360">

### Notificação

Translúcida, sem contorno e com um ícone pequeno, que também pode mostrar um download.

<img src="docs/img/notificacao.png" alt="Quatro notificações escuras e translúcidas, cada uma com um ícone pequeno à esquerda" width="360">

## Usar no seu app Android

São duas bibliotecas, e você escolhe quanto quer usar:

| Biblioteca | O que traz |
| --- | --- |
| `com.lvl3234.material4:materiais` | Só o visual: tema, botões, progresso, notificação, dock, busca e as outras peças |
| `com.lvl3234.material4:funcoes` | Modo dev, tile, inspetor, lista de apps, instalações, widgets e tela inicial. Já inclui os materiais |

Elas ainda não estão em um repositório público. Gere os pacotes com `./gradlew publishAllPublicationsToPacoteRepository`, dentro de `android/`, e copie `android/build/maven` para o seu projeto:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories { maven(uri("maven")); google(); mavenCentral() }
}

// build.gradle.kts do app
dependencies { implementation("com.lvl3234.material4:materiais:3.2.0") }
```

Depois, envolva a tela com o tema:

```kotlin
Material4Theme {
    Column {
        M4Button("Salvar", onClick = { /* salvar */ })
        AppIconProgress(progress = 0.4f, label = "Meu app") {
            Image(appIcon, contentDescription = null)
        }
    }
}
```

O [guia do módulo Android](android/README.md) explica cada peça, o modo dev, a assinatura e os testes.

## Versão web

Um dashboard sem dependências nem etapa de build, com temas prontos que podem ser importados e exportados em JSON, filtro de rede e teste de API. Ainda está em revisão no [pull request 2](https://github.com/MorteSkechware/Material4/pull/2), onde também fica a documentação completa.

Ele abre no navegador, pelo `index.html`, ou dentro de um app Android e do Sketchware Pro, em uma WebView. Para isso, copie `index.html` e `src/` para `assets/`, abra `file:///android_asset/index.html` e ligue estas opções:

```java
webView.getSettings().setJavaScriptEnabled(true);  // obrigatório
webView.getSettings().setDomStorageEnabled(true);  // salva as configurações
```

O teste de API também precisa da permissão `INTERNET`.

## Compilar o módulo Android

```bash
cd android
./gradlew :demo:assembleRelease :launcher:assembleRelease   # gera os dois APKs
./gradlew testDebugUnitTest                                 # roda os testes
```

É preciso ter o JDK 17 ou mais novo e o SDK 36 do Android.

## Situação

- O módulo Android está na versão 3.2.0, com testes automáticos.
- Próximas peças: barra do topo, campo de texto, filtros, abas, carrossel, data e hora.
- A versão web está em revisão e ainda não faz parte da branch principal.

## Créditos

O robô Android é reproduzido ou modificado a partir de trabalho criado e compartilhado pelo Google e usado de acordo com os termos da [licença Creative Commons 3.0 Atribuição](https://creativecommons.org/licenses/by/3.0/).
