/** Número gerado em PedidoService: PT- + data UTC + 6 hex. Campo PedidoView.numeroPedido. */
export const NUMERO_PEDIDO = String.raw`PT-\d{8}-[0-9A-F]{6}`;

const PREFIXO = 'Espelho não gerado. Pendências bloqueantes: ';

const CARGA = new RegExp(
  `^(?:A viagem não tem pedidos|Pedido ${NUMERO_PEDIDO}: (?:peso|valor da mercadoria) não informado)$`,
);

const PARTES = new RegExp(`^Pedido ${NUMERO_PEDIDO}: (?:REMETENTE|DESTINATARIO|TOMADOR) sem .+$`);

const FORA_DA_LINHA = new Set([
  'CIOT não registrado',
  'Vale-pedágio não registrado',
  'Veículo sem placa informada',
  'Motorista sem nome informado',
]);

export type TipoDaLinhaCarga = 'carga' | 'partes' | 'desconhecida';

export interface ItemDaLinhaCarga {
  texto: string;
  tipo: TipoDaLinhaCarga;
}

export function frasesDoDetail(detail: string): string[] | null {
  if (!detail.startsWith(PREFIXO)) return null;
  return detail
    .slice(PREFIXO.length)
    .split('; ')
    .map((frase) => frase.trim())
    .filter((frase) => frase.length > 0);
}

const FIXAS = {
  ciot: 'CIOT não registrado',
  vale: 'Vale-pedágio não registrado',
  placa: 'Veículo sem placa informada',
  motorista: 'Motorista sem nome informado',
} as const;

export type LinhaFixa = keyof typeof FIXAS;

export function fraseFixa(frases: readonly string[], linha: LinhaFixa): string | null {
  return frases.find((frase) => frase === FIXAS[linha]) ?? null;
}

export function chaveCom44Digitos(valor: string): boolean {
  return /^\d{44}$/.test(valor.trim());
}

export function pendenciasDoAviso(espelho: {
  pendenciasAtuais?: ReadonlyArray<{ item?: string }> | null;
}): ReadonlyArray<{ item?: string }> {
  return espelho.pendenciasAtuais ?? [];
}

export function temAvisoDeFrete(pendencias: ReadonlyArray<{ item?: string }> | undefined): boolean {
  return (pendencias ?? []).some((item) => item.item === 'FRETE');
}

const STATUS_ATIVO = new Set(['GERADO', 'RETORNO_PARCIAL', 'CONCLUIDO']);

type ResumoDeVersao = {
  versao?: number;
  status?: string;
};

function maiorVersao<T extends ResumoDeVersao>(lista: readonly T[]): T | null {
  return lista.reduce<T | null>((escolhida, item) => {
    if (escolhida == null || (item.versao ?? 0) > (escolhida.versao ?? 0)) return item;
    return escolhida;
  }, null);
}

/** Versão vigente; se não houver, a cancelada mais nova; se a lista tiver só substituídas, a mais nova. */
export function versaoParaExibir<T extends ResumoDeVersao>(lista: readonly T[]): T | null {
  const ativa = maiorVersao(
    lista.filter((item) => item.status != null && STATUS_ATIVO.has(item.status)),
  );
  if (ativa) return ativa;
  const cancelada = maiorVersao(lista.filter((item) => item.status === 'CANCELADO'));
  if (cancelada) return cancelada;
  return maiorVersao(lista);
}

export function itensDaLinhaCarga(frases: readonly string[]): ItemDaLinhaCarga[] {
  return frases.flatMap((frase): ItemDaLinhaCarga[] => {
    if (FORA_DA_LINHA.has(frase)) return [];
    if (CARGA.test(frase)) return [{ texto: frase, tipo: 'carga' }];
    if (PARTES.test(frase)) return [{ texto: frase, tipo: 'partes' }];
    return [{ texto: frase, tipo: 'desconhecida' }];
  });
}
