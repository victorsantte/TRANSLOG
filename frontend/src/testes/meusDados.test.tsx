import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { expect, test, vi } from 'vitest';
import { api } from '../api/cliente';
import { MeusDados } from '../paginas/Motoristas';

vi.mock('../api/cliente', () => ({
  api: { GET: vi.fn() },
  normalizarErro: vi.fn(),
  URL_API: 'http://localhost:8080',
}));

test('meus dados mostra cpf mascarado, vínculo e status do motorista', async () => {
  vi.mocked(api.GET).mockResolvedValue({
    data: {
      nome: 'Motorista E2E Entrega',
      cpf: '71234567857',
      tipoVinculo: 'PROPRIO',
      status: 'APTO',
    },
    response: { ok: true, status: 200 },
  });
  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={cliente}>
      <MeusDados />
    </QueryClientProvider>,
  );
  expect(await screen.findByText('CPF 712.***.***-57 · Vínculo próprio')).toBeInTheDocument();
  expect(screen.getByText('Apto')).toBeInTheDocument();
  expect(screen.queryByText('71234567857')).not.toBeInTheDocument();
});
