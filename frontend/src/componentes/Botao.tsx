import type { ButtonHTMLAttributes, ReactNode } from 'react';
import { Link } from 'react-router';
import { avisarSemAcao } from './acao';
import estilos from './Botao.module.css';

type Tipo = 'Primário' | 'Secundário' | 'Perigo' | 'Fantasma';
type Tamanho = 'M' | 'G';

const tipoClasse: Record<Tipo, string> = {
  Primário: estilos.primario,
  Secundário: estilos.secundario,
  Perigo: estilos.perigo,
  Fantasma: estilos.fantasma,
};

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-897
export function Botao({
  acao,
  tipo = 'Primário',
  tamanho = 'M',
  icone,
  children,
  ...resto
}: ButtonHTMLAttributes<HTMLButtonElement> & {
  acao?: string;
  tipo?: Tipo;
  tamanho?: Tamanho;
  icone?: ReactNode;
}) {
  avisarSemAcao('Botão', acao);
  return (
    <button
      type="button"
      data-acao={acao}
      className={`${estilos.botao} ${tipoClasse[tipo]} ${tamanho === 'G' ? estilos.grande : ''}`}
      {...resto}
    >
      {icone}
      {children}
    </button>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1093
export function BotaoIcone({
  acao,
  tipo = 'Primário',
  tamanho = 'M',
  rotulo,
  children,
  ...resto
}: ButtonHTMLAttributes<HTMLButtonElement> & {
  acao?: string;
  tipo?: Tipo;
  tamanho?: Tamanho;
  rotulo: string;
}) {
  avisarSemAcao('Botão ícone', acao);
  return (
    <button
      type="button"
      aria-label={rotulo}
      data-acao={acao}
      className={`${estilos.icone} ${tipoClasse[tipo]} ${tamanho === 'G' ? estilos.grande : ''}`}
      {...resto}
    >
      {children}
    </button>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2572
export function BotaoSimples({
  acao,
  tipo = 'Primário',
  children,
  ...resto
}: ButtonHTMLAttributes<HTMLButtonElement> & { acao?: string; tipo?: 'Primário' | 'Secundário' }) {
  return (
    <Botao acao={acao} tipo={tipo} {...resto}>
      {children}
    </Botao>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1254
export function BotaoSobreposicao({
  acao,
  tipo = 'Primário',
  children,
  ...resto
}: ButtonHTMLAttributes<HTMLButtonElement> & {
  acao?: string;
  tipo?: 'Primário' | 'Secundário' | 'Perigo';
}) {
  return (
    <Botao acao={acao} tipo={tipo} {...resto}>
      {children}
    </Botao>
  );
}

export function LinkAcao({
  acao,
  to,
  children,
}: {
  acao?: string;
  to: string;
  children: ReactNode;
}) {
  avisarSemAcao('Link', acao);
  return (
    <Link to={to} data-acao={acao} className={estilos.link}>
      {children}
    </Link>
  );
}
