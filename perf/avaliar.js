'use strict';

const QUADRO_PERDIDO_MS = 25; // 1,5 quadro em uma tela de 60 Hz

function percentil(valores, p) {
  if (!valores.length) return NaN;
  const ordenados = [...valores].sort((a, b) => a - b);
  return ordenados[Math.min(ordenados.length - 1, Math.ceil(p * ordenados.length) - 1)];
}

const mediana = (valores) => percentil(valores, 0.5);
const media = (valores) => valores.reduce((a, b) => a + b, 0) / valores.length;

/** Inclinação de Theil-Sen: um pico isolado não altera a tendência. */
function tendencia(valores) {
  const inclinacoes = [];
  for (let i = 0; i < valores.length; i += 1) {
    for (let j = i + 1; j < valores.length; j += 1) {
      inclinacoes.push((valores[j] - valores[i]) / (j - i));
    }
  }
  return mediana(inclinacoes);
}

/** Junta as amostras de cada ciclo nas métricas que têm limite. */
function resumir({ ciclos, ociosoMsPorSegundo }) {
  if (ciclos.length < 6) throw new Error('São necessários pelo menos 6 ciclos medidos.');
  const quadros = ciclos.flatMap((c) => c.quadros);
  const trabalho = ciclos.map((c) => c.trabalhoMs / c.quadros.length);
  const terco = Math.floor(ciclos.length / 3);
  const inicio = mediana(trabalho.slice(0, terco));
  const fim = mediana(trabalho.slice(-terco));

  return {
    quadroP95Ms: percentil(quadros, 0.95),
    quadrosPerdidosPct: (100 * quadros.filter((q) => q > QUADRO_PERDIDO_MS).length) / quadros.length,
    quadroMaisLongoMs: quadros.reduce((a, b) => Math.max(a, b), 0),
    trabalhoPorQuadroMs: media(trabalho),
    pioraDoTrabalhoPct: 100 * (fim / inicio - 1),
    ociosoMsPorSegundo,
    memoriaKBPorCiclo: tendencia(ciclos.map((c) => c.memoriaBytes / 1024)),
    memoriaFinalMB: ciclos.at(-1).memoriaBytes / 1024 / 1024,
    elementosPorCiclo: tendencia(ciclos.map((c) => c.elementos)),
    ouvintesPorCiclo: tendencia(ciclos.map((c) => c.ouvintes)),
  };
}

/** Devolve os limites ultrapassados. Métrica ausente ou inválida também reprova. */
function avaliar(resumo, limites) {
  return Object.entries(limites)
    .filter(([nome, { max }]) => !(Number.isFinite(resumo[nome]) && resumo[nome] <= max))
    .map(([nome, { max, unidade, descricao }]) => ({ nome, valor: resumo[nome], max, unidade, descricao }));
}

const numero = (n) => (Number.isFinite(n) ? n.toFixed(2) : 'sem valor');

function relatorio(resumo, limites) {
  const reprovadas = new Set(avaliar(resumo, limites).map((v) => v.nome));
  return Object.entries(limites)
    .map(([nome, { max, unidade }]) =>
      `${reprovadas.has(nome) ? 'ACIMA ' : 'ok    '}${nome.padEnd(22)}${numero(resumo[nome]).padStart(10)}  limite ${max} ${unidade}`)
    .join('\n');
}

module.exports = { percentil, tendencia, resumir, avaliar, relatorio };
