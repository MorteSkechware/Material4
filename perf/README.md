# Desempenho em uso contínuo

Repete um ciclo de uso do Dashboard no Chromium, em tela de celular (412 × 915) e com a CPU 4 vezes mais lenta, e compara o resultado com `limites.json`. As dependências ficam só nesta pasta: o Material 4 continua sem nenhuma.

```bash
cd perf
npm install
npx playwright install chromium
npm test          # todos os testes, cerca de 6 minutos
npm run medir     # só a medição, cerca de 2 minutos; grava resultados/ultimo.json
```

Não rode nada pesado ao mesmo tempo: a fluidez depende da máquina. Memória, elementos e ouvintes quase não variam.

| Variável | Padrão | Efeito |
| --- | --- | --- |
| `M4_PERF_CICLOS` | 12 | Ciclos medidos, depois de 8 de aquecimento |
| `M4_PERF_MINUTOS` | 0 | Repete por pelo menos esse tempo, por exemplo 30 |
| `M4_PERF_CPU` | 4 | Quantas vezes a CPU fica mais lenta |
| `M4_PERF_RAIZ` | raiz do repositório | Pasta com o `index.html` a medir |

## O que é medido

Cada ciclo arrasta cores e raio, troca de preset, abre modais e avisos, bloqueia 20 requisições, cria e remove uma regra, digita um endpoint e abre todas as seções do modo dev. Ele termina no estado em que começou, então o que cresce de um ciclo para outro é vazamento.

| Métrica | Limite | O que indica |
| --- | --- | --- |
| `quadroP95Ms` | 34 ms | 95% dos quadros chegam em até 2 atualizações de tela |
| `quadrosPerdidosPct` | 10% | Quadros com mais de 25 ms |
| `quadroMaisLongoMs` | 200 ms | Maior travada |
| `trabalhoPorQuadroMs` | 16 ms | Trabalho médio por quadro |
| `pioraDoTrabalhoPct` | 50% | Trabalho por quadro no fim comparado ao início |
| `ociosoMsPorSegundo` | 10 ms/s | Trabalho com a tela parada |
| `memoriaKBPorCiclo` | 5 KB | Tendência da memória após coleta de lixo |
| `memoriaFinalMB` | 5 MB | Memória JavaScript no fim |
| `elementosPorCiclo` | 0,5 | Tendência de nós do DOM, inclusive os soltos |
| `ouvintesPorCiclo` | 0,1 | Tendência de ouvintes de eventos |

Os limites são uma primeira proposta, calibrada no Chromium de um servidor. Para mudar um deles, edite `limites.json`. `teste/defeitos.prova.js` coloca cinco defeitos na página, um por vez, e exige que o limite correspondente seja ultrapassado.

Se um controle do Dashboard mudar de id, a medição para com um erro que pede para atualizar `cenario.js`.

## O que isto não mede

- Aparelhos Android reais: a CPU reduzida é uma aproximação, e não há GPU no teste automático. Para conferir em um aparelho, abra a seção **Desempenho** do modo dev.
- Memória de imagens, CSS e GPU: só a memória JavaScript entra na conta.
- No painel, a memória vem de `performance.memory`, que não é padrão e tem valor aproximado. Onde ela não existe, o painel avisa e mostra o resto.
