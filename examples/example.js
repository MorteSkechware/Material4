/** Tela de exemplo: mostra os presets do Material 4 sem gravar nada no navegador. */
(function () {
  const engine = new window.M4TokenEngine(window.M4_TOKENS);
  const themes = document.getElementById('themes');

  const press = (group, active) =>
    group.querySelectorAll('button').forEach((button) => button.setAttribute('aria-pressed', String(button === active)));

  engine.listPresets().forEach(({ id, name }) => {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'm4-chip';
    button.dataset.preset = id;
    button.textContent = name;
    button.setAttribute('aria-pressed', String(id === engine.presetId));
    button.addEventListener('click', () => {
      engine.applyPreset(id);
      press(themes, button);
    });
    themes.append(button);
  });

  const spaces = document.getElementById('spaces');
  ['2xs', 'xs', 'sm', 'md', 'lg', 'xl', '2xl', '3xl'].forEach((size) => {
    const row = document.createElement('div');
    const name = document.createElement('code');
    const bar = document.createElement('span');
    row.className = 'ex-spec';
    name.textContent = `space-${size}`;
    bar.className = 'ex-bar';
    bar.style.width = `var(--m4-space-${size})`;
    row.append(name, bar);
    spaces.append(row);
  });

  const filters = document.getElementById('filters');
  const projects = document.querySelectorAll('#projects > li');
  filters.addEventListener('click', (event) => {
    const button = event.target.closest('button');
    if (!button) return;
    press(filters, button);
    projects.forEach((item) => {
      item.hidden = button.dataset.filter !== 'all' && item.dataset.kind !== button.dataset.filter;
    });
  });

  engine.applyToDOM();
})();
