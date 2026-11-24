import { readFileSync, readdirSync, statSync } from 'node:fs';
import { join } from 'node:path';

const tokens = readFileSync(new URL('../../docs/design/TOKENS.md', import.meta.url), 'utf8');
const css = readFileSync(new URL('../src/estilos/tokens.css', import.meta.url), 'utf8');
const primitivas = [
  ['neutro/tinta', '#1b1916', '--neutro-tinta'],
  ['neutro/papel', '#ffffff', '--neutro-papel'],
  ['neutro/canvas', '#f3f1ed', '--neutro-canvas'],
  ['neutro/concreto-100', '#e8e5df', '--neutro-concreto-100'],
  ['neutro/concreto-200', '#d6d2ca', '--neutro-concreto-200'],
  ['neutro/concreto-300', '#b5b0a6', '--neutro-concreto-300'],
  ['neutro/grafite-600', '#5b564e', '--neutro-grafite-600'],
  ['sinal/verde-suave', '#d6f5e1', '--sinal-verde-suave'],
  ['sinal/verde-sinal', '#62d68f', '--sinal-verde-sinal'],
  ['sinal/verde-forte', '#1b7f46', '--sinal-verde-forte'],
  ['sinal/amarelo-suave', '#fff1bf', '--sinal-amarelo-suave'],
  ['sinal/amarelo-sinal', '#ffd84a', '--sinal-amarelo-sinal'],
  ['sinal/amarelo-forte', '#8a6a00', '--sinal-amarelo-forte'],
  ['sinal/vermelho-suave', '#ffdad6', '--sinal-vermelho-suave'],
  ['sinal/vermelho-sinal', '#ff7068', '--sinal-vermelho-sinal'],
  ['sinal/vermelho-forte', '#c0262d', '--sinal-vermelho-forte'],
  ['info/azul-sinal', '#8fb8ff', '--info-azul-sinal'],
  ['aco/aco', '#d3dae3', '--aco-aco'],
  ['aco/ardosia', '#66758b', '--aco-ardosia'],
  ['contraste/cobalto', '#2a4fe8', '--contraste-cobalto'],
  ['contraste/cobalto-claro', '#dbe3ff', '--contraste-cobalto-claro'],
];

const falhas = [];
for (const [nome, hex, variavel] of primitivas) {
  const linha = tokens.split('\n').find((item) => item.includes(`| ${nome} |`));
  if (!linha?.toLowerCase().includes(hex)) falhas.push(`TOKENS.md sem ${nome} ${hex}`);
  if (!css.includes(`${variavel}: ${hex}`)) falhas.push(`tokens.css sem ${variavel}: ${hex}`);
}
const espacos = ['8', '16', '24', '32', '48'];
for (const valor of espacos) {
  if (!css.includes(`--espacamento-${valor}: ${valor}px`)) falhas.push(`espaço ${valor}`);
}
for (const valor of ['4', '6', '8']) {
  if (!css.includes(`--raio-${valor}: ${valor}px`)) falhas.push(`raio ${valor}`);
}

const escala = new Set(espacos.map(Number));
const propriedade =
  /^\s*(padding|margin|gap|row-gap|column-gap|padding-(?:top|right|bottom|left|inline|block)|margin-(?:top|right|bottom|left|inline|block))\s*:\s*([^;]+);/gm;

function folhas(diretorio, lista = []) {
  for (const nome of readdirSync(diretorio)) {
    const caminho = join(diretorio, nome);
    if (statSync(caminho).isDirectory()) folhas(caminho, lista);
    else if (nome.endsWith('.css')) lista.push(caminho);
  }
  return lista;
}

const raiz = new URL('../src', import.meta.url).pathname;
for (const arquivo of folhas(raiz)) {
  const texto = readFileSync(arquivo, 'utf8').replace(/\/\*[\s\S]*?\*\//g, '');
  const linhas = texto.split('\n');
  linhas.forEach((linha, indice) => {
    propriedade.lastIndex = 0;
    let achado;
    while ((achado = propriedade.exec(linha))) {
      const valor = achado[2];
      for (const bruto of valor.matchAll(/(-?\d+(?:\.\d+)?)px/g)) {
        const numero = Number(bruto[1]);
        if (numero !== 0 && !escala.has(numero)) {
          falhas.push(`${arquivo}:${indice + 1} ${achado[1]} fora da escala: ${bruto[0]}`);
        }
      }
    }
  });
}

if (falhas.length) {
  falhas.forEach((item) => console.error(item));
  process.exit(1);
}
console.log(
  `check:tokens ok (${primitivas.length} primitivas, espaçamento, raio e padding/margin/gap)`,
);
