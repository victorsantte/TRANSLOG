export const ROTULO_STATUS = {
  PLANEJADA: 'Planejada',
  EM_ROTA: 'Em rota',
  CONCLUIDA: 'Concluída',
  CANCELADA: 'Cancelada',
} as const;

export type StatusViagem = keyof typeof ROTULO_STATUS;

export function rotuloStatus(status: string | undefined): string {
  if (status && status in ROTULO_STATUS) return ROTULO_STATUS[status as StatusViagem];
  return 'Sem status';
}

export function formatarSaida(iso: string | undefined): string {
  if (!iso) return '—';
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone: 'America/Recife',
    dateStyle: 'short',
    timeStyle: 'short',
  }).format(new Date(iso));
}
