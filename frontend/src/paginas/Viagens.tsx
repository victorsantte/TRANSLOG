import { serializarConsulta } from '../api/pagina';
import { paginas, type Dados } from './operacoes';
import { useState } from 'react';
import { Link } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api } from '../api/cliente';
import { usePode } from '../auth/pode';
import { ChipEstado } from '../componentes/ChipEstado';
import { EstadoVazio } from '../componentes/EstadoVazio';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { SemPermissao } from './SemPermissao';
import { TelaErro } from './Erro';
import { formatarSaida, rotuloStatus } from './statusViagem';
import estilos from './Viagens.module.css';

const TAMANHO = 20;

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-1808
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-2501
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=80-3371
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=124-4039
export function Viagens() {
  const [pagina, setPagina] = useState(0);
  const [filtro, F] = useState<{
    status?: 'PLANEJADA' | 'EM_ROTA' | 'CANCELADA' | 'CONCLUIDA';
    de?: string;
    ate?: string;
    motoristaId?: string;
    idCliente?: number;
  }>({});
  const podeGerir = usePode('VIAGEM_GERENCIAR');
  const clientes = useQuery({
    queryKey: ['clientes-filtro'],
    queryFn: () => paginas<Dados<'ClienteResumo'>>('clientes'),
  });
  const motoristas = useQuery({
    queryKey: ['motoristas-filtro'],
    enabled: podeGerir,
    queryFn: () => paginas<Dados<'MotoristaResumo'>>('motoristas'),
  });
  const consulta = useQuery({
    queryKey: ['viagens', pagina, filtro],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/viagens', {
        params: { query: { ...filtro, pageable: { page: pagina, size: TAMANHO } } },
        querySerializer: serializarConsulta,
      });
      if (response.status === 403) return { proibido: true as const };
      if (!response.ok || !data) throw new Error('Não foi possível listar as viagens');
      return { proibido: false as const, dados: data };
    },
  });

  if (consulta.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando as viagens." />;
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível listar as viagens." />;
  if (consulta.data.proibido) return <SemPermissao />;

  const lista = consulta.data.dados.content;
  const meta = consulta.data.dados.page;
  const total = Math.max(meta.totalPages, 1);

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Viagens</h1>
          <p>Consulte as viagens por período de saída, situação, cliente ou motorista.</p>
        </div>
        {podeGerir ? (
          <Link to="/viagens/montar" data-acao="viagem.montar">
            Montar viagem
          </Link>
        ) : null}
      </header>
      <form
        key={JSON.stringify(filtro)}
        className="tl-grade"
        onSubmit={(e) => {
          e.preventDefault();
          const d = new FormData(e.currentTarget);
          setPagina(0);
          F({
            status: (String(d.get('status') || '') as typeof filtro.status) || undefined,
            de: String(d.get('de') || '') || undefined,
            ate: String(d.get('ate') || '') || undefined,
            idCliente: Number(d.get('cliente')) || undefined,
            motoristaId: String(d.get('motorista') || '') || undefined,
          });
        }}
      >
        <label>
          Situação
          <select name="status" defaultValue={filtro.status}>
            <option value="">Todas</option>
            <option value="PLANEJADA">Planejada</option>
            <option value="EM_ROTA">Em rota</option>
            <option value="CONCLUIDA">Concluída</option>
            <option value="CANCELADA">Cancelada</option>
          </select>
        </label>
        <label>
          De
          <input name="de" type="date" defaultValue={filtro.de} />
        </label>
        <label>
          Até
          <input name="ate" type="date" defaultValue={filtro.ate} />
        </label>
        <label>
          Cliente
          <select name="cliente" defaultValue={filtro.idCliente}>
            <option value="">Todos</option>
            {clientes.data?.map((c) => (
              <option key={c.id} value={c.id}>
                {c.razaoSocial}
              </option>
            ))}
          </select>
        </label>
        {podeGerir && (
          <label>
            Motorista
            <select name="motorista" defaultValue={filtro.motoristaId}>
              <option value="">Todos</option>
              {motoristas.data?.map((m) => (
                <option key={m.id} value={m.id}>
                  {m.nome}
                </option>
              ))}
            </select>
          </label>
        )}
        <button className="tl-botao">Filtrar viagens</button>
        <button
          className="tl-botao"
          type="button"
          onClick={() => {
            setPagina(0);
            F({});
          }}
        >
          Limpar filtros
        </button>
      </form>
      {lista.length === 0 ? (
        <EstadoVazio
          icone="caminhao"
          titulo="Nenhuma viagem"
          descricao="Não há viagens para mostrar."
        />
      ) : (
        <table className={estilos.tabela}>
          <thead>
            <tr>
              <th>Código</th>
              <th>Veículo</th>
              <th>Motorista</th>
              <th>Saída prevista</th>
              <th>Pedidos</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {lista.map((viagem) => (
              <tr key={viagem.id ?? viagem.codigoViagem}>
                <td>
                  {viagem.id ? (
                    <Link to={`/viagens/${viagem.id}`} data-acao="viagem.abrir">
                      {viagem.codigoViagem ?? '—'}
                    </Link>
                  ) : (
                    (viagem.codigoViagem ?? '—')
                  )}
                </td>
                <td>{viagem.veiculo?.placa ?? '—'}</td>
                <td>{viagem.motorista?.nome ?? '—'}</td>
                <td>{formatarSaida(viagem.dataSaidaPrevista)}</td>
                <td>{viagem.quantidadePedidos ?? '—'}</td>
                <td>
                  {viagem.status ? (
                    <ChipEstado dominio="Viagem" estado={rotuloStatus(viagem.status)} />
                  ) : (
                    '—'
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <Paginacao pagina={pagina + 1} total={total} onIr={(proxima) => setPagina(proxima - 1)} />
    </section>
  );
}
