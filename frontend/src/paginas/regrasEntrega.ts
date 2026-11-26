export function outrasPendentes(
  entregas: Array<{ pedidoId?: string; pendente?: boolean }>,
  pedidoId: string,
): number {
  return entregas.filter((entrega) => entrega.pendente && entrega.pedidoId !== pedidoId).length;
}
