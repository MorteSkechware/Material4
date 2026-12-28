'use strict';
const http = require('node:http');
const fs = require('node:fs/promises');
const path = require('node:path');

const TIPOS = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
};

/** Servidor local só de leitura, para não depender de `npx serve`. */
async function servir(raiz) {
  const base = path.resolve(raiz);
  const servidor = http.createServer(async (req, res) => {
    try {
      const { pathname } = new URL(req.url, 'http://localhost');
      const arquivo = path.join(base, decodeURIComponent(pathname === '/' ? '/index.html' : pathname));
      if (!arquivo.startsWith(base + path.sep)) throw new Error('fora da raiz');
      const corpo = await fs.readFile(arquivo);
      res.writeHead(200, { 'content-type': TIPOS[path.extname(arquivo)] || 'application/octet-stream' });
      res.end(corpo);
    } catch {
      res.writeHead(404).end();
    }
  });
  await new Promise((ok, erro) => servidor.once('error', erro).listen(0, '127.0.0.1', ok));
  return {
    url: `http://127.0.0.1:${servidor.address().port}/`,
    fechar: () => new Promise((ok) => { servidor.close(ok); servidor.closeAllConnections(); }),
  };
}

module.exports = { servir };
