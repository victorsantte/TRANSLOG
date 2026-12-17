import { URL_API, normalizarErro } from '../api/cliente';
import { lerToken, limparToken } from '../api/sessao';
import type { components } from '../api/schema';
export type Dados<K extends keyof components['schemas']> = components['schemas'][K];
export async function executar<T = unknown>(
  rota: string,
  method = 'GET',
  body?: unknown,
): Promise<T> {
  const token = lerToken();
  if (!token) throw Error('Entre novamente.');
  const resposta = await fetch(URL_API + '/api/v1/' + rota, {
    method,
    headers: {
      Authorization: 'Bearer ' + token,
      ...(body ? { 'Content-Type': 'application/json' } : {}),
    },
    body: JSON.stringify(body),
  });
  if (resposta.status === 401 && lerToken() === token) {
    limparToken();
    window.dispatchEvent(new Event('translog:sair'));
  }
  if (!resposta.ok) throw await normalizarErro(resposta);
  const texto = await resposta.text();
  return texto ? JSON.parse(texto) : undefined;
}
export async function paginas<T>(rota: string) {
  const lista: T[] = [];
  const token = lerToken();
  for (let i = 0; ; i++) {
    if (token !== lerToken()) throw Error('A sessão mudou.');
    const r = await executar<
      { content: T[]; page?: { totalPages: number }; totalPages?: number } | T[]
    >(rota + (rota.includes('?') ? '&' : '?') + 'size=100&page=' + i);
    if (Array.isArray(r)) return r;
    lista.push(...r.content);
    if (i + 1 >= (r.page?.totalPages ?? r.totalPages ?? 1) || !r.content.length) return lista;
  }
}
