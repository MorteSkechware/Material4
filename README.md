# Material 4 (Starter Kit)

Um design system vivo, modular e orientado por tokens dinâmicos em tempo real, com **Dashboard de Configuração**, **Ad-Blocker / Filtro de Rede** integrado e ganchos para automação com IA.

## Estrutura do Projeto

```text
material4-starter/
├── index.html                      # Preview interativo + Dashboard de Configuração
├── package.json                    # Manifesto do projeto
├── CLAUDE_HANDOFF.md               # Instruções prontas para enviar ao Claude
└── src/
    ├── tokens/
    │   └── tokens.json             # Design tokens dinâmicos (cores, raios, tipografia, sombras)
    ├── core/
    │   ├── token-engine.js         # Motor de sincronização em tempo real (CSS Vars + eventos)
    │   └── ad-blocker.js           # Módulo base de bloqueio de scripts/anúncios externos
    ├── components/
    │   └── m4-components.css       # Componentes Material 4 (Cards, Botões, Badges, Inputs)
    └── dashboard/
        └── config-dashboard.js     # Lógica do Dashboard de Configuração (temas, APIs, ad-blocker)
```

## Como rodar

1. Extraia o arquivo `.zip`.
2. Abra `index.html` diretamente no navegador (ou use o Live Server / `npx serve`).
3. Envie o conteúdo ou o zip para o Claude usando o guia em `CLAUDE_HANDOFF.md`.
