'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const path = require('node:path');
const { chromium } = require('playwright');
const { servir } = require('../servidor');

test('a seção Desempenho mede só enquanto está aberta', async (t) => {
  const servidor = await servir(path.resolve(__dirname, '../..'));
  t.after(() => servidor.fechar());
  const navegador = await chromium.launch();
  t.after(() => navegador.close());
  const pagina = await navegador.newPage();
  await pagina.goto(servidor.url);

  await pagina.selectOption('[data-m4-profile-switcher]', 'dev');
  await pagina.click('.m4-dev-toggle');
  await pagina.click('.m4-dev-nav [data-target="perf"]');
  await pagina.waitForFunction(() => /min/.test(document.querySelector('[data-section="perf"] dd')?.textContent));
  const texto = await pagina.innerText('[data-section="perf"]');
  assert.match(texto, /Quadros por segundo\s+\d+/);
  assert.match(texto, /cerca de [\d,]+ MB/);

  await pagina.selectOption('[data-m4-profile-switcher]', 'default');
  const pedidos = await pagina.evaluate(async () => {
    const original = window.requestAnimationFrame;
    let total = 0;
    window.requestAnimationFrame = (cb) => { total += 1; return original.call(window, cb); };
    await new Promise((ok) => setTimeout(ok, 300));
    window.requestAnimationFrame = original;
    return total;
  });
  assert.equal(pedidos, 0);
});

test('sem a API de memória, a seção avisa e continua medindo', async (t) => {
  const servidor = await servir(path.resolve(__dirname, '../..'));
  t.after(() => servidor.fechar());
  const navegador = await chromium.launch();
  t.after(() => navegador.close());
  const pagina = await navegador.newPage();
  await pagina.addInitScript(() => Object.defineProperty(performance, 'memory', { value: undefined }));
  await pagina.goto(servidor.url);
  await pagina.selectOption('[data-m4-profile-switcher]', 'dev');
  await pagina.click('.m4-dev-toggle');
  await pagina.click('.m4-dev-nav [data-target="perf"]');
  await pagina.getByText('não disponível neste navegador').waitFor({ timeout: 5000 });
});
