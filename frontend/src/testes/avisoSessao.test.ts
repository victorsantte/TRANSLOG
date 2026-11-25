import { restanteDaSessao, sessaoPertoDeAcabar, sessaoVencida } from '../sessao/expiracao';

function tokenComExp(expSegundos: number): string {
  const payload = btoa(JSON.stringify({ exp: expSegundos }));
  return `aaa.${payload}.bbb`;
}

test('a sessão avisa nos últimos cinco minutos e pede relogin depois do exp', () => {
  const agora = 1_700_000_000_000;
  const emQuatroMinutos = tokenComExp((agora + 4 * 60 * 1000) / 1000);
  const emUmaHora = tokenComExp((agora + 60 * 60 * 1000) / 1000);
  const vencido = tokenComExp((agora - 1000) / 1000);
  expect(sessaoPertoDeAcabar(emQuatroMinutos, agora)).toBe(true);
  expect(sessaoPertoDeAcabar(emUmaHora, agora)).toBe(false);
  expect(sessaoVencida(vencido, agora)).toBe(true);
  expect(restanteDaSessao(emQuatroMinutos, agora)).toBe(4 * 60 * 1000);
});
