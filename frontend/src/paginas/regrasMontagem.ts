export const LIMIAR_PERTO = 80;

export const TEXTO_PERTO =
  'A carga passou de 80% da capacidade do veículo. A criação da viagem continua liberada.';

export const TEXTO_EXCEDIDO =
  'A carga ultrapassa a capacidade do veículo. Remova pedidos ou troque o veículo.';

export const TEXTO_INCOMPATIVEL =
  'Apenas cargas compatíveis em tipo, peso, destino e janela podem seguir na mesma viagem.';

type TipoCarga = 'SECA' | 'REFRIGERADA' | 'PERIGOSA';

export type CargaMontagem = {
  tipo?: TipoCarga;
  pesoKg?: number;
  volumeM3?: number;
};

export type EstadoMontagem = 'nenhum' | 'perto' | 'excedido' | 'incompativel';

/** Perto e excedido saem do maior percentual entre peso e volume. Incompatível sai do tipoCarga. */
export function estadoDaMontagem(
  cargas: CargaMontagem[],
  capacidade: { kg?: number; m3?: number } | null,
): EstadoMontagem {
  if (cargas.length === 0) return 'nenhum';
  const tipos = cargas.map((carga) => carga.tipo).filter((tipo) => tipo != null);
  const temPerigosa = tipos.includes('PERIGOSA');
  const temOutro = tipos.some((tipo) => tipo !== 'PERIGOSA');
  if (temPerigosa && temOutro) return 'incompativel';
  const kg = capacidade?.kg;
  if (kg == null || !(kg > 0)) return 'nenhum';
  const peso = cargas.reduce((soma, carga) => soma + (carga.pesoKg ?? 0), 0);
  const volume = cargas.reduce((soma, carga) => soma + (carga.volumeM3 ?? 0), 0);
  const porPeso = (peso / kg) * 100;
  const m3 = capacidade?.m3;
  const porVolume = m3 != null && m3 > 0 ? (volume / m3) * 100 : 0;
  const percentual = Math.max(porPeso, porVolume);
  if (percentual > 100) return 'excedido';
  if (percentual >= LIMIAR_PERTO) return 'perto';
  return 'nenhum';
}
