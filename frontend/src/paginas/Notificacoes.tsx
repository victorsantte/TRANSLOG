import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '../api/cliente';
import { ChipEstado } from '../componentes/ChipEstado';
import { EstadoVazio } from '../componentes/EstadoVazio';
import { EstadoTabela } from '../componentes/Tabela';
import { TelaErro } from './Erro';
import estilos from './Dashboard.module.css';

function severidade(valor: string | undefined): 'Info' | 'Alerta' | 'Crítico' {
  const texto = (valor ?? '').toLowerCase();
  if (texto.includes('crit')) return 'Crítico';
  if (texto.includes('alert')) return 'Alerta';
  return 'Info';
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=37-2197
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=37-2936
export function Notificacoes() {
  const cliente = useQueryClient();
  const consulta = useQuery({
    queryKey: ['notificacoes', 'lista'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/notificacoes', {
        params: { query: { pageable: { page: 0, size: 20 } } },
        querySerializer: () => 'page=0&size=20',
      });
      if (!response.ok || !data) throw new Error('notificacoes');
      return data.content;
    },
  });

  async function marcar(id: number) {
    const { response } = await api.POST('/api/v1/notificacoes/{id}/lida', {
      params: { path: { id } },
    });
    if (!response.ok) throw new Error('lida');
    await cliente.invalidateQueries({ queryKey: ['notificacoes'] });
  }

  if (consulta.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando as notificações." />
    );
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível abrir as notificações." />;
  if (consulta.data.length === 0) {
    return (
      <EstadoVazio
        icone="alerta"
        titulo="Nenhuma notificação"
        descricao="Não há avisos para mostrar."
      />
    );
  }

  return (
    <section className={estilos.pagina}>
      <h1>Notificações</h1>
      <ul className={estilos.barras}>
        {consulta.data.map((item) => (
          <li key={item.id}>
            <ChipEstado dominio="Notificação" estado={severidade(item.severidade)} />
            <div>
              <strong>{item.titulo}</strong>
              <p>{item.mensagem}</p>
            </div>
            {item.id != null && !item.lida ? (
              <button
                type="button"
                data-acao={`notificacao.lida.${item.id}`}
                onClick={() => {
                  if (item.id != null) void marcar(item.id);
                }}
              >
                Marcar como lida
              </button>
            ) : (
              <span>Lida</span>
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}
