import { useState } from 'react';
import { Link } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api } from '../api/cliente';
import { ChipEstado } from '../componentes/ChipEstado';
import { EstadoVazio } from '../componentes/EstadoVazio';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { SemPermissao } from './SemPermissao';
import { TelaErro } from './Erro';
import { formatarSaida, rotuloStatus } from './statusViagem';
import estilos from './Custos.module.css';

const TAMANHO = 20;

export function Custos() {
  const [pagina, setPagina] = useState(0);
  const [busca, setBusca] = useState('');
  const consulta = useQuery({
    queryKey: ['viagens', pagina],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/viagens', {
        params: { query: { pageable: { page: pagina, size: TAMANHO } } },
        querySerializer: (query) => {
          const bruto = query as { pageable?: { page?: number; size?: number } };
          const indice = bruto.pageable?.page ?? 0;
          const tamanho = bruto.pageable?.size ?? TAMANHO;
          return `page=${indice}&size=${tamanho}`;
        },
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
  const termo = busca.trim().toLowerCase();
  const visiveis = termo
    ? lista.filter((viagem) =>
        [viagem.codigoViagem, viagem.veiculo?.placa, viagem.motorista?.nome].some((campo) =>
          (campo ?? '').toLowerCase().includes(termo),
        ),
      )
    : lista;

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Custos da viagem</h1>
          <p>Selecione a viagem para lançar e consultar os custos.</p>
        </div>
      </header>
      <div className={estilos.ferramentas}>
        <label>
          Buscar viagem
          <input
            type="text"
            data-acao="viagem.buscar-custos"
            placeholder="Código, veículo ou motorista"
            value={busca}
            onChange={(evento) => setBusca(evento.target.value)}
          />
        </label>
      </div>
      {visiveis.length === 0 ? (
        <EstadoVazio
          icone="caminhao"
          titulo="Nenhuma viagem"
          descricao={termo ? 'Nenhuma viagem corresponde à busca.' : 'Não há viagens para mostrar.'}
        />
      ) : (
        <div className={estilos.rolagem}>
          <table className={estilos.tabela}>
            <thead>
              <tr>
                <th>Código</th>
                <th>Veículo</th>
                <th>Motorista</th>
                <th>Saída prevista</th>
                <th>Status</th>
                <th>Custos</th>
              </tr>
            </thead>
            <tbody>
              {visiveis.map((viagem) => (
                <tr key={viagem.id ?? viagem.codigoViagem}>
                  <td>{viagem.codigoViagem ?? '—'}</td>
                  <td>{viagem.veiculo?.placa ?? '—'}</td>
                  <td>{viagem.motorista?.nome ?? '—'}</td>
                  <td>{formatarSaida(viagem.dataSaidaPrevista)}</td>
                  <td>
                    {viagem.status ? (
                      <ChipEstado dominio="Viagem" estado={rotuloStatus(viagem.status)} />
                    ) : (
                      '—'
                    )}
                  </td>
                  <td>
                    {viagem.id ? (
                      <Link to={`/viagens/${viagem.id}/custos`} data-acao="viagem.abrir-custos">
                        Ver custos
                      </Link>
                    ) : (
                      '—'
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <Paginacao pagina={pagina + 1} total={total} onIr={(proxima) => setPagina(proxima - 1)} />
    </section>
  );
}
