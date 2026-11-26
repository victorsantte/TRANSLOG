import { describe, expect, it } from 'vitest';
import {
  acaoDaAvaria,
  antesDeEmRota,
  erroDaJanela,
  erroDoArquivo,
  motivoDaAcao,
  passosDaLinha,
  textoDaPosicao,
  LIMITE_ARQUIVO_BYTES,
} from '../paginas/operacao';

describe('pedidos e armazém', () => {
  it('só libera edição e cancelamento antes de em rota', () => {
    expect(antesDeEmRota('AGUARDANDO_CONSOLIDACAO')).toBe(true);
    expect(antesDeEmRota('CONSOLIDADO')).toBe(true);
    expect(motivoDaAcao('EM_ROTA', 'PED-1', 'editado')).toContain('em rota');
    expect(motivoDaAcao('EM_ROTA', 'PED-1', 'cancelado')).toContain('RN-03');
    expect(motivoDaAcao('ENTREGUE', 'PED-1', 'editado')).toContain('ENTREGUE');
    expect(motivoDaAcao('AGUARDANDO_CONSOLIDACAO', 'PED-1', 'cancelado')).toBeNull();
  });

  it('a janela exige fim depois do início e no futuro', () => {
    const agora = Date.parse('2026-11-25T12:00:00-03:00');
    expect(erroDaJanela('2026-11-26T10:00', '2026-11-26T09:00', agora)).toBe(
      'A data final é anterior à inicial.',
    );
    expect(erroDaJanela('2026-11-20T10:00', '2026-11-21T10:00', agora)).toBe(
      'A janela de entrega deve terminar no futuro',
    );
    expect(erroDaJanela('2026-11-26T10:00', '2026-11-27T10:00', agora)).toBeNull();
  });

  it('a grade nomeia livre, lote e bloqueada', () => {
    expect(textoDaPosicao(false, null)).toEqual({ texto: 'Livre', estado: 'livre' });
    expect(textoDaPosicao(true, 'LT-0142')).toEqual({ texto: 'LT-0142', estado: 'ocupada' });
    expect(textoDaPosicao(true, null)).toEqual({ texto: 'Ocupada', estado: 'ocupada' });
    expect(textoDaPosicao(true, 'LT-1', true)).toEqual({ texto: 'Bloqueada', estado: 'bloqueada' });
  });

  it('a ação da avaria segue o status e some para a gestão', () => {
    expect(acaoDaAvaria('PENDENTE', true)).toBe('justificar');
    expect(acaoDaAvaria('JUSTIFICADA', true)).toBe('encerrar');
    expect(acaoDaAvaria('ENCERRADA', true)).toBeNull();
    expect(acaoDaAvaria('PENDENTE', false)).toBeNull();
  });

  it('o arquivo fora do tipo ou do limite não segue e o formulário guarda o resto', () => {
    const grande = new File([new Uint8Array(8)], 'foto.png', { type: 'image/png' });
    Object.defineProperty(grande, 'size', { value: LIMITE_ARQUIVO_BYTES + 1 });
    expect(erroDoArquivo(grande)).toBe('O arquivo passa de 10 MB.');
    expect(erroDoArquivo(new File(['x'], 'nota.txt', { type: 'text/plain' }))).toBe(
      'Evidência deve ser imagem JPEG, PNG ou PDF',
    );
    expect(erroDoArquivo(null)).toBeNull();
  });

  it('a linha do tempo marca o passo atual', () => {
    expect(passosDaLinha('EM_ROTA').map((passo) => passo.estado)).toEqual([
      'Concluído',
      'Concluído',
      'Atual',
      'Pendente',
    ]);
  });
});
