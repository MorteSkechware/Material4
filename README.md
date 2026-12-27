# Material 4

Um design system orientado por tokens dinâmicos, com Dashboard de Configuração e filtro de rede integrado. Não usa dependências nem etapa de build.

## Como rodar

Abra `index.html` no navegador, ou use `npm start` para servir por HTTP.

| Comando | O que faz |
| --- | --- |
| `npm start` | Serve a pasta com `npx serve` |
| `npm test` | Roda os testes do motor de tokens, do filtro e do modo dev (Node 22 ou mais novo; os do modo dev pedem o Playwright e são pulados sem ele) |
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
src/dev/                          Perfis de uso e painel do modo dev
perf/                             Medição de desempenho em uso contínuo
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

## Filtro de rede

```js
const { blocker } = window.M4App;
blocker.addRule('blacklist', 'anuncios.com');  // inclui subdomínios
blocker.addRule('whitelist', 'parceiro.com');  // sempre vence a blacklist
blocker.getStatus();                           // { enabled, blockedCount, rulesCount }
```

O filtro age em `fetch`, `XMLHttpRequest`, `sendBeacon` e no `src` de scripts, imagens e iframes definido por JavaScript. Ele não alcança recursos escritos direto no HTML, inserções por `innerHTML`, nem o conteúdo de iframes de outro domínio. Em um app Android, para cobrir esses casos é preciso filtrar também em `WebViewClient.shouldInterceptRequest`.

## Perfis e modo dev

O perfil ativo é escolhido no topo do Dashboard. Com o perfil Desenvolvedor aparece o botão **Dev**, que abre o painel para inspecionar componentes e editar o tema ao vivo. Fora dele, o painel não existe na página. O perfil só muda a interface: não serve como proteção, porque qualquer pessoa pode trocá-lo.

```js
M4Profiles.set('dev');
M4Profiles.register({ id: 'tester', name: 'Testador', features: ['devtools'] });
M4DevPanel.registerSection({
  id: 'exemplo',
  title: 'Exemplo',
  mount(container, { engine }) {
    // monta a seção
    return () => {}; // para timers e ouvintes quando a seção some
  }
});
```

Em `file://` o navegador não deixa ler as regras CSS. Nesse caso o painel indica os tokens prováveis, comparando os valores finais.

## Desempenho

A seção **Desempenho** do modo dev mostra fluidez e memória no próprio aparelho. Os limites verificados por testes automáticos estão em [`perf/`](perf/README.md).

## WebView (Android e Sketchware Pro)

Copie `index.html` e `src/` para `assets/` e abra `file:///android_asset/index.html`. No WebView:

- `getSettings().setJavaScriptEnabled(true)` é obrigatório.
- `getSettings().setDomStorageEnabled(true)` permite salvar as configurações. Sem ele, o Dashboard funciona e avisa que nada está sendo salvo.
- A permissão `INTERNET` é necessária para o teste de API. O servidor também precisa aceitar a origem da página (CORS).
- "Escolher arquivo" exige `WebChromeClient.onShowFileChooser`, e "Baixar" exige um `DownloadListener`. Sem eles, use copiar e colar.
