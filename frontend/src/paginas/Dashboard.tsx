import { useEffect } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router';
import { api } from '../api/cliente';
import { useAuth } from '../auth/contexto';
import { CardKpi } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { TelaErro } from './Erro';
import estilos from './Dashboard.module.css';

const ROTULOS: Record<string, string> = {
  ociosidade_frota: 'Ociosidade da frota',
  otif: 'OTIF',
  rentabilidade_por_rota: 'Rentabilidade por rota',
};

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=36-1628
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=42-3218
export function Dashboard() {
  const { sessao } = useAuth();
  const navegar = useNavigate();
  const consulta = useQuery({
    queryKey: ['dashboard'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/dashboard');
      if (response.status === 403) return { proibido: true as const };
      if (!response.ok || !data) throw new Error('dashboard');
      return { proibido: false as const, dados: data };
    },
  });

  useEffect(() => {
    if (consulta.data?.proibido) void navegar('/inicio', { replace: true });
  }, [consulta.data, navegar]);

  if (consulta.isPending || consulta.data?.proibido) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Abrindo o dashboard." />;
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível abrir o dashboard." />;

  const indicadores = consulta.data.dados.indicadores ?? {};
  const financeiro = sessao?.permissoes.includes('RELATORIO_FINANCEIRO') ?? false;
  const chaves = Object.keys(indicadores).filter(
    (chave) => chave !== 'rentabilidade_por_rota' || financeiro,
  );
  const status = consulta.data.dados.viagensPorStatus ?? {};

  return (
    <section className={estilos.pagina}>
      <h1>Dashboard</h1>
      <p>
        {consulta.data.dados.inicio} a {consulta.data.dados.fim}
      </p>
      <div className={estilos.grades}>
        {chaves.map((chave) => (
          <CardKpi
            key={chave}
            rotulo={ROTULOS[chave] ?? 'Indisponível'}
            icone="grafico"
            valor={String(indicadores[chave])}
          />
        ))}
        {!('ociosidade_frota' in indicadores) ? (
          <CardKpi rotulo="Ociosidade da frota" icone="grafico" valor="Indisponível" />
        ) : null}
        {!('otif' in indicadores) ? (
          <CardKpi rotulo="OTIF" icone="grafico" valor="Indisponível" />
        ) : null}
      </div>
      <h2>Viagens por status</h2>
      <ul>
        {Object.entries(status).map(([nome, total]) => (
          <li key={nome}>
            {nome}: {total}
          </li>
        ))}
      </ul>
    </section>
  );
}
