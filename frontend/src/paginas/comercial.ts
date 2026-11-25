const SENSIVEL = /senha|hash|token|cpf|cnh/i;

export function comoMapa(valor: unknown): Record<string, unknown> {
  if (valor && typeof valor === 'object' && !Array.isArray(valor)) {
    return valor as Record<string, unknown>;
  }
  return {};
}

export function diferencas(
  antes: Record<string, unknown>,
  depois: Record<string, unknown>,
): { campo: string; antes: string; depois: string }[] {
  const chaves = new Set([...Object.keys(antes), ...Object.keys(depois)]);
  return [...chaves]
    .filter((campo) => !SENSIVEL.test(campo))
    .filter((campo) => JSON.stringify(antes[campo]) !== JSON.stringify(depois[campo]))
    .map((campo) => ({
      campo,
      antes: textoDe(antes[campo]),
      depois: textoDe(depois[campo]),
    }));
}

function textoDe(valor: unknown): string {
  if (valor == null || valor === '') return '—';
  if (typeof valor === 'boolean') return valor ? 'Sim' : 'Não';
  if (typeof valor === 'string' || typeof valor === 'number') return String(valor);
  if (Array.isArray(valor)) {
    return valor.map((item) => textoDe(item)).join(', ') || '—';
  }
  if (typeof valor === 'object') return JSON.stringify(valor);
  return '—';
}

export function mostrarFaixaFrete(
  podePrecificar: boolean,
  tabelas: { ativa?: boolean }[],
): boolean {
  if (!podePrecificar) return false;
  return !tabelas.some((tabela) => tabela.ativa !== false);
}

export function formatarCnpj(valor: string): string {
  const limpo = valor.replace(/[^0-9A-Za-z]/g, '').toUpperCase();
  if (limpo.length !== 14) return valor;
  return `${limpo.slice(0, 2)}.${limpo.slice(2, 5)}.${limpo.slice(5, 8)}/${limpo.slice(8, 12)}-${limpo.slice(12)}`;
}

export function formatarData(iso: string | undefined): string {
  if (!iso) return '—';
  const [ano, mes, dia] = iso.slice(0, 10).split('-');
  if (!dia || !mes || !ano) return iso;
  return `${dia}/${mes}/${ano}`;
}

export function formatarDataHora(iso: string | undefined): string {
  if (!iso) return '—';
  const data = new Date(iso);
  if (Number.isNaN(data.getTime())) return iso;
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone: 'America/Recife',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(data);
}

export function formatarMoeda(valor: number | undefined): string {
  if (valor == null || Number.isNaN(valor)) return '—';
  return new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(valor);
}

export function erroDoCampo(campos: Record<string, string>, chave: string): string | undefined {
  return campos[chave];
}
