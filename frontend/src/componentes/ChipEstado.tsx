import type { ReactNode } from 'react';
import { definirChip, type TomChip } from './chips';
import { Icone, type NomeIcone } from './icones';
import estilos from './ChipEstado.module.css';

function exigirIconeETexto(icone: ReactNode, texto: string): void {
  if (!icone || texto.trim() === '') {
    throw new Error('Chip de estado exige ícone e texto');
  }
}

export function Chip({ texto, icone, tom }: { texto: string; icone: ReactNode; tom: TomChip }) {
  exigirIconeETexto(icone, texto);
  return (
    <span className={`${estilos.chip} ${estilos[tom]}`}>
      <span className={estilos.icone}>{icone}</span>
      <span>{texto}</span>
    </span>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-547
export function ChipEstado({ dominio, estado }: { dominio: string; estado: string }) {
  const definicao = definirChip(dominio, estado);
  return (
    <Chip texto={definicao.texto} tom={definicao.tom} icone={<Icone nome={definicao.icone} />} />
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1261
export function ChipStatus({
  estado,
}: {
  estado: 'Em rota' | 'Entregue' | 'Aguardando' | 'Avariado';
}) {
  const mapa: Record<typeof estado, { icone: NomeIcone; tom: TomChip }> = {
    'Em rota': { icone: 'caminhao', tom: 'info' },
    Entregue: { icone: 'check', tom: 'sucesso' },
    Aguardando: { icone: 'relogio', tom: 'neutro' },
    Avariado: { icone: 'alerta', tom: 'critico' },
  };
  const item = mapa[estado];
  return <Chip texto={estado.toUpperCase()} tom={item.tom} icone={<Icone nome={item.icone} />} />;
}
