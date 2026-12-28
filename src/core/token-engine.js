/**
 * Material 4 - Token Engine
 * Resolve presets, valida temas importados e sincroniza tokens com variáveis CSS em tempo real.
 */
(function () {
  const KEY = /^[a-zA-Z][\w-]{0,39}$/;
  const HEX = /^#(?:[0-9a-f]{3}|[0-9a-f]{6})$/i;
  const LENGTH = /^(?:0|\d{1,4}(?:\.\d{1,3})?(?:px|rem|em))$/;
  const FONT = /^[\w\s,'"-]{1,200}$/;

  const clone = (value) => JSON.parse(JSON.stringify(value));
  const isObject = (value) => value !== null && typeof value === 'object' && !Array.isArray(value);

  /** Sempre devolve #rrggbb em minúsculas, o único formato aceito por <input type="color">. */
  function normalizeHex(value) {
    const hex = value.toLowerCase();
    return hex.length === 4 ? '#' + hex.slice(1).replace(/./g, '$&$&') : hex;
  }

  function toRgb(hex) {
    const n = parseInt(normalizeHex(hex).slice(1), 16);
    return [n >> 16, (n >> 8) & 255, n & 255];
  }

  function luminance(hex) {
    const [r, g, b] = toRgb(hex).map((channel) => {
      const c = channel / 255;
      return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    });
    return 0.2126 * r + 0.7152 * g + 0.0722 * b;
  }

  /** Contraste WCAG entre duas cores hex (1 a 21). */
  function contrast(a, b) {
    const [hi, lo] = [luminance(a), luminance(b)].sort((x, y) => y - x);
    return (hi + 0.05) / (lo + 0.05);
  }

  /** Escolhe texto claro ou escuro, o que for mais legível sobre todos os fundos dados. */
  function readableOn(...backgrounds) {
    const worst = (text) => Math.min(...backgrounds.map((bg) => contrast(text, bg)));
    return worst('#061018') >= worst('#ffffff') ? '#061018' : '#ffffff';
  }

  const rgba = (hex, alpha) => `rgba(${toRgb(hex).join(', ')}, ${alpha})`;

  /**
   * Valida um tema vindo de fora. Só passam valores nos formatos esperados: um valor como
   * url(...) em uma variável CSS faria o navegador buscar um endereço externo.
   */
  function validateTheme(input) {
    if (!isObject(input)) throw new Error('O JSON precisa ser um objeto com os tokens do tema.');
    if (!isObject(input.colors)) throw new Error('Falta o grupo "colors" no tema.');

    const errors = [];
    const readGroup = (name, pattern, expected, normalize = (v) => v) => {
      const group = input[name];
      const result = {};
      if (group === undefined) return result;
      if (!isObject(group)) {
        errors.push(`"${name}" precisa ser um objeto`);
        return result;
      }
      Object.keys(group).forEach((key) => {
        const value = group[key];
        if (!KEY.test(key)) errors.push(`nome inválido em "${name}": ${key}`);
        else if (typeof value !== 'string' || !pattern.test(value)) errors.push(`${name}.${key} precisa ser ${expected}`);
        else result[key] = normalize(value);
      });
      return result;
    };

    const theme = {
      colors: readGroup('colors', HEX, 'uma cor hex, como #00f5a0', normalizeHex),
      radius: readGroup('radius', LENGTH, 'uma medida, como 16px'),
      spacing: readGroup('spacing', LENGTH, 'uma medida, como 16px'),
      typography: {}
    };

    const typography = isObject(input.typography) ? input.typography : {};
    [['fontFamily', FONT, 'uma lista de fontes'], ['baseSize', LENGTH, 'uma medida, como 15px']].forEach(
      ([key, pattern, expected]) => {
        const value = typography[key];
        if (value === undefined) return;
        if (typeof value === 'string' && pattern.test(value)) theme.typography[key] = value;
        else errors.push(`typography.${key} precisa ser ${expected}`);
      }
    );

    if (errors.length) {
      const extra = errors.length > 3 ? ` (e mais ${errors.length - 3})` : '';
      throw new Error(`Tema não importado: ${errors.slice(0, 3).join('; ')}${extra}.`);
    }

    const meta = isObject(input.meta) ? input.meta : {};
    theme.meta = { name: typeof meta.name === 'string' && meta.name.trim() ? meta.name.trim().slice(0, 60) : 'Tema importado' };
    if (meta.scheme === 'light' || meta.scheme === 'dark') theme.meta.scheme = meta.scheme;
    return theme;
  }

  class M4TokenEngine {
    /** @param catalog conteúdo de tokens.json: { defaultPreset, base, presets } */
    constructor(catalog) {
      this.listeners = new Set();
      this.applied = new Map();
      this.root = null;
      this.catalog = clone(catalog);
      this.presetId = this.catalog.defaultPreset;
      this.customized = false;
      this.tokens = this.resolvePreset(this.presetId);
    }

    listPresets() {
      return Object.keys(this.catalog.presets).map((id) => {
        const { name, scheme, colors } = this.catalog.presets[id];
        return { id, name, scheme, colors: { ...colors } };
      });
    }

    hasPreset(id) {
      return Object.prototype.hasOwnProperty.call(this.catalog.presets, id);
    }

    resolvePreset(id) {
      if (!this.hasPreset(id)) throw new Error(`Preset desconhecido: ${id}`);
      const { base, meta } = this.catalog;
      const preset = this.catalog.presets[id];
      return clone({
        meta: { name: preset.name, scheme: preset.scheme, version: meta.version },
        colors: preset.colors,
        radius: { ...base.radius, ...preset.radius },
        spacing: { ...base.spacing, ...preset.spacing },
        typography: { ...base.typography, ...preset.typography }
      });
    }

    applyPreset(id) {
      this.tokens = this.resolvePreset(id);
      this.presetId = id;
      this.customized = false;
      this.applyToDOM();
    }

    /** Troca o catálogo (tokens.json editado). Um tema personalizado em uso é mantido. */
    setCatalog(catalog) {
      this.catalog = clone(catalog);
      if (!this.hasPreset(this.presetId)) this.presetId = this.catalog.defaultPreset;
      if (!this.customized) this.tokens = this.resolvePreset(this.presetId);
      this.applyToDOM();
    }

    /** Escreve no DOM só as variáveis que mudaram desde a última aplicação. */
    applyToDOM(root = document.documentElement) {
      if (root !== this.root) {
        this.root = root;
        this.applied.clear();
      }

      const next = this.toCSSVariables();
      this.applied.forEach((_, name) => {
        if (!next.has(name)) root.style.removeProperty(name);
      });
      next.forEach((value, name) => {
        if (this.applied.get(name) !== value) root.style.setProperty(name, value);
      });
      this.applied = next;

      this.listeners.forEach((callback) => callback(this.tokens));
    }

    toCSSVariables() {
      const { meta, colors, radius, spacing, typography } = this.tokens;
      const vars = new Map();
      const add = (prefix, group) => Object.keys(group).forEach((key) => vars.set(`--m4-${prefix}-${key}`, group[key]));

      add('color', colors);
      add('radius', radius);
      add('space', spacing);
      vars.set('--m4-font-family', typography.fontFamily);
      vars.set('--m4-font-size', typography.baseSize);

      // Derivadas: mantêm texto e realces legíveis com qualquer cor escolhida.
      vars.set('--m4-color-onAccent', readableOn(colors.accent, colors.accentSecondary));
      vars.set('--m4-color-onDanger', readableOn(colors.danger));
      vars.set('--m4-color-accentSoft', rgba(colors.accent, 0.14));
      vars.set('--m4-color-accentLine', rgba(colors.accent, 0.35));
      vars.set('color-scheme', meta.scheme);
      return vars;
    }

    updateToken(group, key, value) {
      this.tokens[group][key] = value;
      this.customized = true;
      this.applyToDOM();
    }

    updateColor(key, value) {
      if (!HEX.test(value)) throw new Error(`Cor inválida: ${value}`);
      this.updateToken('colors', key, normalizeHex(value));
    }

    updateRadius(key, value) {
      if (!LENGTH.test(value)) throw new Error(`Medida inválida: ${value}`);
      this.updateToken('radius', key, value);
    }

    updateFontSize(value) {
      if (!LENGTH.test(value)) throw new Error(`Medida inválida: ${value}`);
      this.updateToken('typography', 'baseSize', value);
    }

    subscribe(callback) {
      this.listeners.add(callback);
      return () => this.listeners.delete(callback);
    }

    exportJSON() {
      return JSON.stringify(this.tokens, null, 2);
    }

    /** Importa um tema exportado. Tokens ausentes são completados pelo preset padrão. */
    importJSON(text) {
      let data;
      try {
        data = JSON.parse(text);
      } catch (_) {
        throw new Error('O texto não é um JSON válido.');
      }
      this.loadTheme(data);
    }

    loadTheme(data) {
      const theme = validateTheme(data);
      const fallback = this.resolvePreset(this.catalog.defaultPreset);
      const colors = { ...fallback.colors, ...theme.colors };
      const scheme = theme.meta.scheme || (luminance(colors.bg) > 0.4 ? 'light' : 'dark');

      this.tokens = {
        meta: { name: theme.meta.name, scheme, version: fallback.meta.version },
        colors,
        radius: { ...fallback.radius, ...theme.radius },
        spacing: { ...fallback.spacing, ...theme.spacing },
        typography: { ...fallback.typography, ...theme.typography }
      };
      this.customized = true;
      this.applyToDOM();
    }

    /** Estado mínimo para salvar: um preset intacto guarda só o id. */
    getState() {
      return { presetId: this.presetId, theme: this.customized ? clone(this.tokens) : null };
    }

    restoreState(state) {
      if (!isObject(state)) return;
      if (typeof state.presetId === 'string' && this.hasPreset(state.presetId)) this.applyPreset(state.presetId);
      if (state.theme) this.loadTheme(state.theme);
    }
  }

  M4TokenEngine.contrast = contrast;
  window.M4TokenEngine = M4TokenEngine;
})();
