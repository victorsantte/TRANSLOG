import type { ReactNode } from 'react';
import estilos from './icones.module.css';

export const ICONES = [
  'relogio',
  'pacote',
  'caminhao',
  'check',
  'alerta',
  'retorno',
  'x',
  'calendario',
  'checkDuplo',
  'proibido',
  'info',
  'caixa',
  'chave',
  'documento',
  'cadeado',
  'lapis',
  'olho',
  'lixeira',
  'seta',
  'grade',
  'grafico',
  'pessoas',
  'cifrao',
] as const;

export type NomeIcone = (typeof ICONES)[number];

const traco = {
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 1.6,
  strokeLinecap: 'round' as const,
  strokeLinejoin: 'round' as const,
};

export function Icone({ nome }: { nome: NomeIcone }) {
  return (
    <svg className={estilos.icone} viewBox="0 0 16 16" aria-hidden="true">
      {formas[nome]}
    </svg>
  );
}

const formas: Record<NomeIcone, ReactNode> = {
  relogio: <circle {...traco} cx="8" cy="8" r="5.5" />,
  pacote: <rect {...traco} x="3" y="3" width="10" height="10" rx="1" />,
  caminhao: <path {...traco} d="M2 5h7v6H2zM9 7h3l2 2v2h-5z" />,
  check: <path {...traco} d="M3.5 8.5 6.5 11.5 12.5 4.5" />,
  alerta: <path {...traco} d="M8 2.5 14 13.5H2zM8 7v3" />,
  retorno: <path {...traco} d="M4 8a4 4 0 1 0 1.2-2.8M4 3.5V6h2.5" />,
  x: <path {...traco} d="M4 4l8 8M12 4l-8 8" />,
  calendario: <rect {...traco} x="2.5" y="3.5" width="11" height="10" rx="1" />,
  checkDuplo: <path {...traco} d="M2 8.5 4.5 11 9 5M7 11l2 2.5L14 6" />,
  proibido: <circle {...traco} cx="8" cy="8" r="5.5" />,
  info: <circle {...traco} cx="8" cy="8" r="5.5" />,
  caixa: <path {...traco} d="M2 5h12v8H2zM2 5l6-2 6 2" />,
  chave: <path {...traco} d="M10 6a3 3 0 1 0-2.8 4H6v2H4v2H2" />,
  documento: <path {...traco} d="M4 2.5h5l3 3V13.5H4z" />,
  cadeado: <rect {...traco} x="3.5" y="7" width="9" height="6.5" rx="1" />,
  lapis: <path {...traco} d="M10 3.5 12.5 6 6 12.5H3.5V10z" />,
  olho: <path {...traco} d="M2 8s2.5-4 6-4 6 4 6 4-2.5 4-6 4-6-4-6-4z" />,
  lixeira: <path {...traco} d="M3.5 4.5h9M6 4.5V3h4v1.5M5 6.5v5M11 6.5v5M4.5 4.5l.5 8h6l.5-8" />,
  seta: <path {...traco} d="M3 8h10M9 4l4 4-4 4" />,
  grade: <path {...traco} d="M3 3h4v4H3zM9 3h4v4H9zM3 9h4v4H3zM9 9h4v4H9z" />,
  grafico: <path {...traco} d="M3 13V8M8 13V4M13 13V6" />,
  pessoas: <circle {...traco} cx="8" cy="5.5" r="2" />,
  cifrao: (
    <path
      {...traco}
      d="M8 2.5v11M6 5.5c0-1 1-1.5 2-1.5s2 .4 2 1.4-1 1.5-2 1.8-2 .6-2 1.6 1 1.6 2 1.6 2-.5 2-1.5"
    />
  ),
};
