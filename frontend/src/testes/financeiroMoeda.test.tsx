import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { expect, test, vi } from 'vitest';
import { api } from '../api/cliente';
import { ContextoAuth, type Auth } from '../auth/contexto';
import { Faturamentos } from '../paginas/Faturamento';
import { Lancamentos } from '../paginas/Lancamentos';

vi.mock('../api/cliente', () => ({
  api: { GET: vi.fn(), POST: vi.fn(), PUT: vi.fn() },
  normalizarErro: vi.fn(),
  URL_API: 'http://localhost:8080',
}));

const auth: Auth = {
  sessao: {
    token: 'teste',
    nome: 'Financeiro',
    email: 'financeiro@translog.local',
    perfil: 'Financeiro',
    permissoes: ['FATURAMENTO_EMITIR', 'CONTAS_CONSULTAR', 'RELATORIO_FINANCEIRO'],
  },
  carregando: false,
  entrar: vi.fn(),
  sair: vi.fn(),
};

test('faturamento e lançamentos mostram o mesmo texto para o mesmo valor', async () => {
  vi.mocked(api.GET).mockImplementation((caminho: string) => {
    if (caminho.includes('faturamentos')) {
      return {
        data: {
          content: [
            {
              id: 'fatura-1',
              numero: 'FAT-1',
              idCliente: 1,
              codigoViagem: 'VG-1',
              valorTotal: 12.5,
              status: 'PENDENTE',
            },
          ],
          page: { number: 0, totalPages: 1, size: 20, totalElements: 1 },
        },
        response: { ok: true },
      };
    }
    if (caminho.includes('clientes')) {
      return { data: { content: [] }, response: { ok: true } };
    }
    return {
      data: {
        content: [
          {
            id: 1,
            descricao: 'Conta',
            valor: 12.5,
            status: 'PENDENTE',
            dataVencimento: '2026-12-01',
          },
        ],
      },
      response: { ok: true },
    };
  });
  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <ContextoAuth.Provider value={auth}>
      <QueryClientProvider client={cliente}>
        <MemoryRouter>
          <Faturamentos />
          <Lancamentos />
        </MemoryRouter>
      </QueryClientProvider>
    </ContextoAuth.Provider>,
  );
  const moedas = (await screen.findAllByText(/12,50/)).map((item) => {
    const bruto = item.textContent;
    return bruto.replace(/\u00a0/g, ' ').match(/R\$\s*12,50/)?.[0];
  });
  expect(moedas.length).toBeGreaterThanOrEqual(2);
  expect(moedas.every((item) => item === moedas[0])).toBe(true);
});
