# Material 4 para Android

Conceito do modo dev em Kotlin e Jetpack Compose: tile nas Configurações rápidas, inspetor em bottom sheet e dock circular de apps. Funciona do Android 7 (API 24) em diante.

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
  ui/                            Tema, dock e inspetor
demo/                          App de demonstração
scripts/pack-zip.ps1           Gera o zip do pacote (Windows)
```

Ao mudar uma cor no JSON, mude também em `ui/Material4Theme.kt`. Um teste falha se os dois ficarem diferentes.

## Uso

```kotlin
DevModeController.init(this)              // no onCreate da Activity
val tier = DevModeController.detectDeviceTier(this)

Material4Theme {
    RotaryAppDockSheet(
        visible = dockOpen,
        apps = apps,
        enteringFromBottom = true,        // false entra pelo topo
        lowSpecMode = tier.isLowSpec,
        onSelectApp = { /* abrir */ },
        onDismiss = { DevModeController.setRotaryDockOpen(false) }
    )
    DevInspectorSheet(tier)
}
```

Aparelhos com até 4 GB de RAM ou Android anterior ao 12 usam o perfil leve: sem desfoque, sem sombras e com até 6 apps visíveis no dock, em vez de 10.
