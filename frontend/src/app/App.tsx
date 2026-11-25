import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { lazy, Suspense } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router';
import { AuthProvider } from '../auth/AuthProvider';
import { useAuth } from '../auth/contexto';
import { Guarda } from '../auth/Guarda';
import { Casca } from '../casca/Casca';
import { PainelDiagnostico } from '../diagnostico/Painel';
import { Construcao } from '../paginas/Construcao';
import { ErroDaRota, TelaErro } from '../paginas/Erro';
import { ConfirmarSenha, RecuperarSenha } from '../paginas/RecuperarSenha';
import { Dashboard } from '../paginas/Dashboard';
import { Inicio } from '../paginas/Inicio';
import { Login } from '../paginas/Login';
import { MinhaConta } from '../paginas/MinhaConta';
import { Notificacoes } from '../paginas/Notificacoes';
import { SemPermissao } from '../paginas/SemPermissao';
import { MinhaViagem } from '../paginas/MinhaViagem';
import { Viagens } from '../paginas/Viagens';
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
    rota !== '/dashboard',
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
                path="/viagens"
                element={
                  <Guarda>
                    <Viagens />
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
