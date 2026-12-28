// Gera src/tokens/tokens.js a partir de tokens.json.
// Navegadores e WebViews bloqueiam fetch() em file://, então o app carrega esta cópia por <script>.
import { readFileSync, writeFileSync } from 'node:fs';

const source = new URL('../src/tokens/tokens.json', import.meta.url);
const target = new URL('../src/tokens/tokens.js', import.meta.url);

const catalog = JSON.parse(readFileSync(source, 'utf8'));
writeFileSync(
  target,
  `// Gerado por "npm run sync:tokens". Edite tokens.json, não este arquivo.\nwindow.M4_TOKENS = ${JSON.stringify(catalog, null, 2)};\n`
);
