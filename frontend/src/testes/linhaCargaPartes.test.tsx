import { render, screen } from '@testing-library/react';
import { LinhaCargaPartes } from '../paginas/LinhaCargaPartes';
import estilos from '../paginas/LinhaCargaPartes.module.css';
import css from '../paginas/LinhaCargaPartes.module.css?raw';

const PEDIDO = 'PT-20261128-5EDEE9';

test('três frases de carga e partes ativam a lista com scroll', () => {
  render(
    <LinhaCargaPartes
      frases={[
        `Pedido ${PEDIDO}: peso não informado`,
        `Pedido ${PEDIDO}: valor da mercadoria não informado`,
        `Pedido ${PEDIDO}: REMETENTE sem documento`,
      ]}
    />,
  );
  const lista = screen.getByRole('list', { name: 'Carga e partes do pedido' });
  expect(lista).toHaveClass(estilos.lista);
  expect(lista.children).toHaveLength(3);
  expect(css).toMatch(/max-height:\s*48px/);
  expect(css).toMatch(/overflow-y:\s*auto/);
  expect(screen.queryByText('Carga e partes do pedido conferidas')).not.toBeInTheDocument();
});

test('frase fora dos seis padrões usa o ícone de alerta', () => {
  render(<LinhaCargaPartes frases={['Bloqueante novo do backend']} />);
  expect(screen.getByText('Bloqueante novo do backend')).toBeInTheDocument();
  expect(document.querySelector('[data-icone="alerta"]')).toBeInTheDocument();
  expect(document.querySelector('[data-icone="pacote"]')).not.toBeInTheDocument();
});

test('sem bloqueio de carga ou partes a linha fica conferida e sem lista', () => {
  render(
    <LinhaCargaPartes
      frases={[
        'CIOT não registrado',
        'Vale-pedágio não registrado',
        'Veículo sem placa informada',
        'Motorista sem nome informado',
      ]}
    />,
  );
  expect(screen.getByText('Carga e partes do pedido conferidas')).toBeInTheDocument();
  expect(screen.queryByRole('list', { name: 'Carga e partes do pedido' })).not.toBeInTheDocument();
});
