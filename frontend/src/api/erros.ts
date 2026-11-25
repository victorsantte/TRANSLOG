export class ErroApi extends Error {
  status: number;
  correlationId: string | null;

  constructor(status: number, mensagem: string, correlationId: string | null) {
    super(mensagem);
    this.status = status;
    this.correlationId = correlationId;
  }
}

type Problema = {
  title?: string;
  detail?: string;
  status?: number;
};

const corposLidos = new WeakMap<Response, string>();

export function lembrarCorpo(resposta: Response, texto: string): void {
  corposLidos.set(resposta, texto);
}

export function correlationDe(resposta: Response): string | null {
  return resposta.headers.get('x-correlation-id') ?? resposta.headers.get('x-request-id');
}

export async function normalizarErro(resposta: Response): Promise<ErroApi> {
  const correlationId = correlationDe(resposta);
  const guardado = corposLidos.get(resposta);
  let mensagem = resposta.statusText || 'Erro na API';
  if (guardado) {
    try {
      const corpo = JSON.parse(guardado) as Problema;
      mensagem = corpo.detail || corpo.title || guardado;
    } catch {
      mensagem = guardado || mensagem;
    }
    return new ErroApi(resposta.status, mensagem, correlationId);
  }
  try {
    const corpo = (await resposta.clone().json()) as Problema;
    mensagem = corpo.detail || corpo.title || mensagem;
  } catch {
    try {
      mensagem = (await resposta.clone().text()) || mensagem;
    } catch {
      mensagem = resposta.statusText || mensagem;
    }
  }
  return new ErroApi(resposta.status, mensagem, correlationId);
}
