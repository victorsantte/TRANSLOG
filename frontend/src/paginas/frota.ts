export type EstadoBarra = 'Verde' | 'Amarelo' | 'Vermelho';

export function estadoDoConsumo(percentual: number): EstadoBarra {
  if (percentual >= 100) return 'Vermelho';
  if (percentual >= 80) return 'Amarelo';
  return 'Verde';
}

export function percentualConsumo(atual: number, limite: number): number | null {
  if (!(limite > 0)) return null;
  return (atual / limite) * 100;
}

/** Descanso cumpre um mínimo: o restante diminui e a barra enche. */
export function percentualDescanso(restante: number, minimo: number): number | null {
  if (!(minimo > 0)) return null;
  const cumprido = Math.min(minimo, Math.max(0, minimo - restante));
  return (cumprido / minimo) * 100;
}

export function percentualIntervalo(atual: number, inicio: number, fim: number): number | null {
  const intervalo = fim - inicio;
  if (!(intervalo > 0)) return null;
  return ((atual - inicio) / intervalo) * 100;
}

export function percentualPeriodo(inicio: string, fim: string, hoje: Date): number | null {
  const de = Date.parse(`${inicio}T00:00:00-03:00`);
  const ate = Date.parse(`${fim}T00:00:00-03:00`);
  if (!(ate > de)) return null;
  return ((hoje.getTime() - de) / (ate - de)) * 100;
}

export function faixasDeMotivos(
  motivos: string[],
): { texto: string; nivel: 'Crítico' | 'Atenção' }[] {
  let vermelhos = 0;
  return motivos.map((texto) => {
    if (/crítico/i.test(texto) && vermelhos < 2) {
      vermelhos += 1;
      return { texto, nivel: 'Crítico' };
    }
    return { texto, nivel: 'Atenção' };
  });
}
