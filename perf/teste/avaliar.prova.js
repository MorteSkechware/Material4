'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const { percentil, tendencia, resumir, avaliar } = require('../avaliar');
const limites = require('../limites.json');

const ciclo = (extra = {}) => ({
  quadros: Array(100).fill(16.7),
  trabalhoMs: 200,
  memoriaBytes: 2 * 1024 * 1024,
  elementos: 100,
  ouvintes: 10,
  ...extra,
});
const resumoDe = (gerar) =>
  resumir({ ciclos: Array.from({ length: 12 }, (_, i) => gerar(i)), ociosoMsPorSegundo: 1 });
const nomes = (resumo) => avaliar(resumo, limites).map((v) => v.nome);

test('percentil e tendência', () => {
  assert.equal(percentil([3, 1, 2, 4], 0.5), 2);
  assert.equal(tendencia([0, 2, 4, 6]), 2);
  assert.equal(tendencia([5, 5, 900, 5, 5]), 0);
});

test('uso estável passa em todos os limites', () => {
  assert.deepEqual(nomes(resumoDe(() => ciclo())), []);
});

test('cada tipo de piora aparece na métrica certa', () => {
  assert.deepEqual(nomes(resumoDe((i) => ciclo({ memoriaBytes: 2e6 + i * 50 * 1024 }))), ['memoriaKBPorCiclo']);
  assert.deepEqual(nomes(resumoDe((i) => ciclo({ elementos: 100 + i }))), ['elementosPorCiclo']);
  assert.deepEqual(nomes(resumoDe((i) => ciclo({ ouvintes: 10 + i }))), ['ouvintesPorCiclo']);
  assert.deepEqual(nomes(resumoDe((i) => ciclo({ trabalhoMs: 200 + i * 20 }))), ['pioraDoTrabalhoPct']);
});

test('o valor igual ao limite passa e métrica sem valor reprova', () => {
  const umLimite = { x: { max: 5 } };
  assert.equal(avaliar({ x: 5 }, umLimite).length, 0);
  assert.equal(avaliar({ x: 5.01 }, umLimite).length, 1);
  assert.equal(avaliar({ x: NaN }, umLimite).length, 1);
  assert.equal(avaliar({}, umLimite).length, 1);
});
