'use strict';

/**
 * Um ciclo de uso. Roda dentro da página, com uma ação por quadro, e termina
 * no mesmo estado em que começou, para que qualquer crescimento seja vazamento.
 * Um controle ausente interrompe a medição, em vez de medir uma tela vazia.
 */
async function cicloDeUso() {
  const quadros = [];
  let anterior = await new Promise(requestAnimationFrame);
  const quadro = async () => {
    const agora = await new Promise(requestAnimationFrame);
    quadros.push(agora - anterior);
    anterior = agora;
  };
  const controle = (seletor) => {
    const el = document.querySelector(seletor);
    if (!el) throw new Error(`Controle ${seletor} não encontrado; atualize perf/cenario.js.`);
    return el;
  };
  const clicar = async (seletor) => {
    controle(seletor).click();
    await quadro();
  };
  const definir = async (seletor, valor) => {
    const el = controle(seletor);
    el.value = valor;
    el.dispatchEvent(new Event('input', { bubbles: true }));
    await quadro();
  };
  const rolar = async () => {
    const altura = document.documentElement.scrollHeight - innerHeight;
    for (let i = 1; i <= 20; i += 1) {
      scrollTo(0, altura * (1 - Math.abs(i / 10 - 1)));
      await quadro();
    }
  };

  // Tema: arrastar cores e raio, trocar de preset e voltar ao inicial.
  await clicar('#tab-theme');
  for (const id of ['#color-accent', '#color-accentSecondary']) {
    for (let i = 0; i < 30; i += 1) {
      await definir(id, `#${(0x204060 + i * 0x030201).toString(16).padStart(6, '0')}`);
    }
  }
  for (let i = 0; i < 30; i += 1) await definir('#radius-lg', String(4 + i));
  const presets = document.querySelectorAll('#presetList button').length;
  if (presets < 2) throw new Error('Presets não encontrados; atualize perf/cenario.js.');
  for (let i = 2; i <= presets; i += 1) await clicar(`#presetList button:nth-child(${i})`);
  await clicar('#presetList button:nth-child(1)');
  await rolar();

  // Componentes: modal, avisos e a tabela, com os skeletons animando.
  await clicar('#tab-components');
  for (let i = 0; i < 5; i += 1) {
    await clicar('#demoModalBtn');
    await clicar('#demoModal [data-close]');
    await clicar('#demoSnackBtn');
  }
  await rolar();

  // Filtro: bloqueios seguidos, uma regra que entra e sai, pausar e reativar.
  await clicar('#tab-filter');
  for (let i = 0; i < 20; i += 1) await clicar('#testForm [type="submit"]');
  controle('form[data-list="blacklist"] [name="domain"]').value = 'medicao.example';
  await clicar('form[data-list="blacklist"] [type="submit"]');
  await quadro();
  await clicar('[aria-label="Remover medicao.example da blacklist"]');
  await clicar('#filterSwitch');
  await clicar('#filterSwitch');
  await clicar('#resetCountBtn');
  await rolar();

  // API: digitar um endereço e apagar. Nada é enviado.
  await clicar('#tab-api');
  const endereco = 'https://api.exemplo.com/v1';
  for (let i = 1; i <= endereco.length; i += 1) await definir('#apiBaseUrl', endereco.slice(0, i));
  await definir('#apiBaseUrl', '');

  // Modo dev: abrir o painel, passar por todas as seções e sair do perfil.
  const perfil = async (id) => {
    const el = controle('[data-m4-profile-switcher]');
    el.value = id;
    el.dispatchEvent(new Event('change', { bubbles: true }));
    await quadro();
  };
  await perfil('dev');
  await clicar('.m4-dev-toggle');
  for (const secao of ['inspect', 'theme', 'perf']) {
    await clicar(`.m4-dev-nav [data-target="${secao}"]`);
    for (let i = 0; i < 5; i += 1) await quadro();
  }
  await perfil('default');
  await clicar('#tab-theme');
  scrollTo(0, 0);
  return quadros;
}

module.exports = { cicloDeUso };
