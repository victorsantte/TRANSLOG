import { expect, test } from 'vitest';
import { lerSedes, referenciaGps } from '../paginas/referenciaGps';
import csv from '../paginas/sedes.csv?raw';
const sedes = lerSedes(csv);
test('referência da viagem em Recife', () => {
  expect(referenciaGps(-8.057214, -34.87106, sedes)?.nome).toBe('Recife – PE');
});
test('identifica João Pessoa', () =>
  expect(referenciaGps(-7.12, -34.86, sedes)?.nome).toBe('João Pessoa – PB'));
test('não inventa referência distante', () => expect(referenciaGps(0, 0, sedes)).toBeNull());
