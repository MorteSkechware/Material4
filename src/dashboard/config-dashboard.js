/**
 * Material 4 - Dashboard de Configuração
 * Liga a interface ao token-engine, ao filtro de rede e ao teste de API.
 */
(function () {
  const { engine, blocker, settings } = window.M4App;
  const { tabs, openModal, snackbar } = window.M4UI;
  const $ = (id) => document.getElementById(id);

  const COLOR_LABELS = {
    bg: 'Fundo',
    surface: 'Superfície',
    surfaceElevated: 'Superfície elevada',
    border: 'Borda',
    textPrimary: 'Texto principal',
    textSecondary: 'Texto secundário',
    accent: 'Destaque',
    accentSecondary: 'Destaque secundário',
    blue: 'Azul',
    purple: 'Roxo',
    danger: 'Perigo',
    warning: 'Alerta'
  };

  function el(tag, props = {}, ...children) {
    const node = Object.assign(document.createElement(tag), props);
    node.append(...children);
    return node;
  }

  function emptyItem(text) {
    return el('li', { className: 'm4-muted', textContent: text });
  }

  function removeButton(label, onClick) {
    const button = el('button', { type: 'button', className: 'm4-icon-btn', textContent: '×' });
    button.setAttribute('aria-label', label);
    button.addEventListener('click', onClick);
    return button;
  }

  /* Só a aba visível é redesenhada, no máximo uma vez por quadro. */
  const renderers = {};
  let activePanel = 'panel-theme';
  let frame = 0;

  function render() {
    if (frame) return;
    frame = requestAnimationFrame(() => {
      frame = 0;
      if (renderers[activePanel]) renderers[activePanel]();
    });
  }

  /* Tema */
  const presetButtons = engine.listPresets().map(({ id, name, colors }) => {
    const dots = el('span', { className: 'dash-preset-dots' });
    [colors.accent, colors.accentSecondary, colors.purple].forEach((color) => {
      const dot = el('span');
      dot.style.background = color;
      dots.append(dot);
    });
    const button = el('button', { type: 'button', className: 'dash-preset' }, dots, name);
    button.style.setProperty('--preset-bg', colors.surface);
    button.style.setProperty('--preset-text', colors.textPrimary);
    button.addEventListener('click', () => {
      const previous = engine.getState();
      engine.applyPreset(id);
      if (previous.theme) {
        snackbar('Suas edições de tema foram substituídas.', {
          duration: 8000,
          action: { label: 'Desfazer', onClick: () => engine.restoreState(previous) }
        });
      }
    });
    $('presetList').append(button);
    return { id, button };
  });

  const colorInputs = new Map();

  function renderColorInputs(colors) {
    Object.keys(colors).forEach((key) => {
      if (!colorInputs.has(key)) {
        const input = el('input', { id: `color-${key}`, type: 'color', className: 'm4-color' });
        const value = el('code');
        const label = el('label', { className: 'dash-color' }, input, el('span', {}, COLOR_LABELS[key] || key, value));
        input.addEventListener('input', () => engine.updateColor(key, input.value));
        $('colorList').append(label);
        colorInputs.set(key, { input, value, label });
      }
      const { input, value } = colorInputs.get(key);
      input.value = colors[key];
      value.textContent = colors[key];
    });
    colorInputs.forEach(({ label }, key) => {
      if (key in colors) return;
      label.remove();
      colorInputs.delete(key);
    });
  }

  const sizeInputs = [
    { id: 'radius-sm', label: 'Raio pequeno (campos)', max: 24, get: (t) => t.radius.sm, set: (v) => engine.updateRadius('sm', v) },
    { id: 'radius-md', label: 'Raio médio (tabelas)', max: 32, get: (t) => t.radius.md, set: (v) => engine.updateRadius('md', v) },
    { id: 'radius-lg', label: 'Raio grande (cards)', max: 40, get: (t) => t.radius.lg, set: (v) => engine.updateRadius('lg', v) },
    { id: 'font-size', label: 'Tamanho do texto', min: 13, max: 20, get: (t) => t.typography.baseSize, set: (v) => engine.updateFontSize(v) }
  ].map(({ id, label, min = 0, max, get, set }) => {
    const value = el('span', { className: 'm4-muted' });
    const input = el('input', { id, type: 'range', className: 'm4-range', min, max });
    input.addEventListener('input', () => set(`${input.value}px`));
    $('sizeList').append(el('div', {}, el('div', { className: 'm4-row' }, el('label', { htmlFor: id, textContent: label }), value), input));
    return { input, value, get };
  });

  renderers['panel-theme'] = () => {
    const { tokens } = engine;
    presetButtons.forEach(({ id, button }) => {
      button.setAttribute('aria-pressed', String(!engine.customized && id === engine.presetId));
    });
    $('themeState').textContent = engine.customized ? `${tokens.meta.name} (editado)` : tokens.meta.name;
    renderColorInputs(tokens.colors);
    sizeInputs.forEach(({ input, value, get }) => {
      input.value = parseFloat(get(tokens));
      value.textContent = get(tokens);
    });
    $('tokenOutput').textContent = engine.exportJSON();
  };

  async function copyText(text) {
    try {
      await navigator.clipboard.writeText(text);
      return true;
    } catch (_) {
      // WebViews antigos não têm a Clipboard API.
      const area = el('textarea', { value: text, readOnly: true });
      area.style.cssText = 'position:fixed;top:0;opacity:0';
      document.body.append(area);
      area.select();
      const copied = document.execCommand('copy');
      area.remove();
      return copied;
    }
  }

  $('copyTokensBtn').addEventListener('click', async () => {
    if (await copyText(engine.exportJSON())) snackbar('Tokens copiados.');
    else snackbar('Não foi possível copiar. Selecione o texto do JSON.', { kind: 'error' });
  });

  $('downloadTokensBtn').addEventListener('click', () => {
    const url = URL.createObjectURL(new Blob([engine.exportJSON()], { type: 'application/json' }));
    const link = el('a', { href: url, download: 'material4-tokens.json' });
    document.body.append(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  });

  function showImportError(message) {
    $('importError').textContent = message;
    $('importError').hidden = !message;
  }

  $('importTokensBtn').addEventListener('click', () => {
    $('importForm').reset();
    showImportError('');
    openModal($('importModal'));
  });

  $('importFile').addEventListener('change', () => {
    const file = $('importFile').files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      $('importText').value = reader.result;
      showImportError('');
    };
    reader.onerror = () => showImportError('Não foi possível ler o arquivo.');
    reader.readAsText(file);
  });

  $('importForm').addEventListener('submit', (event) => {
    event.preventDefault();
    try {
      engine.importJSON($('importText').value);
      $('importModal').close();
      snackbar(`Tema "${engine.tokens.meta.name}" importado.`);
    } catch (error) {
      showImportError(error.message);
    }
  });

  /* Componentes */
  tabs($('demoTabs'));
  $('demoModalBtn').addEventListener('click', () => openModal($('demoModal')));
  $('demoSnackBtn').addEventListener('click', () => snackbar('Isto é um aviso.', { action: { label: 'Ok', onClick() {} } }));
  $('demoSnackErrorBtn').addEventListener('click', () => snackbar('Isto é um erro.', { kind: 'error' }));

  renderers['panel-components'] = () => {
    const { colors } = engine.tokens;
    $('colorTable').replaceChildren(
      ...Object.keys(colors).map((key) => {
        const swatch = el('span', { className: 'm4-swatch' });
        swatch.style.background = colors[key];
        const ratio = window.M4TokenEngine.contrast(colors[key], colors.surface);
        return el(
          'tr',
          {},
          el('td', {}, swatch, COLOR_LABELS[key] || key),
          el('td', {}, el('code', { textContent: colors[key] })),
          el('td', { className: 'is-number', textContent: `${ratio.toFixed(1).replace('.', ',')}:1` })
        );
      })
    );
  };

  /* Filtro de rede */
  renderers['panel-filter'] = () => {
    const { enabled, blockedCount } = blocker.getStatus();
    $('blockedCount').textContent = blockedCount.toLocaleString('pt-BR');
    $('filterSwitch').checked = enabled;
    $('filterStatus').textContent = enabled ? 'Filtro ativo' : 'Filtro pausado';

    $('recentList').replaceChildren(
      ...(blocker.recent.length
        ? blocker.recent.map(({ host, time }) =>
            el('li', {}, el('span', { textContent: host }), el('time', { className: 'm4-muted', textContent: new Date(time).toLocaleTimeString('pt-BR') }))
          )
        : [emptyItem('Nenhum bloqueio desde que a página abriu.')])
    );

    ['blacklist', 'whitelist'].forEach((list) => {
      $(`${list}Items`).replaceChildren(
        ...(blocker[list].length
          ? blocker[list].map((domain) =>
              el('li', {}, el('span', { textContent: domain }), removeButton(`Remover ${domain} da ${list}`, () => blocker.removeRule(list, domain)))
            )
          : [emptyItem('Nenhum domínio.')])
      );
    });
  };

  $('filterSwitch').addEventListener('change', (event) => blocker.toggle(event.target.checked));
  $('resetCountBtn').addEventListener('click', () => blocker.resetCount());
  $('resetRulesBtn').addEventListener('click', () => {
    const { blacklist, whitelist } = blocker.getState();
    blocker.resetRules();
    snackbar('Regras padrão restauradas.', {
      duration: 8000,
      action: { label: 'Desfazer', onClick: () => blocker.restoreState({ blacklist, whitelist }) }
    });
  });

  document.querySelectorAll('form[data-list]').forEach((form) => {
    form.addEventListener('submit', (event) => {
      event.preventDefault();
      const { list } = form.dataset;
      try {
        const domain = blocker.addRule(list, form.elements.domain.value);
        form.reset();
        snackbar(`${domain} entrou na ${list}.`);
      } catch (error) {
        snackbar(error.message, { kind: 'error' });
      }
    });
  });

  $('testForm').addEventListener('submit', (event) => {
    event.preventDefault();
    const url = $('testUrl').value.trim();
    const { blocked, reason, rule, host } = /^https?:\/\//i.test(url) ? blocker.check(url) : { reason: 'invalid' };
    // Passa pelo fetch interceptado, então o bloqueio e a contagem são reais e nada sai para a rede.
    if (blocked) fetch(url).catch(() => {});
    $('testResult').textContent = {
      blacklist: `Bloqueado: ${host} segue a regra ${rule}.`,
      whitelist: `Liberado: ${rule} está na whitelist.`,
      paused: 'Liberado: o filtro está pausado.',
      'same-host': 'Liberado: é o próprio site.',
      'no-rule': `Liberado: nenhuma regra para ${host}.`,
      invalid: 'Digite uma URL completa, começando com https://.'
    }[reason];
  });

  /* API */
  const apiFields = {
    baseUrl: $('apiBaseUrl'),
    method: $('apiMethod'),
    path: $('apiPath'),
    headersText: $('apiHeaders'),
    bodyText: $('apiBody')
  };
  let savedEndpoints = [];

  function readApiFields() {
    return Object.keys(apiFields).reduce((values, name) => ({ ...values, [name]: apiFields[name].value }), {});
  }

  function fillApiFields(values) {
    Object.keys(apiFields).forEach((name) => {
      if (typeof values[name] === 'string') apiFields[name].value = values[name];
    });
    if (!apiFields.method.value) apiFields.method.value = 'GET';
    updateBodyField();
  }

  function updateBodyField() {
    $('apiBodyField').hidden = ['GET', 'HEAD'].includes(apiFields.method.value);
  }

  const savedApi = settings.register('api', () => {
    const rememberHeaders = $('apiRememberHeaders').checked;
    const values = readApiFields();
    if (!rememberHeaders) delete values.headersText;
    return { ...values, rememberHeaders, endpoints: savedEndpoints };
  });
  if (savedApi && typeof savedApi === 'object') {
    fillApiFields(savedApi);
    $('apiRememberHeaders').checked = savedApi.rememberHeaders === true;
    if (Array.isArray(savedApi.endpoints)) {
      savedEndpoints = savedApi.endpoints.filter((item) => item && ['method', 'baseUrl', 'path'].every((key) => typeof item[key] === 'string'));
    }
  }
  updateBodyField();

  renderers['panel-api'] = () => {
    $('apiSavedList').replaceChildren(
      ...(savedEndpoints.length
        ? savedEndpoints.map((endpoint) => {
            const name = `${endpoint.method} ${endpoint.baseUrl}${endpoint.path && ` ${endpoint.path}`}`;
            const open = el('button', { type: 'button', className: 'dash-list-main', textContent: name });
            open.addEventListener('click', () => {
              fillApiFields({ bodyText: '', ...endpoint });
              settings.save();
            });
            return el('li', {}, open, removeButton(`Remover ${name}`, () => {
              savedEndpoints = savedEndpoints.filter((item) => item !== endpoint);
              settings.save();
              render();
            }));
          })
        : [emptyItem('Nenhum endpoint salvo.')])
    );
  };

  $('apiForm').addEventListener('input', () => {
    updateBodyField();
    settings.save();
  });

  $('apiSaveBtn').addEventListener('click', () => {
    const { baseUrl, method, path, bodyText } = readApiFields();
    try {
      window.M4ApiTester.buildUrl(baseUrl, path);
    } catch (error) {
      snackbar(error.message, { kind: 'error' });
      return;
    }
    const same = (item) => item.method === method && item.baseUrl === baseUrl && item.path === path;
    savedEndpoints = [{ baseUrl, method, path, bodyText }, ...savedEndpoints.filter((item) => !same(item))];
    settings.save();
    render();
    snackbar('Endpoint salvo.');
  });

  function showApiResult({ status = '', kind = 'neutral', message = '', body = '', loading = false }) {
    $('apiStatus').hidden = !status;
    $('apiStatus').textContent = status;
    $('apiStatus').className = `m4-badge ${kind === 'ok' ? '' : `m4-badge-${kind}`}`;
    $('apiMessage').hidden = !message;
    $('apiMessage').textContent = message;
    $('apiOutput').hidden = !body;
    $('apiOutput').textContent = body;
    $('apiLoading').hidden = !loading;
    $('apiSendBtn').disabled = loading;
  }

  function formatBytes(bytes) {
    return bytes < 1024 ? `${bytes} B` : `${(bytes / 1024).toFixed(1).replace('.', ',')} KB`;
  }

  $('apiForm').addEventListener('submit', async (event) => {
    event.preventDefault();
    const request = readApiFields();
    try {
      const url = window.M4ApiTester.buildUrl(request.baseUrl, request.path);
      const filter = blocker.check(url);
      showApiResult({ loading: true });
      if (filter.blocked) {
        blocker.shouldBlock(url);
        throw new Error(`O filtro de rede bloqueou ${filter.host}. Adicione o domínio à whitelist para testar.`);
      }
      const result = await window.M4ApiTester.send(request);
      showApiResult({
        status: `${result.status} ${result.statusText}`.trim(),
        kind: result.ok ? 'ok' : 'danger',
        message: [`${result.ms} ms`, formatBytes(result.bytes), result.type].filter(Boolean).join(', '),
        body: result.body
      });
    } catch (error) {
      showApiResult({ status: 'Erro', kind: 'danger', message: error.message });
    }
  });

  /* Geral */
  function renderSaveStatus() {
    $('saveStatus').textContent = settings.available
      ? 'As mudanças são salvas neste aparelho.'
      : 'As mudanças não estão sendo salvas: o armazenamento local está desativado ou cheio.';
  }

  $('resetAllBtn').addEventListener('click', () => openModal($('resetModal')));
  $('confirmResetBtn').addEventListener('click', () => {
    settings.clear();
    window.location.reload();
  });

  tabs($('mainTabs'), (panelId) => {
    activePanel = panelId;
    render();
  });
  engine.subscribe(render);
  blocker.subscribe(render);
  settings.subscribe(renderSaveStatus);
  renderSaveStatus();
  render();
})();
