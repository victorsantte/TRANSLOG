import { describe, expect, it } from 'vitest';
import {
  estadoDoConsumo,
  faixasDeMotivos,
  percentualConsumo,
  percentualDescanso,
  percentualIntervalo,
  percentualPeriodo,
} from '../paginas/frota';

describe('barras da frota', () => {
  it('fica amarela em 80% e vermelha em 100%', () => {
    expect(estadoDoConsumo(79)).toBe('Verde');
    expect(estadoDoConsumo(80)).toBe('Amarelo');
    expect(estadoDoConsumo(100)).toBe('Vermelho');
  });

  it('enche o descanso conforme o restante cai', () => {
    expect(percentualDescanso(8, 8)).toBe(0);
    expect(percentualDescanso(0, 8)).toBe(100);
  });

  it('as quatro barras cobrem verde, amarelo e vermelho e ficam sem número quando falta o limite', () => {
    const faixas = [
      [
        'km',
        percentualIntervalo(50, 0, 100),
        percentualIntervalo(80, 0, 100),
        percentualIntervalo(100, 0, 100),
        percentualIntervalo(10, 0, 0),
      ],
      [
        'prazo',
        percentualPeriodo('2026-01-01', '2026-01-11', new Date('2026-01-06T12:00:00-03:00')),
        percentualPeriodo('2026-01-01', '2026-01-11', new Date('2026-01-09T12:00:00-03:00')),
        percentualPeriodo('2026-01-01', '2026-01-11', new Date('2026-01-11T12:00:00-03:00')),
        percentualPeriodo('2026-01-01', '2026-01-01', new Date('2026-01-06T12:00:00-03:00')),
      ],
      [
        'direção',
        percentualConsumo(5, 10),
        percentualConsumo(8, 10),
        percentualConsumo(10, 10),
        percentualConsumo(5, 0),
      ],
      [
        'jornada',
        percentualConsumo(4, 8),
        percentualConsumo(8, 10),
        percentualConsumo(12, 10),
        percentualConsumo(4, 0),
      ],
    ] as const;
    for (const [, verde, amarelo, vermelho, ausente] of faixas) {
      expect(verde).not.toBeNull();
      expect(amarelo).not.toBeNull();
      expect(vermelho).not.toBeNull();
      expect(estadoDoConsumo(verde ?? 0)).toBe('Verde');
      expect(estadoDoConsumo(amarelo ?? 0)).toBe('Amarelo');
      expect(estadoDoConsumo(vermelho ?? 0)).toBe('Vermelho');
      expect(ausente).toBeNull();
    }
    expect(estadoDoConsumo(percentualDescanso(8, 11) ?? 0)).toBe('Verde');
    expect(estadoDoConsumo(percentualDescanso(2, 10) ?? 0)).toBe('Amarelo');
    expect(estadoDoConsumo(percentualDescanso(0, 8) ?? 0)).toBe('Vermelho');
    expect(percentualDescanso(3, 0)).toBeNull();
  });

  it('pinta no máximo dois motivos críticos', () => {
    const faixas = faixasDeMotivos([
      'Defeito crítico registrado',
      'Outro crítico',
      'Terceiro crítico',
      'Licenciamento vencido',
    ]);
    expect(faixas.filter((item) => item.nivel === 'Crítico')).toHaveLength(2);
    expect(faixas[2]?.nivel).toBe('Atenção');
  });
});
