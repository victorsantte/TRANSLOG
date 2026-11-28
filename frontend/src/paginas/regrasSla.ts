import type { components } from '../api/schema';
import type { NomeIcone } from '../componentes/icones';
import type { TomChip } from '../componentes/chips';

export type SlaView = components['schemas']['SlaView'];
export type EventoView = components['schemas']['EventoView'];
export type OcorrenciaView = components['schemas']['OcorrenciaView'];
export type ComprovanteView = components['schemas']['ComprovanteView'];

export const ROTULOS_SLA = {
  NO_PRAZO: 'No prazo',
  EM_RISCO: 'Em risco',
  VIOLADO: 'Violado',
  CONCLUIDO: 'Concluído',
} as const;

export type StatusSla = keyof typeof ROTULOS_SLA;

const ROTULO_STATUS: Record<string, string> = {
  NOVO: 'Registrado',
  CONSOLIDADO: 'Consolidado',
  EM_ROTA: 'Em rota',
  ENTREGUE: 'Entrega concluída',
  AVARIADO: 'Avaria',
  DEVOLVIDO: 'Devolução',
};

const TOM_ROTULO: Record<string, TomChip> = {
  Registrado: 'neutro',
  Consolidado: 'aco',
  'Em rota': 'info',
  Atraso: 'atencao',
  Avaria: 'neutro',
  'Entrega concluída': 'sucesso',
  Devolução: 'atencao',
};

const ICONE_ROTULO: Record<string, NomeIcone> = {
  Registrado: 'relogio',
  Consolidado: 'pacote',
  'Em rota': 'caminhao',
  Atraso: 'relogio',
  Avaria: 'alerta',
  'Entrega concluída': 'check',
  Devolução: 'retorno',
};

const COBERTO_POR: Record<string, string> = {
  ENTREGUE: 'ENTREGUE',
  AVARIA: 'AVARIADO',
  DEVOLUCAO: 'DEVOLVIDO',
};

export interface PontoTrilha {
  chave: string;
  instante: string;
  rotulo: string;
  tom: TomChip;
  icone: NomeIcone;
}

export interface TempoRestante {
  texto: string;
  percentual: number | null;
  estado: 'Verde' | 'Amarelo' | 'Vermelho' | null;
}

export function contarSla(lista: readonly SlaView[]): Record<StatusSla, number> {
  const contagem: Record<StatusSla, number> = {
    NO_PRAZO: 0,
    EM_RISCO: 0,
    VIOLADO: 0,
    CONCLUIDO: 0,
  };
  for (const item of lista) {
    if (item.status && item.status in contagem) contagem[item.status] += 1;
  }
  return contagem;
}

export function dataLocal(iso: string | undefined): string {
  if (!iso) return '—';
  const data = new Date(iso);
  if (Number.isNaN(data.getTime())) return iso;
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone: 'America/Recife',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(data);
}

export function tempoRestante(sla: SlaView): TempoRestante {
  if (sla.status === 'CONCLUIDO') {
    return {
      texto: sla.dataEntregaReal ? `Entregue em ${dataLocal(sla.dataEntregaReal)}` : 'Entregue',
      percentual: null,
      estado: null,
    };
  }
  if (sla.tempoRestantePct == null) {
    return { texto: 'Indisponível', percentual: null, estado: null };
  }
  const estado =
    sla.status === 'VIOLADO' ? 'Vermelho' : sla.status === 'EM_RISCO' ? 'Amarelo' : 'Verde';
  if (sla.tempoRestantePct <= 0) {
    return { texto: 'Restam 0 h', percentual: 0, estado };
  }
  const percentual = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 }).format(
    sla.tempoRestantePct,
  );
  return { texto: `${percentual}% do prazo`, percentual: sla.tempoRestantePct, estado };
}

function ponto(chave: string, instante: string, rotulo: string): PontoTrilha {
  return {
    chave,
    instante,
    rotulo,
    tom: TOM_ROTULO[rotulo] ?? 'neutro',
    icone: ICONE_ROTULO[rotulo] ?? 'info',
  };
}

function pontoDoEvento(evento: EventoView): PontoTrilha | null {
  if (!evento.dataEvento) return null;
  if (evento.statusNovo === 'AGUARDANDO_CONSOLIDACAO') {
    if (evento.statusAnterior !== 'NOVO') return null;
    return ponto(`evento-${evento.id ?? evento.dataEvento}`, evento.dataEvento, 'Registrado');
  }
  const rotulo = evento.statusNovo ? ROTULO_STATUS[evento.statusNovo] : undefined;
  if (!rotulo) return null;
  return ponto(`evento-${evento.id ?? evento.dataEvento}`, evento.dataEvento, rotulo);
}

export function montarTrilha(
  eventos: readonly EventoView[],
  ocorrencias: readonly OcorrenciaView[],
): PontoTrilha[] {
  const pontos = eventos.flatMap((evento) => {
    const item = pontoDoEvento(evento);
    return item ? [item] : [];
  });
  const cobertos = new Set(eventos.map((evento) => evento.statusNovo).filter(Boolean));
  const vistos = new Set<number>();
  for (const ocorrencia of ocorrencias) {
    if (ocorrencia.id != null) {
      if (vistos.has(ocorrencia.id)) continue;
      vistos.add(ocorrencia.id);
    }
    const status = ocorrencia.tipo ? COBERTO_POR[ocorrencia.tipo] : undefined;
    if (status && cobertos.has(status)) continue;
    if (ocorrencia.tipo !== 'ATRASO' || !ocorrencia.dataOcorrencia) continue;
    pontos.push(
      ponto(
        `ocorrencia-${ocorrencia.id ?? ocorrencia.dataOcorrencia}`,
        ocorrencia.dataOcorrencia,
        'Atraso',
      ),
    );
  }
  return pontos.sort(
    (a, b) => a.instante.localeCompare(b.instante) || a.chave.localeCompare(b.chave),
  );
}

export function comprovantesVisiveis(ocorrencias: readonly OcorrenciaView[]): ComprovanteView[] {
  const vistos = new Set<number>();
  const lista: ComprovanteView[] = [];
  for (const ocorrencia of ocorrencias) {
    for (const comprovante of ocorrencia.comprovantes ?? []) {
      if (comprovante.id == null || vistos.has(comprovante.id)) continue;
      vistos.add(comprovante.id);
      lista.push(comprovante);
    }
  }
  return lista;
}

export function filtraPedidos<T extends { numero: string; cliente: string }>(
  linhas: readonly T[],
  busca: string,
): T[] {
  const termo = busca.trim().toLocaleLowerCase('pt-BR');
  if (!termo) return [...linhas];
  return linhas.filter(
    (linha) =>
      linha.numero.toLocaleLowerCase('pt-BR').includes(termo) ||
      linha.cliente.toLocaleLowerCase('pt-BR').includes(termo),
  );
}

export async function emParalelo<T, R>(
  itens: readonly T[],
  limite: number,
  tarefa: (item: T) => Promise<R>,
): Promise<R[]> {
  const saida = new Array<R>(itens.length);
  let cursor = 0;
  const trabalhadores = Array.from({ length: Math.min(limite, itens.length) }, async () => {
    while (cursor < itens.length) {
      const indice = cursor;
      cursor += 1;
      const item = itens[indice];
      if (item === undefined) continue;
      saida[indice] = await tarefa(item);
    }
  });
  await Promise.all(trabalhadores);
  return saida;
}
