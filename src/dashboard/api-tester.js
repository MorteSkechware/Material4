/**
 * Material 4 - Teste de API
 * Monta e envia a requisição. Não conhece a interface, para poder ser usado fora do Dashboard.
 */
(function () {
  const TIMEOUT_MS = 15000;
  const MAX_CHARS = 50000;

  function buildUrl(baseUrl, path = '') {
    const base = baseUrl.trim();
    const suffix = path.trim();
    if (!/^https?:\/\//i.test(base)) throw new Error('A URL base precisa começar com http:// ou https://.');
    const joined = !suffix || /^[?#]/.test(suffix) ? base + suffix : `${base.replace(/\/+$/, '')}/${suffix.replace(/^\/+/, '')}`;
    try {
      return new URL(joined).href;
    } catch (_) {
      throw new Error('A URL não é válida.');
    }
  }

  function parseHeaders(text) {
    const headers = new Headers();
    text.split('\n').map((line) => line.trim()).filter(Boolean).forEach((line) => {
      const split = line.indexOf(':');
      try {
        if (split < 1) throw new Error();
        headers.append(line.slice(0, split).trim(), line.slice(split + 1).trim());
      } catch (_) {
        // Não repete a linha no erro: ela pode conter uma credencial.
        throw new Error('Há um cabeçalho inválido. Use o formato Nome: valor.');
      }
    });
    return headers;
  }

  function isJSON(text) {
    try {
      JSON.parse(text);
      return true;
    } catch (_) {
      return false;
    }
  }

  function formatBody(text) {
    const pretty = text.length <= MAX_CHARS && isJSON(text) ? JSON.stringify(JSON.parse(text), null, 2) : text;
    return pretty.length > MAX_CHARS ? `${pretty.slice(0, MAX_CHARS)}\n… (conteúdo cortado)` : pretty;
  }

  /** Envia e devolve { ok, status, statusText, ms, bytes, type, body }. */
  async function send({ baseUrl, path, method, headersText = '', bodyText = '' }) {
    const url = buildUrl(baseUrl, path);
    const headers = parseHeaders(headersText);
    const init = { method, headers };
    if (bodyText.trim() && method !== 'GET' && method !== 'HEAD') {
      init.body = bodyText;
      if (!headers.has('Content-Type') && isJSON(bodyText)) headers.set('Content-Type', 'application/json');
    }

    const controller = new AbortController();
    init.signal = controller.signal;
    const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);
    const start = performance.now();
    try {
      const response = await fetch(url, init);
      const buffer = await response.arrayBuffer();
      const type = (response.headers.get('Content-Type') || '').split(';')[0];
      const isBinary = /^(image|audio|video|font)\/|octet-stream|pdf|zip/.test(type) && !/svg/.test(type);
      return {
        ok: response.ok,
        status: response.status,
        statusText: response.statusText,
        ms: Math.round(performance.now() - start),
        bytes: buffer.byteLength,
        type,
        body: isBinary ? '(conteúdo binário)' : formatBody(new TextDecoder().decode(buffer))
      };
    } catch (error) {
      if (error.name === 'AbortError') throw new Error(`Sem resposta em ${TIMEOUT_MS / 1000} segundos.`);
      throw new Error('Sem resposta. O servidor pode estar fora do ar ou não permitir chamadas desta página (CORS).');
    } finally {
      clearTimeout(timer);
    }
  }

  window.M4ApiTester = { buildUrl, parseHeaders, send };
})();
