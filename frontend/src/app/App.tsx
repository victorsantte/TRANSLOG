import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { lazy, Suspense } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router';
import { AuthProvider } from '../auth/AuthProvider';
import { useAuth } from '../auth/contexto';
import { Guarda } from '../auth/Guarda';
import { Casca } from '../casca/Casca';
import { PainelDiagnostico } from '../diagnostico/Painel';
import { Auditoria } from '../paginas/Auditoria';
import { Faturamento, Faturamentos } from '../paginas/Faturamento';
import { Lancamentos } from '../paginas/Lancamentos';
import { Relatorios } from '../paginas/Relatorios';
import { ClienteDetalhe } from '../paginas/Cliente';
import { Clientes, NovoCliente } from '../paginas/Clientes';
import { Construcao } from '../paginas/Construcao';
import { ErroDaRota, TelaErro } from '../paginas/Erro';
import { ConfirmarSenha, RecuperarSenha } from '../paginas/RecuperarSenha';
import { Dashboard } from '../paginas/Dashboard';
import { Inicio } from '../paginas/Inicio';
import { Login } from '../paginas/Login';
import { Armazem } from '../paginas/Armazem';
import { Ordens, NovaOrdem, Pecas, PlanosManutencao } from '../paginas/Manutencao';
import { Pedido } from '../paginas/Pedido';
import { NovoPedido, Pedidos } from '../paginas/Pedidos';
import { MeusDados, Motorista, Motoristas } from '../paginas/Motoristas';
import { MinhaConta } from '../paginas/MinhaConta';
import { Notificacoes } from '../paginas/Notificacoes';
import { SemPermissao } from '../paginas/SemPermissao';
import { TabelaFrete } from '../paginas/TabelaFrete';
import { Estrutura } from '../paginas/Estrutura';
import { Usuarios } from '../paginas/Usuarios';
import { Veiculo } from '../paginas/Veiculo';
import { Veiculos } from '../paginas/Veiculos';
import { EntregaConcluida, EntregaConfirmar, EntregaDetalhe } from '../paginas/Entrega';
import { MinhaViagem } from '../paginas/MinhaViagem';
import { CustosViagem, MontarViagem, ViagemDetalhe, ViagemRoteiro } from '../paginas/Viagem';
import { CiotVale } from '../paginas/CiotVale';
import { DocumentosFiscais } from '../paginas/DocumentosFiscais';
import { EspelhoFiscal } from '../paginas/Espelho';
import { Sla } from '../paginas/Sla';
import { Viagens } from '../paginas/Viagens';
import { Custos } from '../paginas/Custos';
import { frameDaRota } from '../permissoes/frames';
import { MENU, PERFIS, ROTA_INICIAL, type Perfil } from '../permissoes/menus';

const FundacaoDev = import.meta.env.DEV
  ? lazy(() => import('../paginas/FundacaoDev').then((modulo) => ({ default: modulo.FundacaoDev })))
  : null;

const cliente = new QueryClient();
const rotas = [...new Set(MENU.map((item) => item.rota))].filter(
  (rota) =>
    rota !== '/inicio' &&
    rota !== '/viagens' &&
    rota !== '/motorista/viagem' &&
    rota !== '/dashboard' &&
    rota !== '/setores' &&
    rota !== '/estabelecimentos' &&
    rota !== '/usuarios' &&
    rota !== '/auditoria' &&
    rota !== '/clientes' &&
    rota !== '/veiculos' &&
    rota !== '/manutencao/ordens' &&
    rota !== '/motoristas' &&
    rota !== '/pedidos' &&
    rota !== '/sla' &&
    rota !== '/armazem/posicoes' &&
    rota !== '/faturamento' &&
    rota !== '/lancamentos' &&
    rota !== '/relatorios' &&
    rota !== '/fiscal/documentos' &&
    rota !== '/financeiro/custos',
);

function perfisDaRota(rota: string): Perfil[] {
  const item = MENU.find((entrada) => entrada.rota === rota);
  if (!item) return [];
  return PERFIS.filter((perfil) => item.acesso[perfil]);
}

function Raiz() {
  const { sessao, carregando } = useAuth();
  if (carregando) return null;
  if (!sessao) return <Navigate to="/login" replace />;
  return <Navigate to={ROTA_INICIAL[sessao.perfil]} replace />;
}

function PaginaEmConstrucao({ rota }: { rota: string }) {
  const { sessao } = useAuth();
  const titulo = sessao ? frameDaRota(rota, sessao.perfil) : rota;
  return <Construcao titulo={titulo} />;
}

