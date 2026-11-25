import createClient from 'openapi-fetch';
import type { paths } from './schema';
import { correlationDe, lembrarCorpo, normalizarErro } from './erros';
import { limparToken, lerToken } from './sessao';
import { diagnosticoLigado, registrarHttp } from '../diagnostico/eventos';

export const URL_API = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';

export const api = createClient<paths>({ baseUrl: URL_API });

api.use({
  onRequest({ request }) {
    const token = lerToken();
    if (token) request.headers.set('Authorization', `Bearer ${token}`);
    return request;
  },
  async onResponse({ request, response }) {
    if (response.status === 401 && !request.url.includes('/api/v1/auth/login')) {
      limparToken();
      window.dispatchEvent(new Event('translog:sair'));
    }
    if (response.status >= 400) {
      const corpo = await response.clone().text();
      lembrarCorpo(response, corpo);
      if (diagnosticoLigado()) {
        registrarHttp({
          metodo: request.method,
          url: request.url,
          status: response.status,
          corpo,
          correlationId: correlationDe(response),
        });
      }
    }
    return response;
  },
  onError({ request, error }) {
    if (diagnosticoLigado()) {
      const mensagem = error instanceof Error ? error.message : 'falha de rede';
      registrarHttp({
        metodo: request.method,
        url: request.url,
        status: 0,
        corpo: `falha de rede: ${mensagem}`,
        correlationId: null,
      });
    }
  },
});

export { normalizarErro };
export type { ErroApi } from './erros';
