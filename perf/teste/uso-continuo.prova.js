'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const { medir, limites } = require('../medir');
const { avaliar, relatorio } = require('../avaliar');

test('uso contínuo do dashboard fica dentro dos limites', async (t) => {
  const { resumo, configuracao } = await medir();
  t.diagnostic(JSON.stringify(configuracao));
  relatorio(resumo, limites).split('\n').forEach((linha) => t.diagnostic(linha));
  assert.deepEqual(avaliar(resumo, limites), [], 'limites ultrapassados');
});
