# Material 4 para Android

Conceito do modo dev em Kotlin e Jetpack Compose: tile nas Configurações rápidas, inspetor em bottom sheet, dock circular de apps, cápsula de notificação, indicadores de progresso, botões, diálogos e gaveta lateral. Funciona do Android 7 (API 24) em diante.

## Como rodar

Abra a pasta `android/` no Android Studio e execute `demo` ou `launcher`, ou use a linha de comando com o SDK 36 instalado:

| Comando | O que faz |
| --- | --- |
| `./gradlew :demo:assembleRelease` | Gera o APK de demonstração, assinado com a chave de debug |
| `./gradlew :launcher:assembleRelease` | Gera o APK da tela inicial |
| `./gradlew publishAllPublicationsToPacoteRepository` | Gera as duas bibliotecas em `build/maven` |
| `./gradlew testDebugUnitTest` | Roda os testes, sem precisar de celular ou emulador |

Para usar o tile, abra as Configurações rápidas do celular, toque em editar e arraste “M4 Dev” para o painel.

### Assinatura

Sem configuração, os dois apps saem assinados com a chave de debug, que serve para instalar mas não para publicar. Para usar a sua chave, crie `keystore.properties` nesta pasta:

```properties
storeFile=/caminho/da/chave.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Esse arquivo e as chaves ficam fora do Git e do zip. Guarde uma cópia da chave: sem ela, não dá para atualizar um app já publicado.

O APK leva as quatro arquiteturas, porque a parte nativa soma só 37 KB. Para a Play Store, `./gradlew :demo:bundleRelease` gera o AAB, que já entrega a cada celular só a dele.

## Estrutura

```text
manifest.json                  Descrição do conceito
tokens/material4-tokens.json   Tema material4-dark-neon
material4/                     Biblioteca de materiais (com.lvl3234.material4:materiais)
  ui/                            Tema, perfil do aparelho e todas as peças visuais
material4-functions/           Biblioteca de funções (com.lvl3234.material4:funcoes), usa a de materiais
  state/                         Estado do modo dev
  systemui/                      Tile das Configurações rápidas
  dev/                           Inspetor e painel de cores
  apps/                          Apps instalados, instalações em andamento e tela inicial padrão
  widgets/                       Widgets do Android: lista, permissão e exibição
  phone/                         Brilho, volumes, Não perturbe, páginas do sistema e notificações
demo/                          App de demonstração
launcher/                      Tela inicial (Material 4 Início) e Ajustes
scripts/pack-zip.ps1           Gera o zip do pacote (Windows)
```

Ao mudar uma cor no JSON, mude também em `ui/Material4Theme.kt`. Um teste falha se os dois ficarem diferentes.

## Uso

`Material4Theme` funciona sozinho: ele descobre se o aparelho é simples e desliga os efeitos pesados. Para decidir por conta própria, passe `DeviceTierConfig.of(ramMb, sdkInt)`.

A biblioteca de funções acrescenta ao seu app o tile e a permissão para ver os apps com ícone. Para usar `requestUninstall`, declare também `REQUEST_DELETE_PACKAGES`. `activeInstalls` só recebe dados quando o app é a tela inicial padrão, do Android 10 em diante.

O exemplo abaixo usa as duas:

```kotlin
DevModeController.init(this)              // no onCreate da Activity

Material4Theme {
    val tierConfig by DevModeController.tierConfig.collectAsState()
    RotaryAppDockSheet(
        visible = dockOpen,
        apps = apps,
        enteringFromBottom = true,        // false entra pelo topo
        tierConfig = tierConfig,
        onSelectApp = { /* abrir */ },
        onDismiss = { DevModeController.setRotaryDockOpen(false) }
    )
    NotificationCapsule(
        item = M4NotificationItem("1", "Backup concluído", "12 projetos salvos."),
        tierConfig = tierConfig,
        onOpen = { /* abrir */ },
        onDismiss = { id -> /* remover da lista */ }
    )
    AndroidHeadProgress(progress = 0.75f, tierConfig = tierConfig, isError = false)
    DevInspectorSheet(tierConfig)
}
```

```kotlin
M4Button("Salvar", onClick = { /* salvar */ }, loading = saving, progress = 0.4f) // null gira no contorno
M4GhostButton("Menu", onClick = { menuOpen = true })
M4ConfirmDialog(
    visible = confirming,
    title = "Excluir item?",
    message = "Essa ação não poderá ser desfeita.",
    confirmText = "Excluir",
    destructive = true,                   // ação em vermelho
    onConfirm = { /* excluir e fechar */ },
    onDismiss = { confirming = false }
)
// Por cima do conteúdo da tela, como último item de um Box:
M4GhostDrawer(visible = menuOpen, onDismissRequest = { menuOpen = false }) { /* itens */ }
```

O progresso do upgrade, a mensagem curta e os apps do dock ficam em um só lugar, para qualquer tela ler o mesmo valor:

```kotlin
DevModeController.startUpgrade()                   // ainda sem porcentagem
DevModeController.setUpgradeProgress(0.4f)         // limitado entre 0 e 1
DevModeController.finishUpgrade()
DevModeController.startUninstall()                 // vermelho: começa cheio e esvazia
DevModeController.showCapsule("Upgrade concluído") // null esconde
DevModeController.setDockPackages(listOf("com.exemplo.app")) // sem repetidos; vazio usa todos

