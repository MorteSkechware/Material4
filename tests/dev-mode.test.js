// Rodar: npm test. Sem o Playwright e o Chromium instalados, estes testes são pulados.
const { test: nodeTest, before, after, beforeEach, afterEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const http = require('node:http');
const path = require('node:path');
const { pathToFileURL } = require('node:url');

let chromium;
try { ({ chromium } = require('playwright')); } catch (_) { /* opcional: ver docs/modo-dev.md */ }
const skip = chromium ? false : 'Playwright não instalado';
const test = (name, run) => nodeTest(name, { skip }, run);

const ROOT = path.join(__dirname, '..');
const TYPES = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.json': 'application/json' };

let server, url, browser, context, page, errors;

before(async () => {
  if (skip) return;
  server = http.createServer((req, res) => {
    const name = req.url.split('?')[0];
    const file = path.join(ROOT, name === '/' ? 'index.html' : name);
    fs.readFile(file, (error, data) => {
      res.writeHead(error ? 404 : 200, { 'Content-Type': TYPES[path.extname(file)] || 'text/plain' });
      res.end(data);
    });
  }).listen(0, '127.0.0.1');
  await new Promise((resolve) => server.once('listening', resolve));
  url = `http://127.0.0.1:${server.address().port}/`;
  browser = await chromium.launch();
});
after(async () => { await browser?.close(); server?.close(); });

async function openPage(target = url, options = {}) {
  context = await browser.newContext(options);
  page = await context.newPage();
  errors = [];
  page.on('pageerror', (error) => errors.push(error.message));
  await page.goto(target);
  await page.waitForFunction(() => window.M4DevPanel);
}
beforeEach(() => (skip ? undefined : openPage()));
afterEach(async () => {
  if (skip) return;
  await context.close();
  assert.deepEqual(errors, []);
});

const setProfile = (id) => page.selectOption('[data-m4-profile-switcher]', id);
const panelCount = () => page.locator('.m4-dev').count();
const openPanel = async () => {
  await setProfile('dev');
  await page.click('.m4-dev-toggle');
};
const cssVar = (name) => page.evaluate(
  (n) => getComputedStyle(document.documentElement).getPropertyValue(n).trim(), name);

test('no perfil padrão o painel não existe na página', async () => {
  assert.equal(await panelCount(), 0);
});

test('o painel aparece com o perfil de desenvolvedor e some ao sair dele', async () => {
  await openPanel();
  assert.ok(await page.isVisible('.m4-dev-panel'));
  await setProfile('default');
  assert.equal(await panelCount(), 0);
});

test('o perfil escolhido continua valendo depois de recarregar', async () => {
  await setProfile('dev');
  await page.reload();
  assert.equal(await panelCount(), 1);
  assert.equal(await page.inputValue('[data-m4-profile-switcher]'), 'dev');
});

test('um perfil salvo que não existe mais volta para o padrão', async () => {
  await page.evaluate(() => localStorage.setItem('m4.settings', '{"profile":"apagado"}'));
  await page.reload();
  assert.equal(await panelCount(), 0);
  assert.equal(await page.inputValue('[data-m4-profile-switcher]'), 'default');
});

test('funciona sem localStorage, como em um WebView sem DOM storage', async () => {
  await context.addInitScript(() => {
    Object.defineProperty(window, 'localStorage', { value: null });
  });
  await page.reload();
  await setProfile('dev');
  assert.equal(await panelCount(), 1);
});

test('escolher um botão na tela mostra seus tokens sem acioná-lo', async () => {
  await openPanel();
  await page.evaluate(() => {
    window.clicks = 0;
    const button = Object.assign(document.createElement('button'),
      { id: 'alvo', className: 'm4-btn', textContent: 'Alvo' });
    button.addEventListener('click', () => { window.clicks += 1; });
    document.body.prepend(button);
    window.scrollTo(0, 0);
  });
  await page.click('text=Escolher na tela');
  const box = await page.locator('#alvo').boundingBox();
  await page.mouse.click(box.x + box.width / 2, box.y + box.height / 2);
  const details = await page.innerText('.m4-dev-details');
  assert.match(details, /button#alvo\.m4-btn/);
  assert.match(details, /--m4-color-accent\b/);
  assert.match(details, /Tokens usados/);
  assert.equal(await page.evaluate(() => window.clicks), 0);
  assert.equal(await page.locator('.m4-dev-layer').count(), 0);
});

test('aberto como arquivo, o inspetor indica os tokens pelo valor', async () => {
  await context.close();
  await openPage(pathToFileURL(path.join(ROOT, 'index.html')).href);
  await openPanel();
  await page.locator('.m4-dev-list button', { hasText: /^m4-card/ }).first().click();
  const details = await page.innerText('.m4-dev-details');
  assert.match(details, /Tokens prováveis/);
  assert.match(details, /--m4-color-surface\b/);
});

test('trocar o preset no painel muda o tema na hora', async () => {
  await openPanel();
  await page.click('[data-target="theme"]');
  const before = await cssVar('--m4-color-bg');
  await page.selectOption('.m4-dev-field select', 'minimal-light');
  assert.notEqual(await cssVar('--m4-color-bg'), before);
});

test('"Restaurar tudo" volta para o perfil padrão', async () => {
  await setProfile('dev');
  await page.click('#resetAllBtn');
  await Promise.all([page.waitForNavigation(), page.click('#confirmResetBtn')]);
  assert.equal(await panelCount(), 0);
});

test('trocar uma cor no painel muda o tema na hora', async () => {
  await openPanel();
  await page.click('[data-target="theme"]');
  await page.locator('.m4-dev-field', { hasText: /^accent$/ }).locator('input').fill('#ff0066');
  assert.equal(await cssVar('--m4-color-accent'), '#ff0066');
});

test('a seção é encerrada ao trocar de seção, fechar o painel e sair do perfil', async () => {
  await page.evaluate(() => {
    window.log = [];
    window.M4DevPanel.registerSection({
      id: 'extra', title: 'Extra',
      mount() { window.log.push('abre'); return () => window.log.push('fecha'); }
    });
  });
  await openPanel();
  const open = () => page.click('[data-target="extra"]');
  await open();
  await page.click('[data-target="theme"]');
  await open();
  await page.click('.m4-dev-toggle');
  await page.click('.m4-dev-toggle');
  await setProfile('default');
  assert.deepEqual(await page.evaluate(() => window.log),
    ['abre', 'fecha', 'abre', 'fecha', 'abre', 'fecha']);
});

test('em tela de celular o painel cabe na largura', async () => {
  await page.setViewportSize({ width: 360, height: 740 });
  await openPanel();
  const box = await page.locator('.m4-dev-panel').boundingBox();
  assert.ok(box.x >= 0 && box.x + box.width <= 360, JSON.stringify(box));
});
