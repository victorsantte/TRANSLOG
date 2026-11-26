import { expect, test } from 'vitest';
import { outrasPendentes } from '../paginas/regrasEntrega';

test('a última entrega é a que não deixa outra pendente', () => {
  const entregas = [
    { pedidoId: 'a', pendente: true },
    { pedidoId: 'b', pendente: true },
  ];
  expect(outrasPendentes(entregas, 'a')).toBe(1);
  expect(outrasPendentes([{ pedidoId: 'a', pendente: false }], 'a')).toBe(0);
});
