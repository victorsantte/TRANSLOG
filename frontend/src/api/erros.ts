export class ErroApi extends Error {
  status: number;
  correlationId: string | null;
  campos: Record<string, string>;

  constructor(
    status: number,
    mensagem: string,
    correlationId: string | null,
    campos: Record<string, string> = {},
  ) {
    super(mensagem);
    this.status = status;
    this.correlationId = correlationId;
    this.campos = campos;
  }
}

type Problema = {
  title?: string;
  detail?: string;
  status?: number;
  erros?: Record<string, string>;
};

export function interpretarProblema(
  texto: string,
  reserva: string,
): { mensagem: string; campos: Record<string, string> } {
  if (!texto) return { mensagem: reserva || 'Erro na API', campos: {} };
  try {
    const corpo = JSON.parse(texto) as Problema;
    const bruto = corpo.erros;
    const campos =
      bruto && typeof bruto === 'object' && !Array.isArray(bruto)
        ? Object.fromEntries(
            Object.entries(bruto).filter((entrada) => typeof entrada[1] === 'string'),
          )
        : {};
    return { mensagem: corpo.detail || corpo.title || texto, campos };
  } catch {
    return { mensagem: texto, campos: {} };
  }
}

const corposLidos = new WeakMap<Response, string>();

export function lembrarCorpo(resposta: Response, texto: string): void {
  corposLidos.set(resposta, texto);
}

export function correlationDe(resposta: Response): string | null {
  return resposta.headers.get('x-correlation-id') ?? resposta.headers.get('x-request-id');
}

export async function normalizarErro(resposta: Response): Promise<ErroApi> {
  const correlationId = correlationDe(resposta);
  const reserva = resposta.statusText || 'Erro na API';
  const guardado = corposLidos.get(resposta);
  if (guardado !== undefined) {
    const lido = interpretarProblema(guardado, reserva);
    return new ErroApi(resposta.status, lido.mensagem, correlationId, lido.campos);
  }
  let texto = '';
  try {
    texto = await resposta.clone().text();
  } catch {
    texto = '';
  }
  const lido = interpretarProblema(texto, reserva);
  return new ErroApi(resposta.status, lido.mensagem, correlationId, lido.campos);
}
