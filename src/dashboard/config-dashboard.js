(async function () {
  const defaultTokens = {
    colors: {
      bg: '#0b0f19',
      surface: '#131b2e',
      surfaceElevated: '#1b2640',
      border: '#263452',
      textPrimary: '#f1f5f9',
      textSecondary: '#94a3b8',
      accent: '#00f5a0',
      accentSecondary: '#00d9f5',
      purple: '#8b5cf6',
      danger: '#ef4444'
    },
    radius: { sm: '10px', md: '16px', lg: '24px', pill: '999px' }
  };

  let tokens = defaultTokens;
  try {
    const res = await fetch('./src/tokens/tokens.json');
    if (res.ok) tokens = await res.json();
  } catch (_) {}

  const engine = new window.M4TokenEngine(tokens);
  const blocker = new window.M4AdBlocker();
  engine.applyToDOM();

  const accentPicker = document.getElementById('accentPicker');
  const accent2Picker = document.getElementById('accent2Picker');
  const radiusRange = document.getElementById('radiusRange');
  const radiusVal = document.getElementById('radiusVal');
  const exportBtn = document.getElementById('exportTokensBtn');
  const tokenOutput = document.getElementById('tokenOutput');
  const toggleAdBlock = document.getElementById('toggleAdBlock');
  const adBlockStatus = document.getElementById('adBlockStatus');
  const testAdBtn = document.getElementById('testAdBtn');

  accentPicker.addEventListener('input', (e) => engine.updateColor('accent', e.target.value));
  accent2Picker.addEventListener('input', (e) => engine.updateColor('accentSecondary', e.target.value));
  radiusRange.addEventListener('input', (e) => {
    const val = `${e.target.value}px`;
    radiusVal.textContent = val;
    engine.updateRadius('lg', val);
  });

  exportBtn.addEventListener('click', () => {
    tokenOutput.textContent = engine.exportJSON();
  });

  function renderAdStatus() {
    const st = blocker.getStatus();
    adBlockStatus.textContent = `${st.enabled ? 'ATIVO' : 'PAUSADO'} • ${st.rulesCount} regras • ${st.blockedCount} bloqueados`;
  }

  toggleAdBlock.addEventListener('click', () => {
    blocker.toggle();
    renderAdStatus();
  });

  testAdBtn.addEventListener('click', () => {
    blocker.shouldBlock('https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js');
    renderAdStatus();
  });

  renderAdStatus();
})();
