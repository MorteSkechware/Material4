# Material 4: versão web

Um design system orientado por tokens dinâmicos, com Dashboard de Configuração e filtro de rede integrado. Não usa dependências nem etapa de build.

## Como rodar

Na raiz do repositório, abra `index.html` no navegador ou use `npm start` para servir por HTTP.

| Comando | O que faz |
| --- | --- |
| `npm start` | Serve a pasta com `npx serve` |
| `npm test` | Roda os testes do motor de tokens e do filtro (Node 22 ou mais novo) |
| `npm run sync:tokens` | Gera `tokens.js` a partir de `tokens.json` |

## Estrutura

```text
index.html                        Dashboard
src/tokens/tokens.json            Presets e tokens (edite este)
src/tokens/tokens.js              Cópia gerada, para funcionar em file://
src/core/token-engine.js          Presets, importação, exportação e variáveis CSS
src/core/ad-blocker.js            Regras, contador e interceptação de requisições
src/core/settings.js              Gravação no localStorage
src/core/boot.js                  Inicialização, cria window.M4App
src/components/m4-components.css  Componentes
src/components/m4-components.js   Tabs, modal e snackbar
src/components/m4-foundation.css  Escalas de tipografia, espaçamento e elevação
src/components/m4-basics.css      Variantes de botão e card, seleção, chips e listas
examples/index.html               Tela de exemplo da base de design
src/dashboard/                    Interface do Dashboard e teste de API
```

## Temas

Para criar um preset, adicione uma entrada em `presets` no `tokens.json` e rode `npm run sync:tokens`. Valores de `radius`, `spacing` e `typography` que o preset não define vêm de `base`.

```js
const { engine } = window.M4App;
engine.listPresets();                // [{ id, name, scheme, colors }]
engine.applyPreset('cyberpunk-rgb');
engine.updateColor('accent', '#00f5a0');
engine.subscribe((tokens) => {});    // devolve a função para cancelar
engine.importJSON(engine.exportJSON());
```

A importação aceita cores em hex e medidas em `px`, `rem` ou `em`, e recusa o resto.

## Base de design

Carregue os estilos nesta ordem: `m4-components.css`, `m4-foundation.css`, `m4-basics.css`. Abra `examples/index.html` para ver tudo em cada tema; essa página não grava nada.

- **Tipografia:** `m4-display`, `m4-headline`, `m4-title`, `m4-body` e `m4-caption`, todas proporcionais a `typography.baseSize`.
- **Espaçamento:** `--m4-space-2xs` até `--m4-space-3xl`. As pontas são calculadas a partir de `xs` e `lg`.

## Filtro de rede

```js
const { blocker } = window.M4App;
blocker.addRule('blacklist', 'anuncios.com');  // inclui subdomínios
blocker.addRule('whitelist', 'parceiro.com');  // sempre vence a blacklist
blocker.getStatus();                           // { enabled, blockedCount, rulesCount }
```

O filtro age em `fetch`, `XMLHttpRequest`, `sendBeacon` e no `src` de scripts, imagens e iframes definido por JavaScript. Ele não alcança recursos escritos direto no HTML, inserções por `innerHTML`, nem o conteúdo de iframes de outro domínio. Em um app Android, para cobrir esses casos é preciso filtrar também em `WebViewClient.shouldInterceptRequest`.

## WebView (Android e Sketchware Pro)

Copie `index.html` e `src/` para `assets/` e abra `file:///android_asset/index.html`. No WebView:

- `getSettings().setJavaScriptEnabled(true)` é obrigatório.
- `getSettings().setDomStorageEnabled(true)` permite salvar as configurações. Sem ele, o Dashboard funciona e avisa que nada está sendo salvo.
- A permissão `INTERNET` é necessária para o teste de API. O servidor também precisa aceitar a origem da página (CORS).
- "Escolher arquivo" exige `WebChromeClient.onShowFileChooser`, e "Baixar" exige um `DownloadListener`. Sem eles, use copiar e colar.
