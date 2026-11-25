import { useQuery } from '@tanstack/react-query';
import { api } from '../api/cliente';
import { CardKpi } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { TelaErro } from './Erro';
import { rotuloStatus, type StatusViagem } from './statusViagem';
import estilos from './Dashboard.module.css';

const STATUS: StatusViagem[] = ['PLANEJADA', 'EM_ROTA', 'CONCLUIDA', 'CANCELADA'];

async function totalViagens(status: StatusViagem): Promise<number> {
  const { data, response } = await api.GET('/api/v1/viagens', {
    params: { query: { status, pageable: { page: 0, size: 1 } } },
    querySerializer: (query) => {
      const bruto = query as { status?: string; pageable?: { page?: number; size?: number } };
      return `status=${bruto.status}&page=0&size=1`;
    },
  });
  if (!response.ok || !data) throw new Error('viagens');
  return data.page.totalElements;
}

async function totalPedidos(status: 'EM_ROTA' | 'AGUARDANDO_CONSOLIDACAO'): Promise<number> {
  const { data, response } = await api.GET('/api/v1/pedidos', {
    params: { query: { status, pageable: { page: 0, size: 1 } } },
    querySerializer: (query) => {
      const bruto = query as { status?: string };
      return `status=${bruto.status}&page=0&size=1`;
    },
  });
  if (!response.ok || !data) throw new Error('pedidos');
  return data.page.totalElements;
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=36-3031
export function Inicio() {
  const consulta = useQuery({
    queryKey: ['inicio'],
    queryFn: async () => {
      const viagens = await Promise.all(STATUS.map((status) => totalViagens(status)));
      const emRota = await totalPedidos('EM_ROTA');
      const aguardando = await totalPedidos('AGUARDANDO_CONSOLIDACAO');
      const { data, response } = await api.GET('/api/v1/notificacoes/nao-lidas');
      if (!response.ok) throw new Error('notificacoes');
      return {
        viagens: STATUS.map((status, indice) => ({ status, total: viagens[indice] ?? 0 })),
        emRota,
        aguardando,
        naoLidas: data?.naoLidas ?? 0,
      };
    },
  });

  if (consulta.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Montando o início." />;
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível abrir o início." />;

  const maior = Math.max(1, ...consulta.data.viagens.map((item) => item.total));

  return (
    <section className={estilos.pagina}>
      <h1>Início</h1>
      <div className={estilos.grades}>
        <CardKpi rotulo="Pedidos em rota" icone="pacote" valor={String(consulta.data.emRota)} />
        <CardKpi
          rotulo="Aguardando consolidação"
          icone="relogio"
          valor={String(consulta.data.aguardando)}
        />
        <CardKpi rotulo="Não lidas" icone="alerta" valor={String(consulta.data.naoLidas)} />
      </div>
      <h2>Viagens por status</h2>
      <ul className={estilos.barras}>
        {consulta.data.viagens.map((item) => (
          <li key={item.status}>
            <span>{rotuloStatus(item.status)}</span>
            <span
              className={estilos.barra}
              style={{ width: `${Math.round((item.total / maior) * 100)}%` }}
            />
            <strong>{item.total}</strong>
          </li>
        ))}
      </ul>
    </section>
  );
}
