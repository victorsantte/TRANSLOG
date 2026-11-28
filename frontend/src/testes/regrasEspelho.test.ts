import { expect, test } from 'vitest';
import {
  frasesDoDetail,
  itensDaLinhaCarga,
  pendenciasDoAviso,
  temAvisoDeFrete,
  versaoParaExibir,
} from '../paginas/regrasEspelho';

const PEDIDO = 'PT-20261128-5EDEE9';

test('carga e partes usam o número PT-data-sufixo', () => {
  const frases = [
    `Pedido ${PEDIDO}: peso não informado`,
    `Pedido ${PEDIDO}: valor da mercadoria não informado`,
    'A viagem não tem pedidos',
    `Pedido ${PEDIDO}: REMETENTE sem documento, nome`,
    `Pedido ${PEDIDO}: DESTINATARIO sem CEP`,
    `Pedido ${PEDIDO}: TOMADOR sem cidade`,
  ];
  expect(itensDaLinhaCarga(frases).map((item) => item.tipo)).toEqual([
    'carga',
    'carga',
    'carga',
    'partes',
    'partes',
    'partes',
  ]);
});

test('número só com dígitos não é carga e cai na captura', () => {
  const itens = itensDaLinhaCarga(['Pedido 12: peso não informado']);
  expect(itens).toEqual([{ texto: 'Pedido 12: peso não informado', tipo: 'desconhecida' }]);
});

test('CIOT, vale, placa e motorista ficam fora desta linha', () => {
  expect(
    itensDaLinhaCarga([
      'CIOT não registrado',
      'Vale-pedágio não registrado',
      'Veículo sem placa informada',
      'Motorista sem nome informado',
    ]),
  ).toEqual([]);
});

test('frase desconhecida entra na mesma lista', () => {
  const itens = itensDaLinhaCarga(['Bloqueante novo do backend']);
  expect(itens).toEqual([{ texto: 'Bloqueante novo do backend', tipo: 'desconhecida' }]);
});

test('o aviso de frete lê só pendenciasAtuais', () => {
  expect(temAvisoDeFrete(pendenciasDoAviso({ pendenciasAtuais: [{ item: 'FRETE' }] }))).toBe(true);
  expect(temAvisoDeFrete(pendenciasDoAviso({ pendenciasAtuais: [] }))).toBe(false);
  expect(temAvisoDeFrete(pendenciasDoAviso({}))).toBe(false);
});

test('o detail separa os bloqueantes por ponto e vírgula', () => {
  const detail =
    'Espelho não gerado. Pendências bloqueantes: CIOT não registrado; Vale-pedágio não registrado; ' +
    `Pedido ${PEDIDO}: peso não informado`;
  const frases = frasesDoDetail(detail);
  expect(frases).not.toBeNull();
  if (!frases) return;
  expect(frases).toEqual([
    'CIOT não registrado',
    'Vale-pedágio não registrado',
    `Pedido ${PEDIDO}: peso não informado`,
  ]);
  expect(frases[0]?.startsWith('Espelho não gerado')).toBe(false);
});

test('a tela fica com a versão vigente, ou com a cancelada quando não há outra', () => {
  expect(versaoParaExibir([])).toBeNull();
  expect(
    versaoParaExibir([
      { id: 'antiga', versao: 1, status: 'SUBSTITUIDO' },
      { id: 'ativa', versao: 2, status: 'GERADO' },
    ])?.id,
  ).toBe('ativa');
  expect(
    versaoParaExibir([
      { id: 'trocada', versao: 1, status: 'SUBSTITUIDO' },
      { id: 'cancelada', versao: 2, status: 'CANCELADO' },
    ])?.id,
  ).toBe('cancelada');
  expect(versaoParaExibir([{ id: 'so', versao: 1, status: 'CANCELADO' }])?.id).toBe('so');
});
