/**
 * Material 4 - Perfis de uso
 * Guarda o perfil ativo e avisa quem depende dele. Um perfil só liga recursos
 * de interface: não é controle de acesso, pois qualquer pessoa pode trocá-lo.
 */
(function () {
  const DEFAULT_PROFILE = 'default';

  const { settings } = window.M4App;
  const profiles = new Map();
  const listeners = new Set();

  const M4Profiles = {
    /** Ex.: register({ id: 'tester', name: 'Testador', features: ['devtools'] }) */
    register({ id, name, features = [] }) {
      profiles.set(id, { id, name, features: [...features] });
      renderSwitchers();
    },
    list() { return [...profiles.values()]; },
    get active() { return profiles.get(activeId) || profiles.get(DEFAULT_PROFILE); },
    has(feature) { return this.active.features.includes(feature); },
    set(id) {
      if (!profiles.has(id)) throw new Error(`Perfil desconhecido: ${id}`);
      if (id === this.active.id) return;
      activeId = id;
      settings.save();
      syncSwitchers();
      listeners.forEach((cb) => cb(this.active));
    },
    subscribe(callback) {
      listeners.add(callback);
      return () => listeners.delete(callback);
    }
  };

  let activeId = settings.register('profile', () => activeId) || DEFAULT_PROFILE;

  // Todo <select data-m4-profile-switcher> da página vira um seletor de perfil.
  const switchers = () => document.querySelectorAll('select[data-m4-profile-switcher]');

  function syncSwitchers() {
    switchers().forEach((select) => { select.value = M4Profiles.active.id; });
  }
  function renderSwitchers() {
    switchers().forEach((select) => {
      select.replaceChildren(...M4Profiles.list().map((p) => new Option(p.name, p.id)));
    });
    if (profiles.has(DEFAULT_PROFILE)) syncSwitchers();
  }

  M4Profiles.register({ id: DEFAULT_PROFILE, name: 'Padrão' });
  M4Profiles.register({ id: 'dev', name: 'Desenvolvedor', features: ['devtools'] });
  switchers().forEach((select) => {
    select.addEventListener('change', () => M4Profiles.set(select.value));
  });

  window.M4Profiles = M4Profiles;
})();
