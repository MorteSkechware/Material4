/**
 * Material 4 - Boot
 * Roda no <head>: aplica o tema salvo antes da primeira pintura e liga o filtro antes dos outros scripts.
 */
(function () {
  const settings = new window.M4Settings();
  const engine = new window.M4TokenEngine(window.M4_TOKENS);
  const blocker = new window.M4AdBlocker();

  try {
    engine.restoreState(settings.register('theme', () => engine.getState()));
  } catch (_) {
    // Tema salvo inválido: segue com o preset já carregado.
  }
  engine.applyToDOM();

  blocker.restoreState(settings.register('adBlocker', () => blocker.getState()));
  blocker.install();

  engine.subscribe(() => settings.save());
  blocker.subscribe(() => settings.save());

  window.M4App = { engine, blocker, settings };

  // Servido por HTTP, tokens.json é lido direto, então editar o arquivo e recarregar já basta.
  if (/^https?:$/.test(window.location.protocol)) {
    fetch('./src/tokens/tokens.json', { cache: 'no-cache' })
      .then((response) => (response.ok ? response.json() : null))
      .then((catalog) => {
        if (catalog && JSON.stringify(catalog) !== JSON.stringify(window.M4_TOKENS)) engine.setCatalog(catalog);
      })
      .catch(() => {});
  }
})();
