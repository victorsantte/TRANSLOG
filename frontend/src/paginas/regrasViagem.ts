import type { components } from '../api/schema';

export type StatusViagem = NonNullable<components['schemas']['ViagemView']['status']>;

const ESPERADO = {
  iniciada: 'PLANEJADA',
  finalizada: 'EM_ROTA',
  cancelada: 'PLANEJADA',
} as const;

export type AcaoViagem = keyof typeof ESPERADO;

/** Frase de Viagem.exigirStatus. Null quando o status atual permite a ação. */
export function motivoDaAcao(
  acao: AcaoViagem,
  status: StatusViagem,
  codigo: string,
): string | null {
  const esperado = ESPERADO[acao];
  if (status === esperado) return null;
  return `A viagem ${codigo} está ${status} e não pode ser ${acao} (exige ${esperado})`;
}
