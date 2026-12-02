import { expect, test } from 'vitest';
import {
  comprovantesVisiveis,
  contarSla,
  filtraPedidos,
  montarTrilha,
  tempoRestante,
  type EventoView,
  type OcorrenciaView,
  type SlaView,
} from '../paginas/regrasSla';

function evento(
  id: number,
  statusAnterior: string,
  statusNovo: string,
  dataEvento: string,
): EventoView {
  return { id, tipoEvento: 'MUDANCA_STATUS', statusAnterior, statusNovo, dataEvento };
}

test('os cards contam o status real da lista', () => {
  const lista: SlaView[] = [
    { status: 'NO_PRAZO' },
    { status: 'NO_PRAZO' },
    { status: 'EM_RISCO' },
    { status: 'VIOLADO' },
    { status: 'CONCLUIDO' },
  ];
  expect(contarSla(lista)).toEqual({ NO_PRAZO: 2, EM_RISCO: 1, VIOLADO: 1, CONCLUIDO: 1 });
});

test('o prazo sai do percentual e a conclusão sai da data real', () => {
  expect(tempoRestante({ status: 'NO_PRAZO', tempoRestantePct: 62.5 }).texto).toBe(
    '62,5% do prazo',
  );
  expect(tempoRestante({ status: 'VIOLADO', tempoRestantePct: 0 }).texto).toBe('Restam 0 h');
  expect(
    tempoRestante({ status: 'CONCLUIDO', dataEntregaReal: '2026-11-20T15:00:00Z' }).texto,
  ).toBe('Entregue em 20/11/2026');
});

test('a busca filtra pedido e cliente da página carregada', () => {
  const linhas = [
    { numero: 'PT-1', cliente: 'Indústria Norte' },
    { numero: 'PT-2', cliente: 'Sul Log' },
  ];
  expect(filtraPedidos(linhas, 'sul')).toEqual([linhas[1]]);
  expect(filtraPedidos(linhas, 'pt-1')).toEqual([linhas[0]]);
});

test('a trilha funde evento e atraso, esconde o intermediário e não duplica o desfecho', () => {
  const eventos = [
    evento(1, 'NOVO', 'AGUARDANDO_CONSOLIDACAO', '2026-11-18T12:00:00Z'),
    evento(2, 'AGUARDANDO_CONSOLIDACAO', 'CONSOLIDADO', '2026-11-19T12:00:00Z'),
    evento(3, 'CONSOLIDADO', 'EM_ROTA', '2026-11-21T12:00:00Z'),
    evento(4, 'EM_ROTA', 'AVARIADO', '2026-11-22T15:00:00Z'),
    evento(5, 'EM_ROTA', 'DEVOLVIDO', '2026-11-22T18:00:00Z'),
  ];
  const ocorrencias: OcorrenciaView[] = [
    { id: 9, tipo: 'ATRASO', dataOcorrencia: '2026-11-22T12:00:00Z' },
    { id: 9, tipo: 'ATRASO', dataOcorrencia: '2026-11-22T12:00:00Z' },
    { id: 10, tipo: 'AVARIA', dataOcorrencia: '2026-11-22T15:00:00Z' },
    { id: 11, tipo: 'DEVOLUCAO', dataOcorrencia: '2026-11-22T18:00:00Z' },
  ];
  expect(montarTrilha(eventos, ocorrencias).map((ponto) => ponto.rotulo)).toEqual([
    'Registrado',
    'Consolidado',
    'Em rota',
    'Atraso',
    'Avaria',
    'Devolução',
  ]);
});

test('pedido sem ocorrência extra termina em entrega, sem pontos vazios', () => {
  const eventos = [
    evento(1, 'NOVO', 'AGUARDANDO_CONSOLIDACAO', '2026-11-18T12:00:00Z'),
    evento(2, 'AGUARDANDO_CONSOLIDACAO', 'CONSOLIDADO', '2026-11-19T12:00:00Z'),
    evento(3, 'CONSOLIDADO', 'EM_ROTA', '2026-11-21T12:00:00Z'),
    evento(4, 'EM_ROTA', 'ENTREGUE', '2026-11-23T12:00:00Z'),
  ];
  const ocorrencias: OcorrenciaView[] = [
    { id: 3, tipo: 'ENTREGUE', dataOcorrencia: '2026-11-23T12:00:00Z' },
  ];
  expect(montarTrilha(eventos, ocorrencias).map((ponto) => ponto.rotulo)).toEqual([
    'Registrado',
    'Consolidado',
    'Em rota',
    'Entrega concluída',
  ]);
});

test('a miniatura só existe quando a ocorrência traz comprovante', () => {
  expect(
    comprovantesVisiveis([
      { id: 1, tipo: 'ENTREGUE', comprovantes: [{ id: 7, arquivoId: 'abc' }] },
      { id: 2, tipo: 'ATRASO', comprovantes: [] },
    ]).map((item) => item.id),
  ).toEqual([7]);
  expect(comprovantesVisiveis([{ id: 2, tipo: 'ATRASO' }])).toEqual([]);
});

test('o ponto de Devolução usa o tom de atenção e o ícone de retorno', () => {
  const eventos = [
    evento(1, 'NOVO', 'AGUARDANDO_CONSOLIDACAO', '2026-11-18T12:00:00Z'),
    evento(2, 'EM_ROTA', 'DEVOLVIDO', '2026-11-22T18:00:00Z'),
  ];
  const ocorrencias: OcorrenciaView[] = [];
  const pontos = montarTrilha(eventos, ocorrencias);
  const devolucao = pontos.find((ponto) => ponto.rotulo === 'Devolução');
  expect(devolucao).toBeDefined();
  expect(devolucao?.tom).toBe('atencao');
  expect(devolucao?.icone).toBe('retorno');
});

test('o evento de Devolução aparece mesmo sem ocorrência correspondente', () => {
  const eventos = [
    evento(1, 'NOVO', 'AGUARDANDO_CONSOLIDACAO', '2026-11-18T12:00:00Z'),
    evento(2, 'EM_ROTA', 'DEVOLVIDO', '2026-11-22T18:00:00Z'),
  ];
  const ocorrencias: OcorrenciaView[] = [];
  expect(montarTrilha(eventos, ocorrencias).map((ponto) => ponto.rotulo)).toEqual([
    'Registrado',
    'Devolução',
  ]);
});
