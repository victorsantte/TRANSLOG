export function serializarConsulta(query: unknown): string {
  const bruto = query as { pageable?: { page?: number; size?: number; sort?: string[] } } & Record<
    string,
    unknown
  >;
  const params = new URLSearchParams();
  const pageable = bruto.pageable ?? {};
  params.set('page', String(pageable.page ?? 0));
  params.set('size', String(pageable.size ?? 20));
  for (const item of pageable.sort ?? []) params.append('sort', item);
  for (const [chave, valor] of Object.entries(bruto)) {
    if (chave === 'pageable' || valor == null || valor === '') continue;
    if (typeof valor === 'string' || typeof valor === 'number') params.set(chave, String(valor));
  }
  return params.toString();
}
