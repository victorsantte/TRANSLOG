import type { NomeIcone } from './icones';

export type TomChip = 'neutro' | 'aco' | 'info' | 'sucesso' | 'atencao' | 'critico' | 'tinta';

export interface DefinicaoChip {
  texto: string;
  icone: NomeIcone;
  tom: TomChip;
}

type Catalogo = Record<string, Record<string, Omit<DefinicaoChip, 'texto'>>>;

const item = (icone: NomeIcone, tom: TomChip) => ({ icone, tom });

export const CATALOGO_CHIPS: Catalogo = {
  Pedido: {
    'Aguardando consolidação': item('relogio', 'neutro'),
    Consolidado: item('pacote', 'aco'),
    'Em rota': item('caminhao', 'info'),
    Entregue: item('check', 'sucesso'),
    Avariado: item('alerta', 'critico'),
    Devolvido: item('retorno', 'atencao'),
    Cancelado: item('x', 'neutro'),
  },
  Viagem: {
    Planejada: item('calendario', 'aco'),
    'Em rota': item('caminhao', 'info'),
    Concluída: item('check', 'sucesso'),
    Cancelada: item('x', 'neutro'),
  },
  SLA: {
    'No prazo': item('check', 'sucesso'),
    'Em risco': item('relogio', 'atencao'),
    Violado: item('alerta', 'critico'),
    Concluído: item('checkDuplo', 'tinta'),
  },
  Documentos: {
    Regular: item('check', 'sucesso'),
    Pendente: item('relogio', 'atencao'),
    Vencido: item('alerta', 'critico'),
  },
  Aptidão: {
    Apto: item('check', 'sucesso'),
    Inapto: item('proibido', 'critico'),
  },
  Lançamento: {
    Pendente: item('relogio', 'atencao'),
    'Pago ou Recebido': item('check', 'sucesso'),
    Atrasado: item('alerta', 'critico'),
  },
  Notificação: {
    Info: item('info', 'info'),
    Alerta: item('alerta', 'atencao'),
    Crítico: item('alerta', 'critico'),
  },
  'Checklist fiscal': {
    OK: item('check', 'sucesso'),
    Aviso: item('alerta', 'atencao'),
    Bloqueante: item('proibido', 'critico'),
  },
  'Estoque de peça': {
    Normal: item('pacote', 'neutro'),
    'Abaixo do mínimo': item('alerta', 'atencao'),
  },
  Veículo: {
    Disponível: item('check', 'sucesso'),
    'Em viagem': item('caminhao', 'info'),
    'Em manutenção': item('chave', 'atencao'),
    Bloqueado: item('cadeado', 'critico'),
    Inativo: item('x', 'neutro'),
  },
  OS: {
    Aberta: item('relogio', 'atencao'),
    'Em andamento': item('documento', 'info'),
    Concluída: item('check', 'sucesso'),
    Cancelada: item('x', 'neutro'),
  },
  Avaria: {
    Pendente: item('relogio', 'atencao'),
    Justificada: item('info', 'info'),
    Encerrada: item('check', 'sucesso'),
  },
  Faturamento: {
    Pendente: item('relogio', 'atencao'),
    Registrado: item('check', 'sucesso'),
    Cancelado: item('x', 'neutro'),
  },
  'Documento fiscal': {
    Autorizado: item('check', 'sucesso'),
    Encerrado: item('checkDuplo', 'tinta'),
    Cancelado: item('x', 'neutro'),
  },
  CIOT: {
    Ativo: item('relogio', 'atencao'),
    Encerrado: item('check', 'sucesso'),
  },
  Cadastro: {
    Ativo: item('check', 'sucesso'),
    Inativo: item('x', 'neutro'),
    Encerrado: item('x', 'neutro'),
  },
};

export function definirChip(dominio: string, estado: string): DefinicaoChip {
  if (!(dominio in CATALOGO_CHIPS) || !(estado in CATALOGO_CHIPS[dominio])) {
    throw new Error(`Chip de estado sem par ${dominio} / ${estado}`);
  }
  const achado = CATALOGO_CHIPS[dominio][estado];
  return { texto: estado, icone: achado.icone, tom: achado.tom };
}
