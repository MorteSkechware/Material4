/**
 * Material 4 - Ad-Blocker / Filtro de Rede
 * Regras por domínio (blacklist e whitelist), contador e interceptação de requisições da página.
 *
 * Alcance: fetch, XMLHttpRequest, sendBeacon e o src de script, img e iframe definido por JavaScript.
 * Recursos escritos direto no HTML (ou via innerHTML) e o conteúdo de iframes de outra origem não
 * passam por aqui; em um app Android, isso exige WebViewClient.shouldInterceptRequest.
 */
(function () {
  const DEFAULT_BLACKLIST = [
    'doubleclick.net',
    'googlesyndication.com',
    'googleadservices.com',
    'adservice.google.com',
    'google-analytics.com',
    'googletagmanager.com',
    'adnxs.com',
    'criteo.com',
    'taboola.com',
    'outbrain.com',
    'scorecardresearch.com',
    'analytics.example.com'
  ];
  const LISTS = ['blacklist', 'whitelist'];
  const MAX_RECENT = 20;

  /** Aceita "ads.com", "*.ads.com", "||ads.com^" ou uma URL inteira. Devolve null se for inválido. */
  function normalizeDomain(input) {
    const text = String(input).trim().toLowerCase().replace(/^\|\|/, '').replace(/\^$/, '').replace(/^\*\./, '');
    if (!text || /\s/.test(text)) return null;
    try {
      const host = new URL(/^[a-z][a-z\d+.-]*:\/\//.test(text) ? text : `http://${text}`).hostname.replace(/\.$/, '');
      return /^(?:[a-z\d_](?:[a-z\d_-]*[a-z\d_])?\.)+[a-z\d-]+$/.test(host) ? host : null;
    } catch (_) {
      return null;
    }
  }

  const matches = (host, domain) => host === domain || host.endsWith(`.${domain}`);

  class M4AdBlocker {
    constructor() {
      this.listeners = new Set();
      this.recent = [];
      this.uninstall = null;
      this.enabled = true;
      this.blockedCount = 0;
      this.blacklist = [...DEFAULT_BLACKLIST];
      this.whitelist = [];
    }

    /** Consulta sem contar. A whitelist sempre vence, e o próprio site nunca é bloqueado. */
    check(url) {
      let target;
      try {
        target = new URL(url, document.baseURI);
      } catch (_) {
        return { blocked: false, reason: 'invalid', rule: null, host: '' };
      }
      const host = target.hostname.replace(/\.$/, '');
      const result = (blocked, reason, rule = null) => ({ blocked, reason, rule, host });

      if (!/^https?:$/.test(target.protocol)) return result(false, 'local');
      if (!this.enabled) return result(false, 'paused');
      if (host === window.location.hostname) return result(false, 'same-host');

      const allowed = this.whitelist.find((domain) => matches(host, domain));
      if (allowed) return result(false, 'whitelist', allowed);
      const denied = this.blacklist.find((domain) => matches(host, domain));
      return denied ? result(true, 'blacklist', denied) : result(false, 'no-rule');
    }

    /** Consulta e, se for o caso, soma ao contador. */
    shouldBlock(url) {
      const { blocked, rule, host } = this.check(url);
      if (blocked) {
        this.blockedCount += 1;
        this.recent.unshift({ host, rule, time: Date.now() });
        this.recent.length = Math.min(this.recent.length, MAX_RECENT);
        this.notify();
      }
      return blocked;
    }

    /** Adiciona a uma lista e tira da outra, para um domínio não ficar nas duas. */
    addRule(list, input) {
      if (!LISTS.includes(list)) throw new Error(`Lista desconhecida: ${list}`);
      const domain = normalizeDomain(input);
      if (!domain) throw new Error('Digite um domínio válido, como anuncios.com.');
      if (this[list].includes(domain)) throw new Error(`${domain} já está nesta lista.`);

      const other = list === 'blacklist' ? 'whitelist' : 'blacklist';
      this[other] = this[other].filter((item) => item !== domain);
      this[list].push(domain);
      this.notify();
      return domain;
    }

    removeRule(list, domain) {
      if (!LISTS.includes(list)) throw new Error(`Lista desconhecida: ${list}`);
      this[list] = this[list].filter((item) => item !== domain);
      this.notify();
    }

    addDomain(domain) {
      return this.addRule('blacklist', domain);
    }

    resetRules() {
      this.blacklist = [...DEFAULT_BLACKLIST];
      this.whitelist = [];
      this.notify();
    }

    resetCount() {
      this.blockedCount = 0;
      this.recent = [];
      this.notify();
    }

    toggle(state) {
      this.enabled = typeof state === 'boolean' ? state : !this.enabled;
      this.notify();
      return this.enabled;
    }

    getStatus() {
      return {
        enabled: this.enabled,
        blockedCount: this.blockedCount,
        rulesCount: this.blacklist.length + this.whitelist.length
      };
    }

    subscribe(callback) {
      this.listeners.add(callback);
      return () => this.listeners.delete(callback);
    }

    notify() {
      this.listeners.forEach((callback) => callback(this));
    }

    getState() {
      const { enabled, blockedCount, blacklist, whitelist } = this;
      return { enabled, blockedCount, blacklist: [...blacklist], whitelist: [...whitelist] };
    }

    restoreState(state) {
      if (!state || typeof state !== 'object') return;
      const clean = (list) => [...new Set(list.map(normalizeDomain).filter(Boolean))];
      if (typeof state.enabled === 'boolean') this.enabled = state.enabled;
      if (Number.isSafeInteger(state.blockedCount) && state.blockedCount >= 0) this.blockedCount = state.blockedCount;
      LISTS.forEach((list) => {
        if (Array.isArray(state[list])) this[list] = clean(state[list]);
      });
      this.notify();
    }

    /** Liga a interceptação. Deve rodar antes dos outros scripts da página. */
    install() {
      if (this.uninstall) return this.uninstall;
      const blocker = this;
      const undo = [];
      const patch = (target, name, create) => {
        const original = Object.getOwnPropertyDescriptor(target, name);
        Object.defineProperty(target, name, create(original));
        undo.push(() => Object.defineProperty(target, name, original));
      };
      const patchMethod = (target, name, wrap) =>
        patch(target, name, (original) => ({ ...original, value: wrap(original.value) }));

      patchMethod(window, 'fetch', (original) => function (input, init) {
        const url = input instanceof Request ? input.url : String(input);
        if (blocker.shouldBlock(url)) return Promise.reject(new TypeError('Bloqueado pelo filtro do Material 4'));
        return original.call(window, input, init);
      });

      const requestUrls = new WeakMap();
      patchMethod(XMLHttpRequest.prototype, 'open', (original) => function (method, url, ...rest) {
        requestUrls.set(this, String(url));
        // Sem o terceiro argumento a requisição é assíncrona; passar undefined a tornaria síncrona.
        return original.call(this, method, url, ...rest);
      });
      patchMethod(XMLHttpRequest.prototype, 'send', (original) => function (body) {
        if (!requestUrls.has(this) || !blocker.shouldBlock(requestUrls.get(this))) return original.call(this, body);
        setTimeout(() => {
          this.dispatchEvent(new ProgressEvent('error'));
          this.dispatchEvent(new ProgressEvent('loadend'));
        });
        return undefined;
      });

      // Devolve true para a página não tentar de novo por outro caminho.
      patchMethod(Navigator.prototype, 'sendBeacon', (original) => function (url, data) {
        return blocker.shouldBlock(String(url)) ? true : original.call(this, url, data);
      });

      const elements = [HTMLScriptElement, HTMLImageElement, HTMLIFrameElement];
      const blockElement = (element, url) => {
        if (!blocker.shouldBlock(url)) return false;
        setTimeout(() => element.dispatchEvent(new Event('error')));
        return true;
      };
      elements.forEach((type) => {
        patch(type.prototype, 'src', (original) => ({
          ...original,
          set(value) {
            if (!blockElement(this, String(value))) original.set.call(this, value);
          }
        }));
      });
      patchMethod(Element.prototype, 'setAttribute', (original) => function (name, value) {
        const isSource = String(name).toLowerCase() === 'src' && elements.some((type) => this instanceof type);
        if (isSource && blockElement(this, String(value))) return undefined;
        return original.call(this, name, value);
      });

      this.uninstall = () => {
        undo.reverse().forEach((restore) => restore());
        this.uninstall = null;
      };
      return this.uninstall;
    }
  }

  window.M4AdBlocker = M4AdBlocker;
})();
