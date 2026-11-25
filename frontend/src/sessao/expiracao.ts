const CINCO_MINUTOS = 5 * 60 * 1000;

export function instanteDeExpiracao(token: string): number | null {
  const parte = token.split('.')[1];
  if (!parte) return null;
  try {
    const json = JSON.parse(atob(parte.replace(/-/g, '+').replace(/_/g, '/'))) as { exp?: number };
    return typeof json.exp === 'number' ? json.exp * 1000 : null;
  } catch {
    return null;
  }
}

export function restanteDaSessao(token: string, agora = Date.now()): number | null {
  const expira = instanteDeExpiracao(token);
  if (expira === null) return null;
  return expira - agora;
}

export function sessaoPertoDeAcabar(token: string, agora = Date.now()): boolean {
  const restante = restanteDaSessao(token, agora);
  return restante !== null && restante > 0 && restante <= CINCO_MINUTOS;
}

export function sessaoVencida(token: string, agora = Date.now()): boolean {
  const restante = restanteDaSessao(token, agora);
  return restante !== null && restante <= 0;
}
