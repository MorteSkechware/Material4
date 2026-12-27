'use strict';
const fs = require('node:fs/promises');
const path = require('node:path');
const { chromium } = require('playwright');
const { servir } = require('./servidor');
const { cicloDeUso } = require('./cenario');
const { resumir, avaliar, relatorio } = require('./avaliar');
const limites = require('./limites.json');

const RAIZ = path.resolve(__dirname, '..');

function positivo(nome, padrao) {
  const valor = Number(process.env[nome] || padrao);
  if (!Number.isFinite(valor) || valor < 0) throw new Error(`${nome} deve ser um número positivo.`);
  return valor;
}

/**
 * Repete o ciclo de uso em uma tela de celular com a CPU reduzida.
 * @param {object} opcoes
 * @param {string} [opcoes.raiz] pasta que contém o index.html
 * @param {number} [opcoes.ciclos] ciclos medidos (o aquecimento é à parte)
 * @param {number} [opcoes.aquecimento] ciclos descartados enquanto o navegador otimiza o código
 * @param {number} [opcoes.minutos] se maior que zero, repete por este tempo
 * @param {number} [opcoes.cpu] quantas vezes a CPU fica mais lenta
 * @param {Function} [opcoes.defeito] função executada na página; usada para provar os limites
 */
async function medir({
  raiz = process.env.M4_PERF_RAIZ || RAIZ,
  ciclos = positivo('M4_PERF_CICLOS', 12),
  minutos = positivo('M4_PERF_MINUTOS', 0),
  cpu = positivo('M4_PERF_CPU', 4),
  aquecimento = 8,
  defeito,
} = {}) {
  await fs.access(path.join(raiz, 'index.html'));
  const servidor = await servir(raiz);
  let navegador;
  try {
    navegador = await chromium.launch();
    const contexto = await navegador.newContext({
      viewport: { width: 412, height: 915 },
      isMobile: true,
      hasTouch: true,
    });
    const pagina = await contexto.newPage();
    const erros = [];
    pagina.on('pageerror', (e) => erros.push(e.message));
    await pagina.goto(servidor.url, { waitUntil: 'networkidle' });
    if (defeito) await pagina.evaluate(defeito);

    const cdp = await contexto.newCDPSession(pagina);
    await cdp.send('Performance.enable');
    await cdp.send('Emulation.setCPUThrottlingRate', { rate: Math.max(1, cpu) });
    const trabalhoMs = async () => {
      const { metrics } = await cdp.send('Performance.getMetrics');
      return metrics.find((m) => m.name === 'TaskDuration').value * 1000;
    };

    const amostras = [];
    const inicio = Date.now();
    const continuar = () =>
      amostras.length < ciclos + aquecimento || Date.now() - inicio < minutos * 60_000;
    while (continuar()) {
      const antes = await trabalhoMs();
      const quadros = await pagina.evaluate(cicloDeUso);
      const trabalho = (await trabalhoMs()) - antes;
      await cdp.send('HeapProfiler.collectGarbage');
      const { usedSize } = await cdp.send('Runtime.getHeapUsage');
      const dom = await cdp.send('Memory.getDOMCounters');
      amostras.push({
        quadros,
        trabalhoMs: trabalho,
        memoriaBytes: usedSize,
        elementos: dom.nodes,
        ouvintes: dom.jsEventListeners,
      });
    }

    // Tela parada: espera os avisos (4 s) e as transições acabarem e mede 3 segundos.
    await new Promise((ok) => setTimeout(ok, 5000));
    const antes = await trabalhoMs();
    await new Promise((ok) => setTimeout(ok, 3000));
    const ociosoMsPorSegundo = ((await trabalhoMs()) - antes) / 3;

    if (erros.length) throw new Error(`Erros na página durante a medição:\n${erros.join('\n')}`);
    const medidos = amostras.slice(aquecimento);
    return {
      configuracao: { ciclos: medidos.length, cpu, segundos: Math.round((Date.now() - inicio) / 1000), navegador: navegador.version() },
      resumo: resumir({ ciclos: medidos, ociosoMsPorSegundo }),
      ciclos: medidos,
    };
  } finally {
    await navegador?.close();
    await servidor.fechar();
  }
}

module.exports = { medir, limites };

if (require.main === module) {
  medir().then(async (resultado) => {
    const saida = path.join(__dirname, 'resultados');
    await fs.mkdir(saida, { recursive: true });
    await fs.writeFile(path.join(saida, 'ultimo.json'), JSON.stringify(resultado, null, 2));
    console.log(resultado.configuracao);
    console.log(relatorio(resultado.resumo, limites));
    if (avaliar(resultado.resumo, limites).length) process.exitCode = 1;
  }).catch((erro) => {
    console.error(erro);
    process.exitCode = 1;
  });
}
