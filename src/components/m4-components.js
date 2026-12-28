/**
 * Material 4 - Comportamento dos componentes
 * Tabs, modais e snackbar. O visual fica em m4-components.css.
 */
(function () {
  /** Liga um [role="tablist"]. onChange recebe o id do painel aberto. */
  function tabs(tablist, onChange = () => {}) {
    const items = Array.from(tablist.querySelectorAll('[role="tab"]'));

    function select(tab, focus = false) {
      items.forEach((item) => {
        const active = item === tab;
        item.setAttribute('aria-selected', String(active));
        item.tabIndex = active ? 0 : -1;
        document.getElementById(item.getAttribute('aria-controls')).hidden = !active;
      });
      if (focus) tab.focus();
      onChange(tab.getAttribute('aria-controls'));
    }

    tablist.addEventListener('click', (event) => {
      const tab = event.target.closest('[role="tab"]');
      if (tab) select(tab);
    });
    tablist.addEventListener('keydown', (event) => {
      const index = items.indexOf(document.activeElement);
      const target = {
        ArrowRight: (index + 1) % items.length,
        ArrowLeft: (index - 1 + items.length) % items.length,
        Home: 0,
        End: items.length - 1
      }[event.key];
      if (index < 0 || target === undefined) return;
      event.preventDefault();
      select(items[target], true);
    });

    return {
      show(panelId) {
        const tab = items.find((item) => item.getAttribute('aria-controls') === panelId);
        if (tab) select(tab);
      }
    };
  }

  /** Abre um <dialog class="m4-modal">. Fecha com [data-close], Esc ou toque fora. */
  function openModal(dialog) {
    if (!dialog.dataset.ready) {
      dialog.dataset.ready = 'true';
      dialog.addEventListener('click', (event) => {
        if (event.target === dialog || event.target.closest('[data-close]')) dialog.close();
      });
    }
    dialog.showModal();
  }

  let snackbarTimer = 0;

  /** Mostra um aviso curto. kind: 'info' | 'error'. */
  function snackbar(message, { kind = 'info', action, duration = 4000 } = {}) {
    let host = document.querySelector('.m4-snackbar');
    if (!host) {
      host = document.createElement('div');
      host.className = 'm4-snackbar';
      host.setAttribute('role', 'status');
      document.body.appendChild(host);
    }
    const hide = () => host.classList.remove('is-open');

    host.textContent = '';
    host.classList.toggle('m4-snackbar-error', kind === 'error');
    const text = document.createElement('span');
    text.textContent = message;
    host.appendChild(text);

    if (action) {
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'm4-snackbar-action';
      button.textContent = action.label;
      button.addEventListener('click', () => {
        hide();
        action.onClick();
      });
      host.appendChild(button);
    }

    host.classList.add('is-open');
    clearTimeout(snackbarTimer);
    snackbarTimer = setTimeout(hide, duration);
  }

  window.M4UI = { tabs, openModal, snackbar };
})();
