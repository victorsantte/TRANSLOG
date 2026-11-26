import { useState } from 'react';
import { useNavigate } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api } from '../api/cliente';
import { serializarConsulta } from '../api/pagina';
import { Botao } from '../componentes/Botao';
import { Chip } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const TAMANHO = 20;

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-2421
export function Veiculos() {
  const navegar = useNavigate();
  const [pagina, setPagina] = useState(0);
  const [busca, setBusca] = useState('');
  const consulta = useQuery({
    queryKey: ['veiculos', pagina],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/veiculos', {
        params: { query: { pageable: { page: pagina, size: TAMANHO } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('veiculos');
      return data;
    },
  });
  if (consulta.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os veículos." />
    );
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível listar os veículos." />;
  const termo = busca.trim().toLowerCase();
  const linhas = consulta.data.content.filter((item) =>
    `${item.placa ?? ''} ${item.modelo ?? ''}`.toLowerCase().includes(termo),
  );
  const meta = consulta.data.page;
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Veículos</h1>
          <p className={estilos.apoio}>Frota disponível, em viagem, bloqueada e em manutenção</p>
        </div>
      </header>
      <label>
        Buscar
        <input
          value={busca}
          placeholder="Placa ou modelo"
          data-acao="veiculo.buscar"
          onChange={(evento) => setBusca(evento.target.value)}
        />
      </label>
      {linhas.length === 0 ? (
        <EstadoTabela
          estado="Vazio"
          titulo="Nenhum veículo"
          mensagem="A página não tem este filtro."
        />
      ) : (
        <table className={estilos.tabela}>
          <thead>
            <tr>
              <th>Placa</th>
              <th>Marca</th>
              <th>Modelo</th>
              <th>Tipo</th>
              <th>Km</th>
              <th>Status</th>
              <th>Ações</th>
            </tr>
          </thead>
          <tbody>
            {linhas.map((item) => (
              <tr key={item.id}>
                <td>{item.placa}</td>
                <td>{item.marca}</td>
                <td>{item.modelo}</td>
                <td>{item.tipo}</td>
                <td>{item.kmAtual ?? '—'}</td>
                <td>
                  <Chip
                    texto={item.status ?? '—'}
                    tom={
                      item.status === 'BLOQUEADO' || item.status === 'INATIVO'
                        ? 'critico'
                        : 'neutro'
                    }
                    icone={<Icone nome={item.status === 'DISPONIVEL' ? 'check' : 'alerta'} />}
                  />
                </td>
                <td>
                  <Botao
                    acao={`veiculo.abrir.${item.id}`}
                    tipo="Secundário"
                    onClick={() => void navegar(`/veiculos/${item.id}`)}
                  >
                    Abrir
                  </Botao>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <Paginacao
        pagina={pagina + 1}
        total={Math.max(meta.totalPages, 1)}
        onIr={(proxima) => setPagina(proxima - 1)}
      />
    </section>
  );
}
