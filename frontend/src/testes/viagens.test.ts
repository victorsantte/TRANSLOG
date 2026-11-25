import { frameDaRota } from '../permissoes/frames';
import { rotuloStatus } from '../paginas/statusViagem';

test('o status da viagem usa o rótulo do chip', () => {
  expect(rotuloStatus('EM_ROTA')).toBe('Em rota');
  expect(rotuloStatus('PLANEJADA')).toBe('Planejada');
  expect(rotuloStatus('CONCLUIDA')).toBe('Concluída');
  expect(rotuloStatus('CANCELADA')).toBe('Cancelada');
});

test('a página em construção usa o frame do perfil', () => {
  expect(frameDaRota('/dashboard', 'Diretoria')).toBe('Dashboard (Diretoria)');
  expect(frameDaRota('/dashboard', 'Gestão')).toBe('Dashboard (Gestão)');
  expect(frameDaRota('/inicio', 'Operacional')).toBe('Início (Operacional)');
  expect(frameDaRota('/relatorios', 'Gestão')).toBe('Relatórios (sem Financeiro)');
  expect(frameDaRota('/faturamento', 'Diretoria')).toBe('Faturamento (Diretoria)');
});
