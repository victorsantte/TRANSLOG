import estilos from './Skeleton.module.css';

const LINHA = {
  H1: estilos.h1,
  H2: estilos.h2,
  H3: estilos.h3,
  Corpo: estilos.corpo,
  'Corpo mobile': estilos.corpoMobile,
  Rótulo: estilos.rotulo,
  Código: estilos.codigo,
  KPI: estilos.kpi,
  Botão: estilos.botao,
  Motorista: estilos.motorista,
} as const;

export type EstiloLinha = keyof typeof LINHA;

// divergência: sem fonte no Figma, ver DIVERGENCIAS_FIGMA.md
export function Skeleton({
  tamanho,
  estilo = 'Corpo',
}: {
  tamanho: 'linha' | 'card' | 'linhaTabela';
  estilo?: EstiloLinha;
}) {
  const classe =
    tamanho === 'linha'
      ? `${estilos.base} ${LINHA[estilo]}`
      : `${estilos.base} ${estilos[tamanho]}`;
  return <span className={classe} aria-hidden="true" />;
}