export function App() {
  return (
    <QueryClientProvider client={cliente}>
      <BrowserRouter>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<Login />} />
            <Route path="/recuperar-senha" element={<RecuperarSenha />} />
            <Route path="/recuperar-senha/confirmar" element={<ConfirmarSenha />} />
            {FundacaoDev ? (
              <Route
                path="/_dev/componentes"
                element={
                  <Suspense fallback={null}>
                    <FundacaoDev />
                  </Suspense>
                }
              />
            ) : null}
            <Route element={<Casca />} errorElement={<ErroDaRota />}>
              <Route path="/" element={<Raiz />} />
              <Route
                path="/inicio"
                element={
                  <Guarda perfis={['Operacional']}>
                    <Inicio />
                  </Guarda>
                }
              />
              <Route
                path="/dashboard"
                element={
                  <Guarda>
                    <Dashboard />
                  </Guarda>
                }
              />
              <Route
                path="/notificacoes"
                element={
                  <Guarda>
                    <Notificacoes />
                  </Guarda>
                }
              />
              <Route
                path="/minha-conta"
                element={
                  <Guarda>
                    <MinhaConta />
                  </Guarda>
                }
              />
              <Route
                path="/sem-permissao"
                element={
                  <Guarda>
                    <SemPermissao />
                  </Guarda>
                }
              />
              <Route
                path="/erro"
                element={
                  <Guarda>
                    <TelaErro />
                  </Guarda>
                }
              />
              <Route
                path="/setores"
                element={
                  <Guarda perfis={['Administração']}>
                    <Estrutura key="setores" recurso="setores" />
                  </Guarda>
                }
              />
              <Route
                path="/estabelecimentos"
                element={
                  <Guarda perfis={['Administração']}>
                    <Estrutura key="estabelecimentos" recurso="estabelecimentos" />
                  </Guarda>
                }
              />
              <Route
                path="/usuarios"
                element={
                  <Guarda perfis={['Administração']}>
                    <Usuarios />
                  </Guarda>
                }
              />
              <Route
                path="/auditoria"
                element={
                  <Guarda perfis={['Administração', 'Diretoria']}>
                    <Auditoria />
                  </Guarda>
                }
              />
              <Route
                path="/clientes"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria', 'Gestão']}>
                    <Clientes />
                  </Guarda>
                }
              />
              <Route
                path="/clientes/novo"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria', 'Gestão']}>
                    <NovoCliente />
                  </Guarda>
                }
              />
              <Route
                path="/clientes/:id"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria', 'Gestão']}>
                    <ClienteDetalhe aba="dados" />
                  </Guarda>
                }
              />
              <Route
                path="/clientes/:id/contatos"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria', 'Gestão']}>
                    <ClienteDetalhe aba="contatos" />
                  </Guarda>
                }
              />
              <Route
                path="/clientes/:id/contratos"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria', 'Gestão']}>
                    <ClienteDetalhe aba="contratos" />
                  </Guarda>
                }
              />
              <Route
                path="/clientes/:id/frete"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria', 'Gestão']}>
                    <ClienteDetalhe aba="frete" />
                  </Guarda>
                }
              />
              <Route
                path="/clientes/:id/frete/:idContrato/:idTabela"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria', 'Gestão']}>
                    <TabelaFrete />
                  </Guarda>
                }
              />
              <Route
                path="/veiculos"
                element={
                  <Guarda perfis={['Gestão', 'Manutenção']}>
                    <Veiculos />
                  </Guarda>
                }
              />
              <Route
                path="/veiculos/:id"
                element={
                  <Guarda perfis={['Gestão', 'Manutenção']}>
                    <Veiculo aba="documentos" />
                  </Guarda>
                }
              />
              <Route
                path="/veiculos/:id/manutencao"
                element={
                  <Guarda perfis={['Gestão', 'Manutenção']}>
                    <Veiculo aba="manutencao" />
                  </Guarda>
                }
              />
              <Route
                path="/manutencao/planos"
                element={
                  <Guarda perfis={['Manutenção']}>
                    <PlanosManutencao />
                  </Guarda>
                }
              />
              <Route
                path="/manutencao/ordens"
                element={
                  <Guarda perfis={['Manutenção']}>
                    <Ordens />
                  </Guarda>
                }
              />
              <Route
                path="/manutencao/ordens/nova"
                element={
                  <Guarda perfis={['Manutenção']}>
                    <NovaOrdem />
                  </Guarda>
                }
              />
              <Route
                path="/manutencao/pecas"
                element={
                  <Guarda perfis={['Manutenção']}>
                    <Pecas />
                  </Guarda>
                }
              />
              <Route
                path="/motoristas"
                element={
                  <Guarda perfis={['Operacional', 'Administração']}>
                    <Motoristas />
                  </Guarda>
                }
              />
              <Route
                path="/motoristas/:id"
                element={
                  <Guarda perfis={['Operacional', 'Administração']}>
                    <Motorista aba="dados" />
                  </Guarda>
                }
              />
              <Route
                path="/motoristas/:id/jornada"
                element={
                  <Guarda perfis={['Operacional', 'Administração']}>
                    <Motorista aba="jornada" />
                  </Guarda>
                }
              />
              <Route
                path="/meus-dados"
                element={
                  <Guarda perfis={['Motorista']}>
                    <MeusDados />
                  </Guarda>
                }
              />
              <Route
                path="/sla"
                element={
                  <Guarda perfis={['Operacional', 'Gestão']}>
                    <Sla />
                  </Guarda>
                }
              />
              <Route
                path="/pedidos"
                element={
                  <Guarda perfis={['Operacional', 'Gestão']}>
                    <Pedidos />
                  </Guarda>
                }
              />
              <Route
                path="/pedidos/novo"
                element={
                  <Guarda perfis={['Operacional', 'Gestão']}>
                    <NovoPedido />
                  </Guarda>
                }
              />
              <Route
                path="/pedidos/:id"
                element={
                  <Guarda perfis={['Operacional', 'Gestão']}>
                    <Pedido />
                  </Guarda>
                }
              />
              <Route
                path="/armazem/posicoes"
                element={
                  <Guarda perfis={['Operacional', 'Gestão']}>
                    <Armazem aba="posicoes" />
                  </Guarda>
                }
              />
              <Route
                path="/armazem/lotes"
                element={
                  <Guarda perfis={['Operacional', 'Gestão']}>
                    <Armazem aba="lotes" />
                  </Guarda>
                }
              />
              <Route
                path="/armazem/avarias"
                element={
                  <Guarda perfis={['Operacional', 'Gestão']}>
                    <Armazem aba="avarias" />
                  </Guarda>
                }
              />
              <Route
                path="/faturamento"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria']}>
                    <Faturamentos />
                  </Guarda>
                }
              />
              <Route
                path="/faturamento/:id"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria']}>
                    <Faturamento />
                  </Guarda>
                }
              />
              <Route
                path="/lancamentos"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria']}>
                    <Lancamentos />
                  </Guarda>
                }
              />
              <Route
                path="/relatorios"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria', 'Gestão']}>
                    <Relatorios />
                  </Guarda>
                }
              />
              <Route
                path="/viagens"
                element={
                  <Guarda perfis={PERFIS.filter((perfil) => perfil !== 'Motorista')}>
                    <Viagens />
                  </Guarda>
                }
              />
              <Route
                path="/viagens/montar"
                element={
                  <Guarda perfis={['Operacional']}>
                    <MontarViagem />
                  </Guarda>
                }
              />
              <Route
                path="/viagens/:id"
                element={
                  <Guarda>
                    <ViagemDetalhe />
                  </Guarda>
                }
              />
              <Route
                path="/viagens/:id/roteiro"
                element={
                  <Guarda>
                    <ViagemRoteiro />
                  </Guarda>
                }
              />
              <Route
                path="/fiscal/espelho/:viagemId"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria']}>
                    <EspelhoFiscal />
                  </Guarda>
                }
              />
              <Route
                path="/fiscal/documentos"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria']}>
                    <DocumentosFiscais />
                  </Guarda>
                }
              />
              <Route
                path="/fiscal/ciot/:viagemId"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria']}>
                    <CiotVale />
                  </Guarda>
                }
              />
              <Route
                path="/viagens/:id/custos"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria']}>
                    <CustosViagem />
                  </Guarda>
                }
              />
              <Route
                path="/financeiro/custos"
                element={
                  <Guarda perfis={['Financeiro', 'Diretoria']}>
                    <Custos />
                  </Guarda>
                }
              />
              <Route
                path="/motorista/viagem"
                element={
                  <Guarda perfis={['Motorista']}>
                    <MinhaViagem />
                  </Guarda>
                }
              />
              <Route
                path="/motorista/entrega/:id"
                element={
                  <Guarda perfis={['Motorista']}>
                    <EntregaDetalhe />
                  </Guarda>
                }
              />
              <Route
                path="/motorista/entrega/:id/confirmar"
                element={
                  <Guarda perfis={['Motorista']}>
                    <EntregaConfirmar />
                  </Guarda>
                }
              />
              <Route
                path="/motorista/entrega/:id/concluida"
                element={
                  <Guarda perfis={['Motorista']}>
                    <EntregaConcluida />
                  </Guarda>
                }
              />
              {rotas.map((rota) => (
                <Route
                  key={rota}
                  path={rota}
                  element={
                    <Guarda perfis={perfisDaRota(rota)}>
                      <PaginaEmConstrucao rota={rota} />
                    </Guarda>
                  }
                />
              ))}
            </Route>
          </Routes>
          <PainelDiagnostico />
        </AuthProvider>
      </BrowserRouter>
    </QueryClientProvider>
  );
}
