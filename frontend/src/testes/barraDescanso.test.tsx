import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import { api } from '../api/cliente';
import { Jornada } from '../paginas/Motoristas';
import { PlanosDoVeiculo } from '../paginas/Veiculo';
import { estadoDoConsumo, percentualDescanso } from '../paginas/frota';

vi.mock('../api/cliente', () => ({
  api: { GET: vi.fn(), POST: vi.fn() },
  normalizarErro: vi.fn(),
}));

const MINIMO = 11;
const RESTANTE = 3;
const ROTULO = '3 h restantes de 11 h de descanso';

beforeEach(() => {
  vi.mocked(api.GET).mockResolvedValue({
    data: { descansoRestanteHoras: RESTANTE, emDescanso: true },
    response: { ok: true } as Response,
  });
});

test('rótulo, preenchimento e cor da barra de descanso nascem do mesmo número', async () => {
  const percentual = percentualDescanso(RESTANTE, MINIMO);
  expect(percentual).toBeCloseTo((8 / 11) * 100);
  const cor = estadoDoConsumo(percentual ?? 0);

  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={cliente}>
      <Jornada id="motorista-1" podeRegistrar={false} minimo={MINIMO} />
    </QueryClientProvider>,
  );

  expect(await screen.findByText(ROTULO)).toBeInTheDocument();
  const barra = screen.getByRole('meter', { name: ROTULO });
  expect(Number(barra.getAttribute('aria-valuenow'))).toBeCloseTo(percentual ?? 0);
  const preenchimento = barra.querySelector('[data-testid="preenchimento"]');
  expect(preenchimento).toHaveStyle({ width: `${percentual}%` });
  expect(cor).toBe('Verde');
  expect(preenchimento?.className).toContain(cor);
  expect(preenchimento?.className).not.toMatch(/Amarelo|Vermelho/);
});

test('km, prazo, direção e jornada ficam indisponíveis sem o limite', async () => {
  vi.mocked(api.GET).mockImplementation((caminho: string) => {
    if (caminho.includes('planos')) {
      return {
        data: [{ id: 1, descricao: 'Sem números', criterio: 'KM', status: 'EM_DIA' }],
        response: { ok: true } as Response,
      };
    }
    return { data: {}, response: { ok: true } as Response };
  });
  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={cliente}>
      <Jornada id="motorista-1" podeRegistrar={false} />
      <PlanosDoVeiculo id="veiculo-1" kmAtual={0} podeCriar={false} />
    </QueryClientProvider>,
  );
  expect(await screen.findByText('Limite de direção indisponível.')).toBeInTheDocument();
  expect(screen.getByText('Limite de jornada indisponível.')).toBeInTheDocument();
  expect(screen.getByText('Mínimo de descanso indisponível.')).toBeInTheDocument();
  expect(screen.getByText('Intervalo de km indisponível.')).toBeInTheDocument();
  expect(screen.getByText('Prazo indisponível.')).toBeInTheDocument();
});
