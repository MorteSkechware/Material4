# Perfis e modo dev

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

## Arquivos

- `src/dev/profiles.js`: perfis de uso e seletor.
- `src/dev/dev-panel.js` e `src/dev/dev-panel.css`: painel e suas seções.
- `tests/dev-mode.test.js`: testes, rodados por `npm test`. Eles pedem o Playwright com Chromium e são pulados sem ele.
