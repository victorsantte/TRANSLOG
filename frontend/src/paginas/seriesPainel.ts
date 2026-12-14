export type Painel = {
  atualizado: string;
  inicio: string;
  financeiro: boolean;
  viagens: { status: string; total: number }[];
  frota: { total: number; livres: number; rodando: number };
  entregas: { total: number; pontuais: number; anteriores: number; pontuaisantes: number };
  riscos: {
    pedido: string;
    cliente: string;
    segundos: number;
    horas: number;
    total: number;
    criticos: number;
  }[];
  alertas: { titulo: string; mensagem: string; severidade: string; data: string }[];
  semanas?: { semana: string; recebidos: number; entregues: number }[];
  margens?: { mes: string; rota: string; margem: number }[];
};

export const fuso = 'America/Recife';
export const numero = (n: number) => n.toLocaleString('pt-BR', { maximumFractionDigits: 1 });
export function percentual(n: number, total: number) {
  return total ? numero((100 * n) / total) + '%' : '—';
}
export function variacao(e: Painel['entregas']) {
  if (!e.total || !e.anteriores) return null;
  return Math.round((e.pontuais / e.total - e.pontuaisantes / e.anteriores) * 1000) / 10;
}

function calendario(agora: string, mensal: boolean) {
  const data = new Date(
    new Date(agora).toLocaleDateString('sv-SE', { timeZone: fuso }) + 'T00:00:00Z',
  );
  if (mensal) data.setUTCDate(1);
  else data.setUTCDate(data.getUTCDate() - ((data.getUTCDay() + 6) % 7));
  const n = mensal ? 6 : 8;
  return Array.from({ length: n }, (_, i) => {
    const d = new Date(data);
    if (mensal) d.setUTCMonth(data.getUTCMonth() + i - n + 1);
    else d.setUTCDate(data.getUTCDate() + (i - n + 1) * 7);
    return {
      chave: d.toISOString().slice(0, mensal ? 7 : 10),
      rotulo: d
        .toLocaleDateString(
          'pt-BR',
          mensal
            ? { month: 'short', timeZone: 'UTC' }
            : { day: '2-digit', month: '2-digit', timeZone: 'UTC' },
        )
        .replace('.', ''),
    };
  });
}
export function historico(p: Painel) {
  const eixo = calendario(p.atualizado, p.financeiro);
  const rotulos = eixo.map((x) => x.rotulo);
  if (!p.financeiro)
    return {
      rotulos,
      linhas: (['recebidos', 'entregues'] as const).map((campo, i) => ({
        nome: i ? 'Entregues' : 'Recebidos',
        valores: eixo.map((x) => p.semanas?.find((s) => s.semana === x.chave)?.[campo] ?? 0),
      })),
    };
  const margens = p.margens ?? [];
  return {
    rotulos,
    linhas: [...new Set(margens.map((m) => m.rota))].map((nome) => ({
      nome,
      valores: eixo.map(
        (x) => margens.find((m) => m.mes === x.chave && m.rota === nome)?.margem ?? 0,
      ),
    })),
  };
}
