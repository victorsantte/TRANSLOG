import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';

const raiz = new URL('../src', import.meta.url);
const hex = /#[0-9a-fA-F]{3,8}\b/;
const falhas = [];

function andar(diretorio) {
  for (const nome of readdirSync(diretorio)) {
    const caminho = join(diretorio, nome);
    if (statSync(caminho).isDirectory()) {
      andar(caminho);
      continue;
    }
    if (caminho.endsWith('tokens.css')) continue;
    if (!/\.(css|ts|tsx)$/.test(caminho)) continue;
    const linhas = readFileSync(caminho, 'utf8').split('\n');
    linhas.forEach((linha, indice) => {
      if (hex.test(linha)) falhas.push(`${caminho}:${indice + 1}`);
    });
  }
}

andar(raiz.pathname);
if (falhas.length) {
  console.error('hex solto fora de tokens.css');
  falhas.forEach((item) => console.error(item));
  process.exit(1);
}
console.log('hex solto: nenhum');
