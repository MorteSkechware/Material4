/**
 * Material 4 - Settings
 * Guarda as configurações no localStorage, com gravação agrupada para não travar a interface.
 */
(function () {
  class M4Settings {
    constructor(key = 'm4.settings') {
      this.key = key;
      this.sources = {};
      this.timer = 0;
      this.storage = M4Settings.findStorage();
      this.saved = this.read();
      this.listeners = new Set();

      // Em celular a página pode ser encerrada sem aviso depois de ficar oculta.
      window.addEventListener('pagehide', () => this.flush());
      document.addEventListener('visibilitychange', () => {
        if (document.hidden) this.flush();
      });
    }

    /** No WebView o localStorage é null sem setDomStorageEnabled(true); em outros casos, o acesso lança erro. */
    static findStorage() {
      try {
        const storage = window.localStorage;
        storage.setItem('m4.probe', '1');
        storage.removeItem('m4.probe');
        return storage;
      } catch (_) {
        return null;
      }
    }

    get available() {
      return this.storage !== null;
    }

    read() {
      if (!this.storage) return {};
      try {
        const data = JSON.parse(this.storage.getItem(this.key));
        return data && typeof data === 'object' ? data : {};
      } catch (_) {
        return {};
      }
    }

    /** Registra uma seção: getState é chamado a cada gravação. Devolve o que estava salvo. */
    register(name, getState) {
      this.sources[name] = getState;
      return this.saved[name];
    }

    save() {
      clearTimeout(this.timer);
      this.timer = setTimeout(() => this.flush(), 300);
    }

    flush() {
      if (!this.timer) return;
      clearTimeout(this.timer);
      this.timer = 0;
      if (!this.storage) return;

      const data = { ...this.saved };
      Object.keys(this.sources).forEach((name) => {
        data[name] = this.sources[name]();
      });
      try {
        this.storage.setItem(this.key, JSON.stringify(data));
        this.saved = data;
      } catch (_) {
        this.storage = null;
      }
      this.listeners.forEach((callback) => callback(this.available));
    }

    subscribe(callback) {
      this.listeners.add(callback);
      return () => this.listeners.delete(callback);
    }

    clear() {
      clearTimeout(this.timer);
      this.timer = 0;
      this.saved = {};
      if (this.storage) this.storage.removeItem(this.key);
    }
  }

  window.M4Settings = M4Settings;
})();
