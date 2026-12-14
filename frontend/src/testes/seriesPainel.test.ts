import { describe, it, expect } from 'vitest';
import { historico, variacao, percentual, type Painel } from '../paginas/seriesPainel';
const painel: Painel = {
  atualizado: '2026-01-05T01:00:00Z',
  inicio: '2025-12-06',
  financeiro: false,
  viagens: [],
  frota: { total: 0, livres: 0, rodando: 0 },
  entregas: { total: 0, pontuais: 0, anteriores: 0, pontuaisantes: 0 },
  riscos: [],
  alertas: [],
};
describe('Indicadores do painel', () => {
  it('distingue ausência de base e zero', () => {
    expect(percentual(0, 0)).toBe('—');
    expect(percentual(0, 3)).toBe('0%');
    expect(variacao(painel.entregas)).toBeNull();
  });
  it('compara OTIF em pontos percentuais', () => {
    expect(variacao({ total: 5, pontuais: 4, anteriores: 4, pontuaisantes: 3 })).toBe(5);
  });
  it('usa semanas de Recife mesmo na virada de ano e de dia UTC', () => {
    const h = historico({
      ...painel,
      semanas: [{ semana: '2025-12-29', recebidos: 5, entregues: 3 }],
    });
    expect(h.rotulos.at(-1)).toBe('29/12');
    expect(h.linhas[0].valores).toEqual([0, 0, 0, 0, 0, 0, 0, 5]);
    expect(h.linhas[1].valores.at(-1)).toBe(3);
  });
  it('preserva perdas e preenche meses vazios sem misturar simulação', () => {
    const p = {
      ...painel,
      financeiro: true,
      margens: [{ mes: '2025-12', rota: 'A → B', margem: -30 }],
    };
    expect(historico(p, true).linhas).not.toEqual(historico(p).linhas);
    expect(historico(p).linhas[0].valores).toEqual([0, 0, 0, 0, -30, 0]);
    expect(historico({ ...p, financeiro: false }).linhas.map((l) => l.nome)).toEqual([
      'Recebidos',
      'Entregues',
    ]);
  });
});
