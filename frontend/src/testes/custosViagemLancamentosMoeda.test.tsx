import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { expect, test, vi } from 'vitest';
import { api } from '../api/cliente';
import { ContextoAuth, type Auth } from '../auth/contexto';
import { Lancamentos } from '../paginas/Lancamentos';
import { CustosViagem } from '../paginas/Viagem';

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

test('custos da viagem e lançamentos mostram o mesmo texto para o mesmo valor', async () => {
  vi.mocked(api.GET).mockImplementation((caminho: string) => {
    if (caminho.includes('custos')) {
      return {
        data: {
          custos: [{ id: 1, descricao: 'Pedágio', valorEstimado: 12.5, valorRealizado: 12.5 }],
          totalEstimado: 12.5,
          totalRealizado: 12.5,
        },
        response: { ok: true, status: 200 },
      };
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
      response: { ok: true, status: 200 },
    };
  });
  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <ContextoAuth.Provider value={auth}>
      <QueryClientProvider client={cliente}>
        <MemoryRouter initialEntries={['/viagens/v1/custos']}>
          <Routes>
            <Route path="/viagens/:id/custos" element={<CustosViagem />} />
          </Routes>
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
  expect(new Set(moedas).size).toBe(1);
  expect(moedas[0]).toMatch(/R\$\s*12,50/);
});
