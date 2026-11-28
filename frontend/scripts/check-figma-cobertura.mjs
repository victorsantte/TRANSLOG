import { readFileSync, readdirSync, statSync } from 'node:fs';
import { join } from 'node:path';

const fonte = readFileSync(new URL('../src/fundacao/sets.ts', import.meta.url), 'utf8');
const nomes = [...fonte.matchAll(/'([^']+)'/g)].map((item) => item[1]);
let codigo = '';
function andar(diretorio) {
  for (const nome of readdirSync(diretorio)) {
    const caminho = join(diretorio, nome);
    if (statSync(caminho).isDirectory()) andar(caminho);
    else if (nome.endsWith('.tsx')) codigo += readFileSync(caminho, 'utf8');
  }
}
andar(new URL('../src/componentes', import.meta.url).pathname);
const marcas = {
  'Abas / Aba': 'export function Abas',
  Avatar: 'export function Avatar',
  'Barra de capacidade': 'export function BarraCapacidade',
  Botão: 'export function Botao',
  'Botão simples': 'export function BotaoSimples',
  'Botão ícone': 'export function BotaoIcone',
  Busca: 'export function Busca',
  'Caixa de seleção': 'export function CaixaSelecao',
  'Campo de texto': 'export function CampoTexto',
  Card: 'export function Card',
  'Card de KPI': 'export function CardKpi',
  'Chip de estado': 'export function ChipEstado',
  Contador: 'export function Contador',
  Data: 'export function CampoData',
  'Envio de arquivo': 'export function EnvioArquivo',
  'Etiqueta de categoria': 'export function EtiquetaCategoria',
  'Faixa de alerta': 'export function FaixaAlerta',
  Interruptor: 'export function Interruptor',
  'Item de checklist': 'export function ItemChecklist',
  'Item de linha do tempo': 'export function ItemLinhaTempo',
  'Item de notificação': 'export function ItemNotificacao',
  'Lista suspensa / Item': 'export function ItemLista',
  Modal: 'export function Modal',
  'Navegação / Grupo de menu': 'export function GrupoMenu',
  'Navegação / Item de menu': 'export function ItemMenu',
  'Navegação / Migalhas de pão': 'export function Migalhas',
  Opção: 'export function Opcao',
  Seleção: 'export function Selecao',
  'Sobreposição / Botão simples': 'export function BotaoSobreposicao',
  'Sobreposição / Diálogo de confirmação': 'export function DialogoConfirmacao',
  'Sobreposição / Toast': 'export function Toast',
  'Tabela / Botão de ação': 'export function BotaoAcao',
  'Tabela / Botão de página': 'export function BotaoPagina',
  'Tabela / Chip de status': 'export function ChipStatus',
  'Tabela / Estado': 'export function EstadoTabela',
  'Tabela / Linha': 'export function LinhaTabela',
  'Área de texto': 'export function AreaTexto',
};
const faltas = nomes.filter((nome) => !codigo.includes(marcas[nome]));
const estruturaisFigma = [
  ['BarraLateral', 'node-id=4-1392'],
  ['BarraSuperior', 'node-id=4-1560'],
];
const estruturaisPlaceholder = [
  ['Skeleton', 'divergência: sem fonte no Figma'],
  ['EstadoVazio', 'divergência: sem fonte no Figma'],
];
const doFigma = estruturaisFigma.filter(
  ([nome, marca]) => codigo.includes(`export function ${nome}`) && codigo.includes(marca),
).length;
const placeholder = estruturaisPlaceholder.filter(
  ([nome, marca]) => codigo.includes(`export function ${nome}`) && codigo.includes(marca),
).length;
const estruturais = doFigma + placeholder;
const totalEstruturais = estruturaisFigma.length + estruturaisPlaceholder.length;
console.log(`sets da fundação: ${nomes.length - faltas.length} de ${nomes.length}`);
console.log(
  `${nomes.length - faltas.length} de ${nomes.length} conjuntos + ${estruturais} de ${totalEstruturais} estruturais (${doFigma} do Figma, ${placeholder} placeholder pendente de design)`,
);
if (faltas.length || estruturais !== totalEstruturais) {
  faltas.forEach((nome) => console.error(`sem implementação: ${nome}`));
  if (doFigma !== estruturaisFigma.length) console.error('estrutural do Figma ausente');
  if (placeholder !== estruturaisPlaceholder.length) console.error('placeholder ausente');
  process.exit(1);
}
console.log('barra lateral: componente único Navegação / Barra lateral, não é set');

const etapaArg = process.argv.indexOf('--etapa');
const etapa =
  etapaArg >= 0
    ? process.argv[etapaArg + 1]
    : (process.argv.find((item) => /^F\d+$/.test(item)) ?? '');
if (
  etapa === 'F2' ||
  etapa === 'F3' ||
  etapa === 'F4' ||
  etapa === 'F5' ||
  etapa === 'F6' ||
  etapa === 'F7' ||
  etapa === 'F8' ||
  etapa === 'F9' ||
  etapa === 'F10' ||
  etapa === 'F11' ||
  etapa === 'F12'
) {
  const indice = readFileSync(
    new URL('../../docs/frontend/FIGMA_INDEX.md', import.meta.url),
    'utf8',
  );
  let codigoTelas = '';
  function lerTelas(diretorio) {
    for (const nome of readdirSync(diretorio)) {
      const caminho = join(diretorio, nome);
      if (statSync(caminho).isDirectory()) lerTelas(caminho);
      else if (nome.endsWith('.tsx') || nome.endsWith('.ts'))
        codigoTelas += readFileSync(caminho, 'utf8');
    }
  }
  lerTelas(new URL('../src', import.meta.url).pathname);
  const pendencias = [];
  for (const linha of indice.split('\n')) {
    if (!linha.startsWith('|') || linha.includes('Etapa do front')) continue;
    const colunas = linha.split('|').map((item) => item.trim());
    if (colunas[6] !== etapa && !colunas[6]?.startsWith(`${etapa} `)) continue;
    if (colunas[6]?.includes('n/a')) continue;
    const node = colunas[5]?.match(/node-id=([0-9]+-[0-9]+)/)?.[1];
    if (!node || !codigoTelas.includes(node)) pendencias.push(colunas[1] || linha);
  }
  if (pendencias.length) {
    pendencias.forEach((nome) => console.error(`${etapa} sem implementação nem n/a: ${nome}`));
    process.exit(1);
  }
  console.log(`frames ${etapa}: implementação ou n/a`);
}
