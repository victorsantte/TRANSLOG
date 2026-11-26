import { render, screen, within } from '@testing-library/react';
import { expect, test } from 'vitest';
import { CelulaPosicao } from '../paginas/Armazem';

test('posição bloqueada mostra o cadeado e o texto juntos', () => {
  render(<CelulaPosicao codigo="P-09" ocupada codigoLote={null} bloqueada />);
  const celula = screen.getByRole('article');
  expect(within(celula).getByRole('img', { name: 'cadeado' })).toBeInTheDocument();
  expect(within(celula).getByText('Bloqueada')).toBeInTheDocument();
});
