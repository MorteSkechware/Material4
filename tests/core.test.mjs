import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import vm from 'node:vm';

const read = (path) => readFileSync(new URL(`../${path}`, import.meta.url), 'utf8');
const catalog = JSON.parse(read('src/tokens/tokens.json'));

/** Carrega os scripts como o navegador faz, com o mínimo de DOM que eles usam. */
function load() {
  const window = { location: { hostname: 'app.local' } };
  const context = vm.createContext({ window, URL, document: { baseURI: 'https://app.local/' } });
  ['src/tokens/tokens.js', 'src/core/token-engine.js', 'src/core/ad-blocker.js'].forEach((path) => vm.runInContext(read(path), context));
  return window;
}

function fakeRoot() {
  const vars = new Map();
  let writes = 0;
  return {
    vars,
    get writes() { return writes; },
    style: {
      setProperty(name, value) { writes += 1; vars.set(name, value); },
      removeProperty(name) { vars.delete(name); }
    }
  };
}

function engineWithRoot() {
  const { M4TokenEngine } = load();
  const engine = new M4TokenEngine(catalog);
  const root = fakeRoot();
  const apply = engine.applyToDOM.bind(engine);
  engine.applyToDOM = () => apply(root);
  engine.applyToDOM();
  return { engine, root, M4TokenEngine };
}

test('tokens.js está em dia com tokens.json (rode npm run sync:tokens)', () => {
  assert.equal(JSON.stringify(load().M4_TOKENS), JSON.stringify(catalog));
});

test('todos os presets têm as mesmas cores e texto legível', () => {
  const { engine, M4TokenEngine } = engineWithRoot();
  const keys = Object.keys(catalog.presets['dark-mint'].colors);
  engine.listPresets().forEach(({ id, colors }) => {
    assert.deepEqual(Object.keys(colors), keys, id);
    ['textPrimary', 'textSecondary', 'accent'].forEach((key) => {
      ['bg', 'surface'].forEach((bg) => {
        assert.ok(M4TokenEngine.contrast(colors[key], colors[bg]) >= 4.5, `${id}: ${key} sobre ${bg}`);
      });
    });
  });
});

test('trocar de preset atualiza as variáveis CSS', () => {
  const { engine, root } = engineWithRoot();
  engine.applyPreset('cyberpunk-rgb');
  assert.equal(root.vars.get('--m4-color-accent'), '#ff2bd6');
  assert.equal(root.vars.get('--m4-radius-lg'), '12px');
  assert.equal(root.vars.get('--m4-radius-pill'), '999px');
  engine.applyPreset('minimal-light');
  assert.equal(root.vars.get('color-scheme'), 'light');
  assert.equal(root.vars.get('--m4-color-onAccent'), '#ffffff');
});

test('uma edição escreve só a variável que mudou', () => {
  const { engine, root } = engineWithRoot();
  const before = root.writes;
  engine.updateRadius('lg', '30px');
  assert.equal(root.writes - before, 1);
});

test('editar um preset não altera o catálogo', () => {
  const { engine } = engineWithRoot();
  engine.updateColor('accent', '#123456');
  engine.applyPreset('dark-mint');
  assert.equal(engine.tokens.colors.accent, '#00f5a0');
});

test('exportar e importar devolve o mesmo tema', () => {
  const { engine } = engineWithRoot();
  engine.applyPreset('cyberpunk-rgb');
  engine.updateColor('accent', '#abcdef');
  const exported = engine.exportJSON();
  engine.applyPreset('minimal-light');
  engine.importJSON(exported);
  assert.deepEqual(JSON.parse(engine.exportJSON()), JSON.parse(exported));
});

test('importa o formato da v0.1 e completa o que falta', () => {
  const { engine } = engineWithRoot();
  engine.importJSON('{"meta":{"name":"Antigo"},"colors":{"bg":"#FFF"},"radius":{"lg":"8px"}}');
  assert.equal(engine.tokens.colors.bg, '#ffffff');
  assert.equal(engine.tokens.colors.accent, '#00f5a0');
  assert.equal(engine.tokens.meta.scheme, 'light');
});

test('importação inválida é recusada e mantém o tema atual', () => {
  const { engine } = engineWithRoot();
  const before = engine.exportJSON();
  [
    'nada',
    '[]',
    '{}',
    '{"colors":{"bg":"url(https://ruim.com/x.png)"}}',
    '{"colors":{"bg":"red"}}',
    '{"colors":{"a;b":"#ffffff"}}',
    '{"colors":{},"radius":{"lg":"calc(1px)"}}',
    '{"colors":{},"typography":{"fontFamily":"x;}"}}'
  ].forEach((text) => assert.throws(() => engine.importJSON(text), undefined, text));
  assert.equal(engine.exportJSON(), before);
});

test('o estado salvo restaura preset e tema editado', () => {
  const { engine } = engineWithRoot();
  engine.applyPreset('minimal-light');
  assert.equal(engine.getState().theme, null);
  engine.updateRadius('lg', '3px');
  const state = JSON.parse(JSON.stringify(engine.getState()));
  const other = engineWithRoot().engine;
  other.restoreState(state);
  assert.equal(other.tokens.radius.lg, '3px');
  assert.equal(other.presetId, 'minimal-light');
});

test('o filtro compara domínios, não trechos da URL', () => {
  const blocker = new (load().M4AdBlocker)();
  assert.equal(blocker.check('https://stats.g.doubleclick.net/a').blocked, true);
  assert.equal(blocker.check('//doubleclick.net/a').blocked, true);
  assert.equal(blocker.check('https://loja.com/?ref=doubleclick.net').blocked, false);
  assert.equal(blocker.check('https://naodoubleclick.net/').blocked, false);
  assert.equal(blocker.check('/interno.js').reason, 'same-host');
});

test('a whitelist vence a blacklist', () => {
  const blocker = new (load().M4AdBlocker)();
  blocker.addRule('whitelist', 'ads.doubleclick.net');
  assert.equal(blocker.check('https://ads.doubleclick.net/').reason, 'whitelist');
  assert.equal(blocker.check('https://outro.doubleclick.net/').blocked, true);
});

test('regras são normalizadas, movidas entre listas e validadas', () => {
  const blocker = new (load().M4AdBlocker)();
  assert.equal(blocker.addRule('blacklist', ' https://Ads.Exemplo.com/x?y=1 '), 'ads.exemplo.com');
  assert.equal(blocker.addRule('blacklist', '||banner.com^'), 'banner.com');
  assert.equal(blocker.addRule('blacklist', '*.rastreio.com'), 'rastreio.com');
  assert.throws(() => blocker.addRule('blacklist', 'banner.com'));
  blocker.addRule('whitelist', 'banner.com');
  assert.equal(blocker.blacklist.includes('banner.com'), false);
  ['', 'com', 'a b.com', 'javascript:alert(1)'].forEach((text) => assert.throws(() => blocker.addRule('blacklist', text), undefined, text));
});

test('o contador soma bloqueios, ignora o filtro pausado e limita o histórico', () => {
  const blocker = new (load().M4AdBlocker)();
  for (let i = 0; i < 50; i += 1) blocker.shouldBlock('https://doubleclick.net/');
  blocker.shouldBlock('https://exemplo.com/');
  blocker.toggle(false);
  blocker.shouldBlock('https://doubleclick.net/');
  assert.equal(blocker.getStatus().blockedCount, 50);
  assert.equal(blocker.recent.length, 20);
});
