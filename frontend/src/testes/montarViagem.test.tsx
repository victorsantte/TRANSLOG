import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { api } from '../api/cliente';
import estilos from '../componentes/Pecas.module.css';
import { MontarViagem } from '../paginas/Viagem';
import { TEXTO_EXCEDIDO, TEXTO_INCOMPATIVEL, TEXTO_PERTO } from '../paginas/regrasMontagem';

vi.mock('../api/cliente', () => ({
  api: { GET: vi.fn(), POST: vi.fn() },
  normalizarErro: vi.fn(),
  URL_API: 'http://localhost:8080',
}));

type Pedido = {
  id: string;
  numeroPedido: string;
  tipoCarga: 'SECA' | 'PERIGOSA';
  pesoTotalKg: number;
  volumeTotalM3: number;
  idCd: number;
};

function responder(pedidos: Pedido[], kg: number) {
  vi.mocked(api.GET).mockImplementation((caminho: string) => {
    const rota = caminho;
    if (rota.includes('pedidos')) {
      return Promise.resolve({ data: { content: pedidos }, response: { ok: true, status: 200 } });
    }
    if (rota.includes('veiculos/aptos')) {
      return Promise.resolve({
        data: [{ id: 'v1', placa: 'TLG1000' }],
        response: { ok: true, status: 200 },
      });
    }
    if (rota.includes('motoristas')) {
      return Promise.resolve({
        data: [{ id: 'm1', nome: 'Motorista Teste' }],
        response: { ok: true, status: 200 },
      });
    }
    return Promise.resolve({
      data: { id: 'v1', capacidadeMaxKg: kg, capacidadeMaxM3: 10 },
      response: { ok: true, status: 200 },
    });
  });
}

function tela() {
  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={cliente}>
      <MemoryRouter>
        <MontarViagem />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

async function escolherVeiculo() {
  fireEvent.change(await screen.findByRole('combobox', { name: 'Veículo' }), {
    target: { value: 'v1' },
  });
  fireEvent.change(screen.getByRole('combobox', { name: 'Motorista' }), {
    target: { value: 'm1' },
  });
  fireEvent.change(screen.getByLabelText('Saída prevista'), {
    target: { value: '2026-12-20T12:00' },
  });
}

beforeEach(() => {
  vi.mocked(api.GET).mockReset();
});

test('perto do limite mantém Criar viagem habilitado', async () => {
  responder(
    [
      {
        id: 'p80',
        numeroPedido: 'P80',
        tipoCarga: 'SECA',
        pesoTotalKg: 800,
        volumeTotalM3: 0,
        idCd: 1,
      },
    ],
    1000,
  );
  tela();
  fireEvent.click(await screen.findByRole('checkbox', { name: 'P80' }));
  await escolherVeiculo();
  expect(await screen.findByText('Perto do limite')).toBeInTheDocument();
  const faixa = screen.getByText(TEXTO_PERTO);
  expect(faixa).toHaveClass(estilos['Atenção']);
  expect(faixa).not.toHaveClass(estilos['Crítico']);
  expect(screen.queryByText(TEXTO_EXCEDIDO)).not.toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Criar viagem' })).toBeEnabled();
});

test('excedido mostra a faixa e desabilita Criar viagem', async () => {
  responder(
    [
      {
        id: 'p110',
        numeroPedido: 'P110',
        tipoCarga: 'SECA',
        pesoTotalKg: 1100,
        volumeTotalM3: 0,
        idCd: 1,
      },
    ],
    1000,
  );
  tela();
  fireEvent.click(await screen.findByRole('checkbox', { name: 'P110' }));
  await escolherVeiculo();
  expect(await screen.findByText('Excedido')).toBeInTheDocument();
  expect(screen.getByText(TEXTO_EXCEDIDO)).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Criar viagem' })).toBeDisabled();
});

test('incompatibilidade usa o tipo da carga e desabilita Criar viagem', async () => {
  responder(
    [
      {
        id: 'seca',
        numeroPedido: 'Seca',
        tipoCarga: 'SECA',
        pesoTotalKg: 100,
        volumeTotalM3: 0,
        idCd: 1,
      },
      {
        id: 'perigosa',
        numeroPedido: 'Perigosa',
        tipoCarga: 'PERIGOSA',
        pesoTotalKg: 100,
        volumeTotalM3: 0,
        idCd: 1,
      },
    ],
    10000,
  );
  tela();
  fireEvent.click(await screen.findByRole('checkbox', { name: 'Seca' }));
  fireEvent.click(screen.getByRole('checkbox', { name: 'Perigosa' }));
  await escolherVeiculo();
  expect(await screen.findByText('Incompatibilidade')).toBeInTheDocument();
  expect(screen.getByText(TEXTO_INCOMPATIVEL)).toBeInTheDocument();
  expect(screen.queryByText(TEXTO_EXCEDIDO)).not.toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Criar viagem' })).toBeDisabled();
});
