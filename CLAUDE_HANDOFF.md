# Instruções de Upgrade para o Claude — Material 4

Cole este prompt junto com o repositório/zip no Claude para continuar a evolução do **Material 4**:

---

**Contexto:**
Estou construindo o **Material 4**, um design system vivo e altamente customizável (evolução do Material 3) com foco em:
1. **Sincronização de tokens em tempo real** (`src/core/token-engine.js` + `src/tokens/tokens.json`).
2. **Dashboard de Configuração** (`src/dashboard/config-dashboard.js` + `index.html`) para alterar tema, cores, raios de borda, endpoints de API e visualizar tudo ao vivo.
3. **Módulo Ad-Blocker / Filtro de Rede** (`src/core/ad-blocker.js`) para bloquear domínios externos de anúncios/rastreadores e permitir controle de monetização nativa.
4. **Estética padrão:** Modo escuro (dark mode), cards bem arredondados, acentos vibrantes (verde menta, turquesa, azul, roxo) e performance leve.

**O que quero que você faça no upgrade:**
- [ ] Expandir `src/tokens/tokens.json` e `token-engine.js` para suportar múltiplos temas/presets (ex: Dark Mint, Cyberpunk RGB, Minimal Light) e exportação/importação de JSON.
- [ ] Criar mais componentes em `src/components/m4-components.css` (modais, tabs, switches, snackbars, tabelas de dados, skeleton loaders).
- [ ] Melhorar `src/core/ad-blocker.js` com regras dinâmicas (whitelist/blacklist editável pelo Dashboard) e contador de requisições bloqueadas.
- [ ] Adicionar uma aba no Dashboard para **testar endpoints de API** e salvar configurações no `localStorage`.
- [ ] Manter o código limpo, sem dependências pesadas e pronto para rodar tanto na Web quanto em WebView (Android/Sketchware Pro).
