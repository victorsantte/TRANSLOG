import type { Perfil } from './menus';

const FRAMES: { rota: string; perfis: readonly Perfil[]; nome: string }[] = [
  { rota: '/dashboard', perfis: ['Gestão'], nome: 'Dashboard (Gestão)' },
  { rota: '/dashboard', perfis: ['Diretoria'], nome: 'Dashboard (Diretoria)' },
  { rota: '/inicio', perfis: ['Operacional'], nome: 'Início (Operacional)' },
  { rota: '/pedidos', perfis: ['Operacional', 'Gestão'], nome: 'Pedidos' },
  { rota: '/armazem/posicoes', perfis: ['Operacional', 'Gestão'], nome: 'Armazém — Posições' },
  { rota: '/sla', perfis: ['Operacional', 'Gestão'], nome: 'SLA e ocorrências' },
  { rota: '/veiculos', perfis: ['Gestão', 'Manutenção'], nome: 'Veículos' },
  { rota: '/manutencao/ordens', perfis: ['Manutenção'], nome: 'Manutenção — Ordens de serviço' },
  { rota: '/motoristas', perfis: ['Operacional', 'Administração'], nome: 'Motoristas' },
  { rota: '/clientes', perfis: ['Financeiro', 'Diretoria', 'Gestão'], nome: 'Clientes' },
  { rota: '/financeiro/custos', perfis: ['Financeiro', 'Diretoria'], nome: 'Custos da viagem' },
  { rota: '/faturamento', perfis: ['Financeiro'], nome: 'Faturamento' },
  { rota: '/faturamento', perfis: ['Diretoria'], nome: 'Faturamento (Diretoria)' },
  { rota: '/lancamentos', perfis: ['Financeiro', 'Diretoria'], nome: 'Lançamentos' },
  { rota: '/fiscal/documentos', perfis: ['Financeiro', 'Diretoria'], nome: 'Documentos fiscais' },
  { rota: '/relatorios', perfis: ['Diretoria', 'Financeiro'], nome: 'Relatórios' },
  { rota: '/relatorios', perfis: ['Gestão'], nome: 'Relatórios (sem Financeiro)' },
  { rota: '/usuarios', perfis: ['Administração'], nome: 'Usuários' },
  { rota: '/setores', perfis: ['Administração'], nome: 'Setores' },
  { rota: '/estabelecimentos', perfis: ['Administração'], nome: 'Estabelecimentos' },
  { rota: '/auditoria', perfis: ['Administração', 'Diretoria'], nome: 'Auditoria' },
  { rota: '/motorista/viagem', perfis: ['Motorista'], nome: 'Minha viagem' },
];

export function frameDaRota(rota: string, perfil: Perfil): string {
  const doPerfil = FRAMES.find((item) => item.rota === rota && item.perfis.includes(perfil));
  return doPerfil?.nome ?? FRAMES.find((item) => item.rota === rota)?.nome ?? rota;
}
