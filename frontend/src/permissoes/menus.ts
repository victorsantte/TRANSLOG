export const PERFIS = [
  'Administração',
  'Diretoria',
  'Financeiro',
  'Gestão',
  'Operacional',
  'Manutenção',
  'Motorista',
] as const;

export type Perfil = (typeof PERFIS)[number];

export type Permissao =
  | 'USUARIO_GERENCIAR'
  | 'AUDITORIA_CONSULTAR'
  | 'CLIENTE_GERENCIAR'
  | 'PRECIFICACAO_GERENCIAR'
  | 'PEDIDO_GERENCIAR'
  | 'ARMAZEM_GERENCIAR'
  | 'VIAGEM_GERENCIAR'
  | 'VIAGEM_CONSULTAR'
  | 'FROTA_GERENCIAR'
  | 'MANUTENCAO_GERENCIAR'
  | 'MOTORISTA_GERENCIAR'
  | 'JORNADA_GERENCIAR'
  | 'OCORRENCIA_REGISTRAR'
  | 'FATURAMENTO_EMITIR'
  | 'CONTAS_CONSULTAR'
  | 'FISCAL_GERENCIAR'
  | 'RELATORIO_OPERACIONAL'
  | 'RELATORIO_FINANCEIRO'
  | 'DASHBOARD_VISUALIZAR'
  | 'NOTIFICACAO_CONSULTAR';

export type Acesso = 'editar' | 'consulta';

export type ItemMenu = {
  id: string;
  rotulo: string;
  rota: string;
  grupo: string;
  acesso: Partial<Record<Perfil, Acesso>>;
};

/** A regra do menu vence o desenho quando os dois divergem. */
export const MENU: ItemMenu[] = [
  {
    id: 'dashboard',
    rotulo: 'Dashboard',
    rota: '/dashboard',
    grupo: 'Visão geral',
    acesso: { Gestão: 'consulta', Diretoria: 'consulta' },
  },
  {
    id: 'inicio',
    rotulo: 'Início',
    rota: '/inicio',
    grupo: 'Visão geral',
    acesso: { Operacional: 'consulta' },
  },
  {
    id: 'pedidos',
    rotulo: 'Pedidos',
    rota: '/pedidos',
    grupo: 'Operação',
    acesso: { Operacional: 'editar', Gestão: 'editar' },
  },
  {
    id: 'armazem',
    rotulo: 'Armazém',
    rota: '/armazem/posicoes',
    grupo: 'Operação',
    acesso: { Operacional: 'editar', Gestão: 'consulta' },
  },
  {
    id: 'viagens',
    rotulo: 'Viagens',
    rota: '/viagens',
    grupo: 'Operação',
    acesso: {
      Operacional: 'editar',
      Gestão: 'consulta',
      Diretoria: 'consulta',
      Financeiro: 'consulta',
    },
  },
  {
    id: 'sla',
    rotulo: 'SLA e ocorrências',
    rota: '/sla',
    grupo: 'Operação',
    acesso: { Operacional: 'editar', Gestão: 'consulta' },
  },
  {
    id: 'veiculos',
    rotulo: 'Veículos',
    rota: '/veiculos',
    grupo: 'Frota',
    acesso: { Gestão: 'editar', Manutenção: 'editar' },
  },
  {
    id: 'manutencao',
    rotulo: 'Manutenção',
    rota: '/manutencao/ordens',
    grupo: 'Frota',
    acesso: { Manutenção: 'editar' },
  },
  {
    id: 'motoristas',
    rotulo: 'Motoristas',
    rota: '/motoristas',
    grupo: 'Frota',
    acesso: { Operacional: 'editar', Administração: 'editar' },
  },
  {
    id: 'clientes',
    rotulo: 'Clientes',
    rota: '/clientes',
    grupo: 'Comercial',
    acesso: { Gestão: 'editar', Diretoria: 'editar', Financeiro: 'editar' },
  },
  {
    id: 'custos',
    rotulo: 'Custos',
    rota: '/financeiro/custos',
    grupo: 'Financeiro',
    acesso: { Diretoria: 'consulta', Financeiro: 'editar' },
  },
  {
    id: 'faturamento',
    rotulo: 'Faturamento',
    rota: '/faturamento',
    grupo: 'Financeiro',
    acesso: { Diretoria: 'consulta', Financeiro: 'editar' },
  },
  {
    id: 'lancamentos',
    rotulo: 'Lançamentos',
    rota: '/lancamentos',
    grupo: 'Financeiro',
    acesso: { Diretoria: 'consulta', Financeiro: 'editar' },
  },
  {
    id: 'fiscal',
    rotulo: 'Fiscal',
    rota: '/fiscal/documentos',
    grupo: 'Financeiro',
    acesso: { Diretoria: 'consulta', Financeiro: 'editar' },
  },
  {
    id: 'relatorios',
    rotulo: 'Relatórios',
    rota: '/relatorios',
    grupo: 'Relatórios',
    acesso: { Diretoria: 'consulta', Financeiro: 'consulta', Gestão: 'consulta' },
  },
  {
    id: 'usuarios',
    rotulo: 'Usuários',
    rota: '/usuarios',
    grupo: 'Administração',
    acesso: { Administração: 'editar' },
  },
  {
    id: 'setores',
    rotulo: 'Setores',
    rota: '/setores',
    grupo: 'Administração',
    acesso: { Administração: 'editar' },
  },
  {
    id: 'estabelecimentos',
    rotulo: 'Estabelecimentos',
    rota: '/estabelecimentos',
    grupo: 'Administração',
    acesso: { Administração: 'editar' },
  },
  {
    id: 'auditoria',
    rotulo: 'Auditoria',
    rota: '/auditoria',
    grupo: 'Administração',
    acesso: { Administração: 'consulta', Diretoria: 'consulta' },
  },
  {
    id: 'minha-viagem',
    rotulo: 'Minha viagem',
    rota: '/motorista/viagem',
    grupo: 'Viagem',
    acesso: { Motorista: 'editar' },
  },
];

export const ROTA_INICIAL: Record<Perfil, string> = {
  Operacional: '/inicio',
  Gestão: '/dashboard',
  Diretoria: '/dashboard',
  Financeiro: '/faturamento',
  Administração: '/usuarios',
  Manutenção: '/veiculos',
  Motorista: '/motorista/viagem',
};

export function ehPerfil(valor: string | undefined): valor is Perfil {
  return PERFIS.some((perfil) => perfil === valor);
}

export function itensDoPerfil(perfil: Perfil): ItemMenu[] {
  return MENU.filter((item) => item.acesso[perfil]);
}

export function rotasDoPerfil(perfil: Perfil): string[] {
  return [...new Set(itensDoPerfil(perfil).map((item) => item.rota))];
}
