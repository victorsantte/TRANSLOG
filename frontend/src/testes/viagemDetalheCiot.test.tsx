import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { expect, test, vi } from 'vitest';
import { api } from '../api/cliente';
import { ContextoAuth, type Auth } from '../auth/contexto';
import { ViagemDetalhe } from '../paginas/Viagem';

vi.mock('../api/cliente', () => ({
  api: { GET: vi.fn(), POST: vi.fn(), PUT: vi.fn() },
  normalizarErro: vi.fn(),
  URL_API: 'http://localhost:8080',
}));

const auth: Auth = {
  sessao: {
    token: 'teste',
    nome: 'Diretoria',
    email: 'diretoria@translog.local',
    perfil: 'Diretoria',
    permissoes: ['FISCAL_GERENCIAR'],
  },
  carregando: false,
  entrar: vi.fn(),
  sair: vi.fn(),
};

test('o detalhe da viagem mostra o atalho de CIOT e vale-pedágio para a Diretoria', async () => {
  vi.mocked(api.GET).mockImplementation(() =>
    Promise.resolve({
      data: {
        id: 'v1',
        codigoViagem: 'VG-1',
        status: 'PLANEJADA',
        veiculo: { placa: 'TLG1000' },
        motorista: { nome: 'Motorista Teste' },
        dataSaidaPrevista: '2026-12-01T10:00:00Z',
        dataInicioReal: null,
        dataFimReal: null,
        paradas: [],
      },
      response: { ok: true, status: 200 },
    }),
  );

  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <ContextoAuth.Provider value={auth}>
      <QueryClientProvider client={cliente}>
        <MemoryRouter initialEntries={['/viagens/v1']}>
          <Routes>
            <Route path="/viagens/:id" element={<ViagemDetalhe />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>
    </ContextoAuth.Provider>,
  );

  expect(await screen.findByText('Abrir CIOT e vale-pedágio')).toBeInTheDocument();
});