val message by DevModeController.capsuleMessage.collectAsState()
NotificationCapsule(message)
TokenOverlay()                                     // cores do tema na tela, ligado pelo inspetor
```

Para downloads, o próprio ícone do app mostra o progresso. Ele começa cinza e ganha cor de baixo para cima, com o contorno acendendo junto:

```kotlin
AppIconProgress(progress = 0.4f, label = "Meu app") {
    Image(appIcon, contentDescription = null)
}
ProgressCaption("Baixando", "Meu app") // texto solto, abaixo do ícone
```

Ao segurar um ícone, ele aparece maior em um cartão logo acima, com o nome e as opções. O dock já faz isso; passe as opções em `actions`. Em outras telas, use:

```kotlin
HoldableIcon(
    label = "Meu app",
    onClick = { /* abrir */ },
    preview = { Image(appIcon, contentDescription = null) },
    actions = listOf(M4IconAction("Informações") { /* abrir detalhes */ })
) {
    Image(appIcon, contentDescription = "Meu app", Modifier.size(48.dp))
}
```

### Peças expressivas

As ideias do Material 3 Expressive, desenhadas no estilo do Material 4. A aba “Peças” do demo mostra todas funcionando.

| Peça | O que faz |
| --- | --- |
| `M4ButtonGroup` | Escolha única; a opção escolhida enche e empurra as vizinhas |
| `M4SplitButton` | Ação principal e menu com outras ações |
| `M4FabMenu` | Botão flutuante que abre ações em sequência |
| `M4IconButton` | Botão só com ícone, comum ou liga/desliga, que muda de forma |
| `M4LoadingIndicator` | Espera curta, com formas que se transformam |
| `M4NavigationBar`, `M4FloatingToolbar` | Navegação no rodapé e barra flutuante de ferramentas |
| `M4Slider` | Ajuste em que a própria peça enche |
| `M4SegmentedList` | Lista em blocos que se arredondam ao toque |
| `M4TopBar` | Título grande que sobe para a barra ao rolar |
| `M4Tabs`, `M4SideRail` | Abas com pílula que estica e barra lateral para telas largas |
| `M4TextField` | Campo cujo contorno acende dando a volta na peça |
| `M4FilterChips`, `M4ChoiceChips`, `M4ColorChoice` | Filtros, escolha única e amostras de cor |
| `M4Carousel` | Cartões que encolhem conforme se afastam |
| `M4DatePicker`, `M4TimePicker` | Calendário e anel de hora |
| `M4Sheet` | Painel que sobe do rodapé |
| `M4Tile`, `M4Gauge` | Controle rápido e medidor que enche por dentro e no contorno |
| `M4MorphShape` | Seis formas orgânicas, também para recortar imagens |
| `M4ButtonSize` | Três tamanhos para o `M4Button` |

Os movimentos usam duas molas: `Material4Tokens.motion()` para posição e forma, `effects()` para cor e transparência.

### Identidade visual

- **Forma:** cantos iguais, com curva contínua (`m4Shape(raio)`), ou totalmente redondos (`M4Pill`). Ao tocar, os cantos mudam.
- **Cor:** lisa e sem contorno. A cor cheia marca a ação principal, e um tom suave dela, as secundárias.
- **Brilho:** só no progresso, para ele se destacar. Fica desligado no perfil reduzido.
- **Ícones de apps:** `AppIcon`, na biblioteca de funções, dá o mesmo recorte a todos, até aos antigos.

O progresso nunca é uma barra reta: a peça enche por dentro, com a superfície em onda, enquanto o contorno acende da base ao topo. Na desinstalação é o inverso: a peça fica vermelha, começa cheia e esvazia de 100% a 0%. A notificação (`NotificationCapsule`) é translúcida, sem contorno, com um ícone pequeno que pode ser trocado em `icon`. O texto que acompanha (`ProgressCaption`) fica solto abaixo da peça, sem caixa nem porcentagem.

O tema, os textos, o painel do inspetor e as superfícies do dock, da cápsula e da gaveta ainda usam a base do Material 3.

Aparelhos com até 4 GB de RAM ou Android anterior ao 12 usam o perfil reduzido: sem desfoque, brilho ou sombras e com até 6 apps visíveis no dock, em vez de 10.

### Controles do aparelho e notificações

`PhoneControls` lê e muda brilho, giro, tempo de tela, volumes, toque, Não perturbe e lanterna. `SystemPage` abre a página do Android para o que um app não pode mudar. O app declara as permissões no manifesto dele:

```xml
<uses-permission android:name="android.permission.WRITE_SETTINGS" />
<uses-permission android:name="android.permission.ACCESS_NOTIFICATION_POLICY" />
<uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
<uses-permission android:name="android.permission.BLUETOOTH" android:maxSdkVersion="30" />
```

Para as notificações, crie uma classe filha de `M4NotificationService`, declare-a como em `launcher/src/main/AndroidManifest.xml` e leia `PhoneNotifications.items`. Em APKs instalados fora de uma loja, o Android 13 e os mais novos podem exigir antes a opção “Permitir configurações restritas”, nas informações do app. Do Android 15 em diante, um app só desliga o Não perturbe que ele mesmo ligou.

## Créditos

O robô Android é reproduzido ou modificado a partir de trabalho criado e compartilhado pelo Google e usado de acordo com os termos da [licença Creative Commons 3.0 Atribuição](https://creativecommons.org/licenses/by/3.0/).

The Android robot is reproduced or modified from work created and shared by Google and used according to terms described in the Creative Commons 3.0 Attribution License.
