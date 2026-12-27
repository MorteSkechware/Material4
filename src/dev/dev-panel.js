/**
 * Material 4 - Painel do modo dev
 * Só existe no DOM enquanto o perfil ativo tem o recurso "devtools".
 *
 * Novas seções:
 *   M4DevPanel.registerSection({
 *     id, title,
 *     mount(container, { engine }) { ...; return () => { ...parar tudo... }; }
 *   });
 * mount roda quando a seção aparece; a função devolvida roda quando ela some.
 */
(function () {
  const FEATURE = 'devtools';
  const { engine } = window.M4App;
  const sections = new Map();

  let host = null; // raiz do painel; null fora do modo dev
  let open = false;
  let currentId = null;
  let unmountSection = null;

  function el(tag, props = {}, ...children) {
    const { dataset, ...rest } = props;
    const node = Object.assign(document.createElement(tag), rest);
    Object.assign(node.dataset, dataset);
    node.append(...children);
    return node;
  }

  /* ---------- Estrutura e ciclo de vida ---------- */

  function show() {
    if (host) return;
    const toggle = el('button', { type: 'button', className: 'm4-dev-toggle', textContent: 'Dev' });
    toggle.setAttribute('aria-controls', 'm4-dev-panel');
    toggle.addEventListener('click', () => setOpen(!open));

    const panel = el('section', { id: 'm4-dev-panel', className: 'm4-dev-panel' },
      el('div', { className: 'm4-dev-nav' }),
      el('div', { className: 'm4-dev-body' }));
    panel.setAttribute('aria-label', 'Ferramentas de desenvolvedor');

    host = el('div', { className: 'm4-dev' }, panel, toggle);
    document.body.append(host);
    setOpen(false);
  }

  function hide() {
    if (!host) return;
    closeSection();
    host.remove();
    host = null;
    open = false;
  }

  function setOpen(next) {
    open = next;
    host.querySelector('.m4-dev-panel').hidden = !open;
    const toggle = host.querySelector('.m4-dev-toggle');
    toggle.setAttribute('aria-expanded', String(open));
    toggle.textContent = open ? 'Fechar' : 'Dev';
    if (open) openSection(sections.has(currentId) ? currentId : sections.keys().next().value);
    else closeSection();
  }

  function closeSection() {
    const unmount = unmountSection;
    unmountSection = null;
    try {
      if (unmount) unmount();
    } catch (error) {
      console.error('[M4DevPanel] erro ao encerrar a seção', currentId, error);
    }
    if (host) host.querySelector('.m4-dev-body').replaceChildren();
  }

  function openSection(id) {
    closeSection();
    currentId = id;
    renderNav();
    const container = el('div', { className: 'm4-dev-section', dataset: { section: id } });
    host.querySelector('.m4-dev-body').append(container);
    try {
      unmountSection = sections.get(id).mount(container, { engine }) || null;
    } catch (error) {
      console.error('[M4DevPanel] erro ao abrir a seção', id, error);
      container.replaceChildren(el('p', { textContent: 'Esta seção falhou ao abrir. Veja o console.' }));
    }
  }

  function renderNav() {
    host.querySelector('.m4-dev-nav').replaceChildren(...[...sections.values()].map((s) => {
      const button = el('button', { type: 'button', textContent: s.title, dataset: { target: s.id } });
      button.setAttribute('aria-pressed', String(s.id === currentId));
      button.addEventListener('click', () => {
        openSection(s.id);
        host.querySelector(`.m4-dev-nav [data-target="${s.id}"]`).focus();
      });
      return button;
    }));
  }

  function registerSection(section) {
    sections.set(section.id, section);
    if (!open) return;
    if (section.id === currentId) openSection(section.id);
    else renderNav();
  }

  /* ---------- Seção: inspecionar componentes ---------- */

  const isComponent = (node) => [...node.classList].some((c) => c.startsWith('m4-'));

  function describe(node) {
    const id = node.id ? `#${node.id}` : '';
    return node.tagName.toLowerCase() + id + [...node.classList].map((c) => `.${c}`).join('');
  }

  // Tokens citados pelas regras CSS que valem para o elemento.
  function tokensFromRules(node) {
    const found = new Set();
    const collect = (text) => {
      for (const [, name] of text.matchAll(/var\(\s*(--m4-[\w-]+)/g)) found.add(name);
    };
    const visit = (rules) => {
      for (const rule of rules) {
        if (rule.media && !window.matchMedia(rule.media.mediaText).matches) continue;
        if (rule.selectorText && node.matches(rule.selectorText)) collect(rule.style.cssText);
        else if (!rule.selectorText && rule.cssRules) visit(rule.cssRules);
      }
    };
    for (const sheet of document.styleSheets) visit(sheet.cssRules);
    collect(node.style.cssText);
    return found;
  }

  // Em file:// o navegador não deixa ler as regras: compara os valores finais.
  function tokensFromValues(node) {
    const found = new Set();
    const style = getComputedStyle(node);
    const probe = el('i');
    host.append(probe);
    const match = (prefix, property, values) => {
      for (const name of document.documentElement.style) {
        if (!name.startsWith(prefix)) continue;
        probe.style[property] = `var(${name})`;
        if (values.includes(getComputedStyle(probe)[property])) found.add(name);
      }
    };
    match('--m4-color-', 'color', [style.color, style.backgroundColor, style.borderTopColor]);
    match('--m4-radius-', 'borderTopLeftRadius', [style.borderTopLeftRadius]);
    probe.remove();
    return found;
  }

  function findTokens(node) {
    try {
      return { names: [...tokensFromRules(node)], exact: true };
    } catch (_) {
      return { names: [...tokensFromValues(node)], exact: false };
    }
  }

  function mountInspector(container) {
    let selected = null;
    let layer = null;

    const outline = el('div', { className: 'm4-dev-outline', hidden: true });
    const pick = el('button', { type: 'button', className: 'm4-btn', textContent: 'Escolher na tela' });
    const details = el('div', { className: 'm4-dev-details' });
    details.setAttribute('aria-live', 'polite');
    const list = el('ul', { className: 'm4-dev-list' });
    container.append(pick, details, el('h3', { textContent: 'Componentes na página' }), list);
    host.append(outline);

    function drawOutline(node) {
      outline.hidden = !node;
      if (!node) return;
      const box = node.getBoundingClientRect();
      Object.assign(outline.style, {
        left: `${box.left}px`, top: `${box.top}px`, width: `${box.width}px`, height: `${box.height}px`
      });
    }

    function select(node) {
      selected = node;
      drawOutline(node);
      const style = getComputedStyle(node);
      const box = node.getBoundingClientRect();
      const facts = {
        Tamanho: `${Math.round(box.width)} × ${Math.round(box.height)} px`,
        Texto: style.color,
        Fundo: style.backgroundImage === 'none' ? style.backgroundColor : style.backgroundImage,
        Raio: style.borderRadius,
        Espaçamento: style.padding,
        Fonte: `${style.fontSize} / ${style.fontWeight}`
      };
      const { names, exact } = findTokens(node);
      const rootStyle = getComputedStyle(document.documentElement);
      const tokens = names.sort().map((name) => el('li', {},
        el('code', { textContent: name }), ` ${rootStyle.getPropertyValue(name).trim()}`));

      details.replaceChildren(
        el('code', { className: 'm4-dev-name', textContent: describe(node) }),
        el('dl', {}, ...Object.entries(facts).flatMap(([k, v]) => [
          el('dt', { textContent: k }), el('dd', { textContent: v })])),
        el('h3', { textContent: exact ? 'Tokens usados' : 'Tokens prováveis (pelo valor)' }),
        tokens.length ? el('ul', { className: 'm4-dev-tokens' }, ...tokens)
          : el('p', { textContent: 'Nenhum token encontrado neste elemento.' }));

      const parent = node.parentElement;
      if (parent && parent !== document.documentElement) {
        const up = el('button', {
          type: 'button', className: 'm4-btn m4-btn-outline', textContent: 'Selecionar o elemento pai'
        });
        up.addEventListener('click', () => select(parent));
        details.append(up);
      }
      host.querySelector('.m4-dev-body').scrollTop = 0;
    }

    // A camada recebe os toques no lugar da página, então escolher um botão
    // não o aciona, e elementos desativados também podem ser escolhidos.
    const nodeAt = (event) => document.elementsFromPoint(event.clientX, event.clientY)
      .find((node) => !host.contains(node));

    function startPicking() {
      layer = el('div', { className: 'm4-dev-layer' });
      layer.addEventListener('pointermove', (event) => drawOutline(nodeAt(event)));
      layer.addEventListener('click', (event) => {
        const node = nodeAt(event);
        stopPicking();
        if (node) select(node);
      });
      host.prepend(layer);
      host.classList.add('m4-dev-picking');
      pick.textContent = 'Cancelar';
    }

    function stopPicking() {
      if (!layer) return;
      layer.remove();
      layer = null;
      host.classList.remove('m4-dev-picking');
      pick.textContent = 'Escolher na tela';
      drawOutline(selected);
    }

    function renderList() {
      const groups = new Map();
      for (const node of document.querySelectorAll('[class*="m4-"]')) {
        if (host.contains(node) || !isComponent(node) || !node.getClientRects().length) continue;
        const name = [...node.classList].filter((c) => c.startsWith('m4-')).join(' ');
        groups.set(name, [...(groups.get(name) || []), node]);
      }
      list.replaceChildren(...[...groups].map(([name, nodes]) => {
        let next = 0; // cada toque avança para o próximo do mesmo tipo
        const button = el('button', { type: 'button', textContent: `${name} (${nodes.length})` });
        button.addEventListener('click', () => {
          const node = nodes[next % nodes.length];
          next += 1;
          node.scrollIntoView({ block: 'start' }); // no celular, o painel cobre a metade de baixo
          select(node);
        });
        return el('li', {}, button);
      }));
    }

    const reposition = () => drawOutline(selected && selected.isConnected ? selected : null);
    const onKey = (event) => { if (event.key === 'Escape') stopPicking(); };

    pick.addEventListener('click', () => (layer ? stopPicking() : startPicking()));
    window.addEventListener('scroll', reposition, { capture: true, passive: true });
    window.addEventListener('resize', reposition);
    document.addEventListener('keydown', onKey);
    renderList();

    return () => {
      stopPicking();
      outline.remove();
      window.removeEventListener('scroll', reposition, { capture: true });
      window.removeEventListener('resize', reposition);
      document.removeEventListener('keydown', onKey);
    };
  }

  /* ---------- Seção: tema ao vivo ---------- */

  function mountTheme(container, { engine }) {
    const syncers = [];
    const field = (label, input, sync) => {
      syncers.push(sync);
      return el('label', { className: 'm4-dev-field' }, el('span', { textContent: label }), input);
    };

    // Um tema editado ou importado não corresponde a nenhum preset.
    const custom = new Option('Personalizado', '');
    custom.disabled = true;
    const select = el('select', { className: 'm4-input' },
      ...engine.listPresets().map((p) => new Option(p.name, p.id)), custom);
    select.addEventListener('change', () => engine.applyPreset(select.value));
    container.append(field('Preset', select, () => {
      select.value = engine.customized ? '' : engine.presetId;
    }));

    for (const key of Object.keys(engine.tokens.colors)) {
      const input = el('input', { type: 'color' });
      input.addEventListener('input', () => engine.updateColor(key, input.value));
      container.append(field(key, input, () => { input.value = engine.tokens.colors[key]; }));
    }

    for (const key of ['sm', 'md', 'lg']) {
      const input = el('input', { type: 'range', min: 0, max: 40 });
      input.addEventListener('input', () => engine.updateRadius(key, `${input.value}px`));
      container.append(field(`raio ${key}`, input, () => {
        input.value = parseInt(engine.tokens.radius[key], 10) || 0;
      }));
    }

    const sync = () => syncers.forEach((fn) => fn());
    sync();
    return engine.subscribe(sync);
  }

  registerSection({ id: 'inspect', title: 'Inspecionar', mount: mountInspector });
  registerSection({ id: 'theme', title: 'Tema', mount: mountTheme });

  const update = () => (window.M4Profiles.has(FEATURE) ? show() : hide());
  window.M4Profiles.subscribe(update);
  window.M4DevPanel = { registerSection };
  update();
})();
