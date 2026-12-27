'use strict';
/**
 * Prova que a medição pega problemas reais: cada caso coloca um defeito na
 * página e exige que o limite correspondente seja ultrapassado.
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const { medir, limites } = require('../medir');
const { avaliar } = require('../avaliar');

const defeitos = {
  memoriaKBPorCiclo: () => {
    window.vazamento = [];
    document.getElementById('testForm').addEventListener('submit', () => {
      window.vazamento.push(Array.from({ length: 200 }, () => Math.random()));
    });
  },
  elementosPorCiclo: () => {
    window.soltos = [];
    document.getElementById('filterSwitch').addEventListener('change', () => {
      window.soltos.push(document.createElement('div'));
    });
  },
  ouvintesPorCiclo: () => {
    document.getElementById('demoSnackBtn').addEventListener('click', () => {
      window.addEventListener('resize', () => {});
    });
  },
  quadrosPerdidosPct: () => {
    document.getElementById('radius-lg').addEventListener('input', () => {
      const fim = performance.now() + 40;
      while (performance.now() < fim);
    });
  },
  ociosoMsPorSegundo: () => {
    setInterval(() => {
      const fim = performance.now() + 10;
      while (performance.now() < fim);
    }, 100);
  },
};

for (const [metrica, defeito] of Object.entries(defeitos)) {
  test(`defeito proposital ultrapassa ${metrica}`, async () => {
    const { resumo } = await medir({ defeito, ciclos: 6, aquecimento: 3, minutos: 0 });
    const nomes = avaliar(resumo, limites).map((v) => v.nome);
    assert.ok(nomes.includes(metrica), `${metrica} = ${resumo[metrica]}; acima do limite: ${nomes}`);
  });
}
