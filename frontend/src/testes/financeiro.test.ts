import { describe, expect, it } from 'vitest';
import { erroDoPeriodo, formatarMoeda, somarValores } from '../paginas/financeiro';

describe('financeiro', () => {
  it('soma os valores carregados e formata em real uma vez', () => {
    expect(somarValores([10, undefined, 2.5])).toBe(12.5);
    expect(formatarMoeda(12.5)).toMatch(/12,50/);
  });

  it('recusa período com fim anterior ao início', () => {
    expect(erroDoPeriodo('', '2026-11-01')).toBe('Informe a data inicial.');
    expect(erroDoPeriodo('2026-11-10', '2026-11-01')).toBe('A data final é anterior à inicial.');
    expect(erroDoPeriodo('2026-11-01', '2026-11-10')).toBeNull();
  });
});
