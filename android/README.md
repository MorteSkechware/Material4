# Material 4 para Android

Conceito do modo dev em Kotlin e Jetpack Compose: tile nas Configurações rápidas, inspetor em bottom sheet, dock circular de apps, cápsula de notificação, indicadores de progresso, botões, diálogos e gaveta lateral. Funciona do Android 7 (API 24) em diante.

## Como rodar

Abra a pasta `android/` no Android Studio e execute `demo`, ou use a linha de comando com o SDK 36 instalado:

| Comando | O que faz |
| --- | --- |
| `./gradlew :demo:assembleRelease` | Gera o APK de demonstração, assinado com a chave de debug |
| `./gradlew :material4:testDebugUnitTest` | Roda os testes, sem precisar de celular ou emulador |

Para usar o tile, abra as Configurações rápidas do celular, toque em editar e arraste “M4 Dev” para o painel.

## Estrutura

```text
manifest.json                  Descrição do conceito
tokens/material4-tokens.json   Tema material4-dark-neon
material4/                     Biblioteca
  state/DevModeController.kt     Estado do modo dev e perfil do aparelho
  systemui/DevModeTileService.kt Tile das Configurações rápidas
  ui/                            Tema, dock, inspetor, cápsula, progresso, botões, diálogos e gaveta
demo/                          App de demonstração
scripts/pack-zip.ps1           Gera o zip do pacote (Windows)
```

Ao mudar uma cor no JSON, mude também em `ui/Material4Theme.kt`. Um teste falha se os dois ficarem diferentes.

## Uso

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

### Identidade visual

Os componentes usam três elementos próprios, tirados do robô de progresso:

- **Silhueta:** topo em cúpula e base firme (`m4HeadShape`).
- **Nível:** a cor enche de baixo para cima ao tocar, ligar ou carregar, no lugar da ondulação do Material 3.
- **Neon:** contorno claro com halo. O halo é desligado no perfil reduzido.

O progresso nunca é uma barra reta: a peça enche por dentro, com a superfície em onda, enquanto o contorno acende da base ao topo.

O tema, os textos, o painel do inspetor e as superfícies do dock, da cápsula e da gaveta ainda usam a base do Material 3.

Aparelhos com até 4 GB de RAM ou Android anterior ao 12 usam o perfil reduzido: sem desfoque, brilho ou sombras e com até 6 apps visíveis no dock, em vez de 10.

## Créditos

O robô Android é reproduzido ou modificado a partir de trabalho criado e compartilhado pelo Google e usado de acordo com os termos da [licença Creative Commons 3.0 Atribuição](https://creativecommons.org/licenses/by/3.0/).

The Android robot is reproduced or modified from work created and shared by Google and used according to terms described in the Creative Commons 3.0 Attribution License.
