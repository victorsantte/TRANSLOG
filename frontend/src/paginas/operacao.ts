import type { components } from '../api/schema';

export type StatusPedido = NonNullable<components['schemas']['PedidoView']['status']>;
type StatusAvaria = NonNullable<components['schemas']['AvariaView']['status']>;
type Endereco = components['schemas']['EnderecoRequest'];
type Parte = components['schemas']['ParteRequest'];
type Item = components['schemas']['ItemRequest'];

export const ROTULO_PEDIDO: Record<StatusPedido, string> = {
  AGUARDANDO_CONSOLIDACAO: 'Aguardando consolidação',
  CONSOLIDADO: 'Consolidado',
  EM_ROTA: 'Em rota',
  ENTREGUE: 'Entregue',
  AVARIADO: 'Avariado',
  DEVOLVIDO: 'Devolvido',
  CANCELADO: 'Cancelado',
};

export const TIPOS_CARGA = ['SECA', 'REFRIGERADA', 'PERIGOSA'] as const;

/** JPEG, PNG ou PDF, como em AvariaService. O teto é o de application.yml. */
export const TIPOS_EVIDENCIA = ['image/jpeg', 'image/png', 'application/pdf'];
export const LIMITE_ARQUIVO_BYTES = 10 * 1024 * 1024;
export const LIMITE_ENVIO_BYTES = 12 * 1024 * 1024;

export type EnderecoForm = {
  logradouro: string;
  numero: string;
  complemento: string;
  bairro: string;
  cidade: string;
  uf: string;
  cep: string;
  latitude: string;
  longitude: string;
  codigoIbge: string;
};

export type ItemForm = {
  descricao: string;
  quantidade: string;
  pesoKg: string;
  volumeM3: string;
  valorDeclarado: string;
};

export function enderecoVazio(): EnderecoForm {
  return {
    logradouro: '',
    numero: '',
    complemento: '',
    bairro: '',
    cidade: '',
    uf: '',
    cep: '',
    latitude: '',
    longitude: '',
    codigoIbge: '',
  };
}

export function itemVazio(): ItemForm {
  return { descricao: '', quantidade: '1', pesoKg: '', volumeM3: '', valorDeclarado: '0' };
}

export function enderecoDoView(
  view: components['schemas']['EnderecoView'] | undefined,
): EnderecoForm {
  const base = enderecoVazio();
  if (!view) return base;
  return {
    logradouro: view.logradouro ?? '',
    numero: view.numero ?? '',
    complemento: view.complemento ?? '',
    bairro: view.bairro ?? '',
    cidade: view.cidade ?? '',
    uf: view.uf ?? '',
    cep: view.cep ?? '',
    latitude: view.latitude == null ? '' : String(view.latitude),
    longitude: view.longitude == null ? '' : String(view.longitude),
    codigoIbge: view.codigoIbge ?? '',
  };
}

/** RF-06 / RN-03: edição e cancelamento só em AGUARDANDO_CONSOLIDACAO e CONSOLIDADO. */
export function antesDeEmRota(status: string | undefined): boolean {
  return status === 'AGUARDANDO_CONSOLIDACAO' || status === 'CONSOLIDADO';
}

export function motivoDaAcao(
  status: string | undefined,
  numero: string,
  acao: 'editado' | 'cancelado',
): string | null {
  if (antesDeEmRota(status)) return null;
  if (status === 'EM_ROTA') {
    return `O pedido ${numero} está em rota e não pode ser ${acao}: origem, destino e itens estão bloqueados (RN-03)`;
  }
  return `O pedido ${numero} está ${status ?? ''} e não pode ser ${acao}`;
}

/** A mesma ordem da regra de domínio: o fim vem depois do início e no futuro. */
export function erroDaJanela(inicio: string, fim: string, agora = Date.now()): string | null {
  if (!inicio || !fim) return 'Informe o início e o fim da janela.';
  const de = new Date(inicio).getTime();
  const ate = new Date(fim).getTime();
  if (Number.isNaN(de) || Number.isNaN(ate)) return 'Informe o início e o fim da janela.';
  if (!(de < ate)) return 'A data final é anterior à inicial.';
  if (!(ate > agora)) return 'A janela de entrega deve terminar no futuro';
  return null;
}

