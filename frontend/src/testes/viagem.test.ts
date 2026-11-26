import { expect, test } from 'vitest';
import { motivoDaAcao } from '../paginas/regrasViagem';

test('o motivo da ação repete a regra de status da viagem', () => {
  expect(motivoDaAcao('iniciada', 'PLANEJADA', 'VG-1')).toBeNull();
  expect(motivoDaAcao('cancelada', 'PLANEJADA', 'VG-1')).toBeNull();
  expect(motivoDaAcao('finalizada', 'EM_ROTA', 'VG-1')).toBeNull();
  expect(motivoDaAcao('finalizada', 'PLANEJADA', 'VG-1')).toBe(
    'A viagem VG-1 está PLANEJADA e não pode ser finalizada (exige EM_ROTA)',
  );
  expect(motivoDaAcao('iniciada', 'EM_ROTA', 'VG-1')).toBe(
    'A viagem VG-1 está EM_ROTA e não pode ser iniciada (exige PLANEJADA)',
  );
  expect(motivoDaAcao('cancelada', 'CONCLUIDA', 'VG-1')).toBe(
    'A viagem VG-1 está CONCLUIDA e não pode ser cancelada (exige PLANEJADA)',
  );
  expect(motivoDaAcao('iniciada', 'CANCELADA', 'VG-1')).toBe(
    'A viagem VG-1 está CANCELADA e não pode ser iniciada (exige PLANEJADA)',
  );
});
