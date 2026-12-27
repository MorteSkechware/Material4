/**
 * Material 4 - Seção "Desempenho" do painel do modo dev
 * Mostra a fluidez e a memória deste aparelho enquanto a seção está aberta.
 * Fechada, não mede nem agenda nada. Os limites automáticos ficam em perf/.
 */
(function () {
  if (!window.M4DevPanel) return;

  const LOST_FRAME_MS = 25; // 1,5 quadro em uma tela de 60 Hz
  const UPDATE_MS = 1000;
  const MB = 1024 * 1024;
  const format = (value, digits = 0) =>
    value.toLocaleString('pt-BR', { minimumFractionDigits: digits, maximumFractionDigits: digits });

  // Só existe em navegadores baseados no Chromium, e com valor aproximado.
  const usedMemory = () => (performance.memory ? performance.memory.usedJSHeapSize : null);

  function mount(container) {
    const list = document.createElement('dl');
    const rows = {};
    ['Tempo medido', 'Quadros por segundo', 'Quadros lentos', 'Maior travada', 'Memória JavaScript', 'Elementos na página']
      .forEach((label) => {
        const dt = document.createElement('dt');
        const dd = document.createElement('dd');
        dt.textContent = label;
        dd.textContent = '…';
        rows[label] = dd;
        list.append(dt, dd);
      });
    const details = document.createElement('div');
    details.className = 'm4-dev-details';
    const restart = document.createElement('button');
    restart.type = 'button';
    restart.className = 'm4-btn m4-btn-outline';
    restart.textContent = 'Recomeçar';
    details.append(list, restart);
    container.append(details);

    let request = 0;
    let previous = null; // horário do quadro anterior; null depois de uma pausa
    let start, frames, lost, longest, memoryAtStart, lastUpdate, framesAtUpdate;

    function reset() {
      previous = null;
      start = lastUpdate = performance.now();
      frames = lost = longest = framesAtUpdate = 0;
      memoryAtStart = usedMemory();
    }

    function update(now) {
      const seconds = Math.round((now - start) / 1000);
      const memory = usedMemory();
      rows['Tempo medido'].textContent = `${Math.floor(seconds / 60)} min ${seconds % 60} s`;
      rows['Quadros por segundo'].textContent = format(((frames - framesAtUpdate) * 1000) / (now - lastUpdate));
      rows['Quadros lentos'].textContent = `${format(frames ? (100 * lost) / frames : 0, 1)}%`;
      rows['Maior travada'].textContent = `${format(longest)} ms`;
      rows['Memória JavaScript'].textContent = memory === null
        ? 'não disponível neste navegador'
        : `cerca de ${format(memory / MB, 1)} MB (${memory < memoryAtStart ? '−' : '+'}${format(Math.abs(memory - memoryAtStart) / MB, 1)} MB)`;
      rows['Elementos na página'].textContent = format(document.getElementsByTagName('*').length);
      lastUpdate = now;
      framesAtUpdate = frames;
    }

    function onFrame(now) {
      if (previous !== null) {
        const interval = now - previous;
        frames += 1;
        if (interval > LOST_FRAME_MS) lost += 1;
        longest = Math.max(longest, interval);
      }
      previous = now;
      if (now - lastUpdate >= UPDATE_MS) update(now);
      request = requestAnimationFrame(onFrame);
    }

    // Em segundo plano o navegador para os quadros; a volta não é uma travada.
    const onVisibility = () => {
      previous = null;
      lastUpdate = performance.now();
      framesAtUpdate = frames;
    };

    restart.addEventListener('click', reset);
    document.addEventListener('visibilitychange', onVisibility);
    reset();
    request = requestAnimationFrame(onFrame);

    return () => {
      cancelAnimationFrame(request);
      document.removeEventListener('visibilitychange', onVisibility);
    };
  }

  window.M4DevPanel.registerSection({ id: 'perf', title: 'Desempenho', mount });
})();