export function textoCampo(valor: FormDataEntryValue | null): string {
  return typeof valor === 'string' ? valor : '';
}

export function paraIso(valor: string): string {
  return new Date(valor).toISOString();
}

export function montarEndereco(form: EnderecoForm): Endereco {
  return {
    logradouro: form.logradouro.trim(),
    numero: form.numero.trim(),
    complemento: form.complemento.trim() || undefined,
    bairro: form.bairro.trim(),
    cidade: form.cidade.trim(),
    uf: form.uf.trim().toUpperCase(),
    cep: form.cep.replace(/\D/g, ''),
    latitude: Number(form.latitude),
    longitude: Number(form.longitude),
    codigoIbge: form.codigoIbge.replace(/\D/g, ''),
  };
}

export function montarParte(
  tipoPessoa: string,
  documento: string,
  nome: string,
  endereco: Endereco,
): Parte {
  return {
    tipoPessoa,
    documento: documento.replace(/[^0-9A-Za-z]/g, ''),
    nome: nome.trim(),
    endereco,
  };
}

export function montarItem(form: ItemForm): Item {
  return {
    descricao: form.descricao.trim(),
    quantidade: Number(form.quantidade),
    pesoKg: Number(form.pesoKg),
    volumeM3: Number(form.volumeM3),
    valorDeclarado: Number(form.valorDeclarado),
  };
}

export function erroDoArquivo(arquivo: File | null): string | null {
  if (!arquivo) return null;
  if (!TIPOS_EVIDENCIA.includes(arquivo.type)) return 'Evidência deve ser imagem JPEG, PNG ou PDF';
  if (arquivo.size > LIMITE_ARQUIVO_BYTES) return 'O arquivo passa de 10 MB.';
  if (arquivo.size > LIMITE_ENVIO_BYTES) return 'O envio passa de 12 MB.';
  return null;
}

export type TextoPosicao = { texto: string; estado: 'livre' | 'ocupada' | 'bloqueada' };

/**
 * Livre e ocupada vêm de PosicaoView.ocupada. O código é o do lote com a mesma posicaoAtualId.
 * Bloqueada não existe na API: só entra se o chamador já recebeu esse estado.
 */
export function textoDaPosicao(
  ocupada: boolean,
  codigoLote: string | null,
  bloqueada = false,
): TextoPosicao {
  if (bloqueada) return { texto: 'Bloqueada', estado: 'bloqueada' };
  if (!ocupada) return { texto: 'Livre', estado: 'livre' };
  if (codigoLote) return { texto: codigoLote, estado: 'ocupada' };
  return { texto: 'Ocupada', estado: 'ocupada' };
}

export function acaoDaAvaria(
  status: StatusAvaria | undefined,
  podeOperar: boolean,
): 'justificar' | 'encerrar' | null {
  if (!podeOperar) return null;
  if (status === 'PENDENTE') return 'justificar';
  if (status === 'JUSTIFICADA') return 'encerrar';
  return null;
}

const PASSOS = [
  { status: 'AGUARDANDO_CONSOLIDACAO', titulo: 'Registrado' },
  { status: 'CONSOLIDADO', titulo: 'Consolidado' },
  { status: 'EM_ROTA', titulo: 'Em rota' },
  { status: 'ENTREGUE', titulo: 'Entregue' },
] as const;

export function passosDaLinha(status: string | undefined): {
  titulo: string;
  estado: 'Concluído' | 'Atual' | 'Pendente';
}[] {
  const indice = PASSOS.findIndex((passo) => passo.status === status);
  return PASSOS.map((passo, ordem) => {
    if (indice < 0) return { titulo: passo.titulo, estado: 'Pendente' };
    if (ordem < indice) return { titulo: passo.titulo, estado: 'Concluído' };
    if (ordem === indice) return { titulo: passo.titulo, estado: 'Atual' };
    return { titulo: passo.titulo, estado: 'Pendente' };
  });
}
