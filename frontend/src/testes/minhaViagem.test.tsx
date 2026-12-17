import { render, screen } from '@testing-library/react';
import { MinhaViagemPainel } from '../paginas/MinhaViagemPainel';

const entrega = {
  pedidoId: 'pedido-1',
  numero: 'PED-1',
  destinatario: 'Destinatário Demo',
  endereco: 'Rua Destino Demo, 100',
  pendente: true,
};

function viagem(status: string) {
  return render(
    <MinhaViagemPainel
      modelo={{
        tipo: 'viagem',
        codigo: 'VG-1',
        status,
        entregas: [entrega],
        trilha: { tipo: 'ok', posicoes: [] },
        onConfirmar: () => undefined,
        onProblema: () => Promise.resolve(1),
        onFotoProblema: () => Promise.resolve(),
      }}
    />,
  );
}

test('os quatro status da viagem aparecem e só em rota libera a ação', () => {
  for (const status of ['PLANEJADA', 'EM_ROTA', 'CONCLUIDA', 'CANCELADA']) {
    const { unmount } = viagem(status);
    expect(screen.queryByRole('button', { name: 'Iniciar viagem' })).not.toBeInTheDocument();
    const confirmar = screen.getByRole('button', { name: 'Confirmar entrega' });
    const problema = screen.getByRole('button', { name: 'Registrar problema' });
    if (status === 'EM_ROTA') {
      expect(confirmar).toBeEnabled();
      expect(problema).toBeEnabled();
    } else {
      expect(confirmar).toBeDisabled();
      expect(problema).toBeDisabled();
    }
    unmount();
  }
});

test('planejada, concluída e cancelada deixam as ações desabilitadas com o motivo visível', () => {
  const motivos = {
    PLANEJADA:
      'Aguarde a equipe operacional iniciar a viagem. Depois, você poderá compartilhar sua localização e confirmar entregas.',
    CONCLUIDA: 'A viagem já foi concluída.',
    CANCELADA: 'A viagem foi cancelada.',
  };
  for (const [status, motivo] of Object.entries(motivos)) {
    const { unmount } = viagem(status);
    expect(screen.queryByRole('button', { name: 'Iniciar viagem' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar entrega' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Registrar problema' })).toBeDisabled();
    expect(screen.getByText(motivo)).toBeInTheDocument();
    expect(screen.queryByText(/VIAGEM_GERENCIAR|POST/)).not.toBeInTheDocument();
    unmount();
  }
});

test('sem viagem e sem rede têm tela própria', () => {
  const { unmount } = render(<MinhaViagemPainel modelo={{ tipo: 'vazia' }} />);
  expect(screen.getByRole('heading', { name: 'Nenhuma viagem' })).toBeInTheDocument();
  unmount();
  render(<MinhaViagemPainel modelo={{ tipo: 'rede', onTentar: () => undefined }} />);
  expect(screen.getByRole('heading', { name: 'Sem conexão' })).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Tentar de novo' })).toBeEnabled();
});
