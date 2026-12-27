/**
 * Material 4 - Token Engine
 * Sincroniza tokens JSON com variáveis CSS em tempo real.
 */
class M4TokenEngine {
  constructor(initialTokens) {
    this.tokens = structuredClone(initialTokens);
    this.listeners = new Set();
  }

  applyToDOM(root = document.documentElement) {
    const { colors, radius, spacing, typography } = this.tokens;
    Object.entries(colors || {}).forEach(([k, v]) => root.style.setProperty(`--m4-color-${k}`, v));
    Object.entries(radius || {}).forEach(([k, v]) => root.style.setProperty(`--m4-radius-${k}`, v));
    Object.entries(spacing || {}).forEach(([k, v]) => root.style.setProperty(`--m4-space-${k}`, v));
    if (typography?.fontFamily) root.style.setProperty('--m4-font-family', typography.fontFamily);
    if (typography?.baseSize) root.style.setProperty('--m4-font-size', typography.baseSize);

    this.listeners.forEach((cb) => cb(this.tokens));
  }

  updateColor(key, value) {
    if (!this.tokens.colors) this.tokens.colors = {};
    this.tokens.colors[key] = value;
    this.applyToDOM();
  }

  updateRadius(key, value) {
    if (!this.tokens.radius) this.tokens.radius = {};
    this.tokens.radius[key] = value;
    this.applyToDOM();
  }

  subscribe(callback) {
    this.listeners.add(callback);
    return () => this.listeners.delete(callback);
  }

  exportJSON() {
    return JSON.stringify(this.tokens, null, 2);
  }
}

window.M4TokenEngine = M4TokenEngine;
