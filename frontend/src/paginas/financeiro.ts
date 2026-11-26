import { formatarMoeda } from './comercial';

export { formatarMoeda };

export const ROTULO_FATURA = {
  PENDENTE: 'Pendente',
  EMITIDO: 'Registrado',
  CANCELADO: 'Cancelado',
} as const;

export const ROTULO_LANCAMENTO = {
  PENDENTE: 'Pendente',
  PAGO: 'Pago',
  RECEBIDO: 'Recebido',
  ATRASADO: 'Atrasado',
} as const;

/** Soma os valores já carregados. A formatação em real fica em formatarMoeda. */
export function somarValores(valores: Array<number | undefined>): number {
  return valores.reduce<number>((total, valor) => total + (valor ?? 0), 0);
}

export function erroDoPeriodo(de: string, ate: string): string | null {
  if (!de) return 'Informe a data inicial.';
  if (ate && ate < de) return 'A data final é anterior à inicial.';
  return null;
}
