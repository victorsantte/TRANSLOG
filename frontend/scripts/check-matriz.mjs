import { readFileSync } from 'node:fs';

const texto = readFileSync(
  new URL('../../docs/frontend/MATRIZ_DE_ACOES.md', import.meta.url),
  'utf8',
);
const blocos = texto.split(/^## /m).slice(1);
const falhas = [];
if (!blocos.length) falhas.push('nenhum frame na matriz');
for (const bloco of blocos) {
  const nome = bloco.split('\n')[0]?.trim();
  if (!/Figma: \d+ instâncias interativas/.test(bloco)) {
    falhas.push(`${nome}: sem cabeçalho Figma: N instâncias interativas`);
  }
  for (const linha of bloco.split('\n')) {
    if (!linha.startsWith('| TL-')) continue;
    const colunas = linha.split('|').map((item) => item.trim());
    const estado = colunas[7] ?? '';
    const endpoint = colunas[5] ?? '';
    const teste = colunas[8] ?? '';
    if (!estado) falhas.push(`${nome}: linha sem estado final`);
    if (estado === 'funciona' && !endpoint) falhas.push(`${nome}: funciona sem endpoint`);
    if (!teste) falhas.push(`${nome}: linha sem teste`);
  }
}
if (falhas.length) {
  falhas.forEach((item) => console.error(item));
  process.exit(1);
}
console.log(`check:matriz ok (${blocos.length} frames)`);
