import { useState } from 'react';
import { useNavigate } from 'react-router';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { serializarConsulta } from '../api/pagina';
import { Botao } from '../componentes/Botao';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const TAMANHO = 20;

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-4341
export function PlanosManutencao() {
  const veiculos = useQuery({
    queryKey: ['veiculos', 'planos'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/veiculos', {
        params: { query: { pageable: { page: 0, size: 20 } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('veiculos');
      const planos = await Promise.all(
        data.content.map(async (veiculo) => {
          if (!veiculo.id) return [];
          const resposta = await api.GET('/api/v1/veiculos/{id}/planos', {
            params: { path: { id: veiculo.id } },
          });
          return (resposta.data ?? []).map((plano) => ({ ...plano, placa: veiculo.placa }));
        }),
      );
      return planos.flat();
    },
  });
  if (veiculos.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os planos." />;
  }
  if (veiculos.isError) return <TelaErro mensagem="Não foi possível listar os planos." />;
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Planos preventivos</h1>
          <p className={estilos.apoio}>O plano novo fica no detalhe do veículo.</p>
        </div>
      </header>
      {veiculos.data.length === 0 ? <p>Nenhum plano.</p> : null}
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Veículo</th>
            <th>Descrição</th>
            <th>Critério</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {veiculos.data.map((plano) => (
            <tr key={plano.id}>
              <td>{plano.placa}</td>
              <td>{plano.descricao}</td>
              <td>{plano.criterio}</td>
              <td>{plano.status}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-4621
export function Ordens() {
  const navegar = useNavigate();
  const [pagina, setPagina] = useState(0);
  const consulta = useQuery({
    queryKey: ['ordens', pagina],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/ordens-servico', {
        params: { query: { pageable: { page: pagina, size: TAMANHO } } },
        querySerializer: serializarConsulta,
      });
      if (response.status === 403) return { proibido: true as const };
      if (!response.ok || !data) throw new Error('ordens');
      return { proibido: false as const, dados: data };
    },
  });
  if (consulta.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando as ordens." />;
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível listar as ordens." />;
  if (consulta.data.proibido)
    return <TelaErro mensagem="Sem permissão para as ordens de serviço." />;
  const meta = consulta.data.dados.page;
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Ordens de serviço</h1>
        </div>
        <div className={estilos.acoes}>
          <Botao
            acao="manutencao.planos"
            tipo="Secundário"
            onClick={() => void navegar('/manutencao/planos')}
          >
            Planos
          </Botao>
          <Botao
            acao="manutencao.pecas"
            tipo="Secundário"
            onClick={() => void navegar('/manutencao/pecas')}
          >
            Peças
          </Botao>
          <Botao acao="ordem.nova" onClick={() => void navegar('/manutencao/ordens/nova')}>
            Nova ordem
          </Botao>
        </div>
      </header>
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Número</th>
            <th>Tipo</th>
            <th>Descrição</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {consulta.data.dados.content.map((ordem) => (
            <tr key={ordem.id}>
              <td>{ordem.numeroOs}</td>
              <td>{ordem.tipo}</td>
              <td>{ordem.descricao}</td>
              <td>{ordem.status}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <Paginacao
        pagina={pagina + 1}
        total={Math.max(meta.totalPages, 1)}
        onIr={(n) => setPagina(n - 1)}
      />
    </section>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-4952
export function NovaOrdem() {
  const navegar = useNavigate();
  const cache = useQueryClient();
  const veiculos = useQuery({
    queryKey: ['veiculos', 0],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/veiculos', {
        params: { query: { pageable: { page: 0, size: 20 } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('veiculos');
      return data.content;
    },
  });
  const [veiculoId, setVeiculoId] = useState('');
  const [descricao, setDescricao] = useState('');
  const [tipo, setTipo] = useState<'CORRETIVA' | 'PREVENTIVA'>('CORRETIVA');
  const criar = useMutation({
    mutationFn: async () => {
      const { response } = await api.POST('/api/v1/ordens-servico', {
        body: { veiculoId, tipo, descricao, defeitoCritico: false },
      });
      if (!response.ok) throw await normalizarErro(response);
    },
    onSuccess: async () => {
      await cache.invalidateQueries({ queryKey: ['ordens'] });
      await navegar('/manutencao/ordens');
    },
  });
  return (
    <section className={estilos.pagina}>
      <h1>Nova ordem de serviço</h1>
      <form
        className={estilos.painel}
        onSubmit={(evento) => {
          evento.preventDefault();
          criar.mutate();
        }}
      >
        <label>
          Veículo
          <select
            value={veiculoId}
            data-acao="ordem.veiculo"
            onChange={(evento) => setVeiculoId(evento.target.value)}
          >
            <option value="">Selecione</option>
            {(veiculos.data ?? []).map((item) => (
              <option key={item.id} value={item.id}>
                {item.placa}
              </option>
            ))}
          </select>
        </label>
        <label>
          Tipo
          <select
            value={tipo}
            data-acao="ordem.tipo"
            onChange={(evento) =>
              setTipo(evento.target.value === 'PREVENTIVA' ? 'PREVENTIVA' : 'CORRETIVA')
            }
          >
            <option value="CORRETIVA">Corretiva</option>
            <option value="PREVENTIVA">Preventiva</option>
          </select>
        </label>
        <label>
          Descrição
          <input
            value={descricao}
            data-acao="ordem.descricao"
            onChange={(evento) => setDescricao(evento.target.value)}
          />
        </label>
        <Botao acao="ordem.salvar" type="submit">
          Abrir ordem
        </Botao>
      </form>
    </section>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-5231
export function Pecas() {
  const [pagina, setPagina] = useState(0);
  const consulta = useQuery({
    queryKey: ['pecas', pagina],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/pecas', {
        params: { query: { pageable: { page: pagina, size: TAMANHO } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('pecas');
      return data;
    },
  });
  if (consulta.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando as peças." />;
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível listar as peças." />;
  return (
    <section className={estilos.pagina}>
      <h1>Estoque de peças</h1>
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Código</th>
            <th>Descrição</th>
            <th>Categoria</th>
            <th>Estoque</th>
            <th>Mínimo</th>
          </tr>
        </thead>
        <tbody>
          {consulta.data.content.map((peca) => (
            <tr key={peca.id}>
              <td>{peca.codigo}</td>
              <td>{peca.descricao}</td>
              <td>{peca.categoria}</td>
              <td>{peca.quantidadeEstoque}</td>
              <td>{peca.estoqueMinimo}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <Paginacao
        pagina={pagina + 1}
        total={Math.max(consulta.data.page.totalPages, 1)}
        onIr={(n) => setPagina(n - 1)}
      />
    </section>
  );
}
