import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { serializarConsulta } from '../api/pagina';
import { usePode } from '../auth/pode';
import { Botao } from '../componentes/Botao';
import { ChipEstado } from '../componentes/ChipEstado';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { formatarData } from './comercial';
import { ROTULO_FATURA, formatarMoeda } from './financeiro';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const TAMANHO = 20;

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-3984
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=85-4176
export function Faturamentos() {
  const [pagina, setPagina] = useState(0);
  const lista = useQuery({
    queryKey: ['faturamentos', pagina],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/faturamentos', {
        params: { query: { pageable: { page: pagina, size: TAMANHO } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('faturamentos');
      return data;
    },
  });
  const clientes = useQuery({
    queryKey: ['clientes', 'nomes'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/clientes', {
        params: { query: { pageable: { page: 0, size: 100 } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('clientes');
      return data.content;
    },
  });
  if (lista.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os faturamentos." />
    );
  }
  if (lista.isError) return <TelaErro mensagem="Não foi possível listar os faturamentos." />;
  const nomes = new Map((clientes.data ?? []).map((item) => [item.id, item.razaoSocial]));
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Faturamento</h1>
          <p className={estilos.apoio}>Um faturamento por cliente da viagem concluída</p>
        </div>
      </header>
      <p>Não há seleção de pedidos elegíveis. O faturamento nasce quando a viagem é concluída.</p>
      {lista.data.content.length === 0 ? (
        <EstadoTabela
          estado="Vazio"
          titulo="Nenhum faturamento"
          mensagem="A consulta não trouxe linhas."
        />
      ) : (
        <table className={estilos.tabela}>
          <thead>
            <tr>
              <th>Número</th>
              <th>Cliente</th>
              <th>Viagem</th>
              <th>Valor total</th>
              <th>Status</th>
              <th>Ações</th>
            </tr>
          </thead>
          <tbody>
            {lista.data.content.map((item) => (
              <tr key={item.id}>
                <td>{item.numero}</td>
                <td>{nomes.get(item.idCliente) ?? 'indisponível'}</td>
                <td>{item.codigoViagem}</td>
                <td>{formatarMoeda(item.valorTotal)}</td>
                <td>
                  {item.status ? (
                    <ChipEstado dominio="Faturamento" estado={ROTULO_FATURA[item.status]} />
                  ) : null}
                </td>
                <td>
                  <Link to={`/faturamento/${item.id}`} data-acao="fatura.abrir">
                    Abrir
                  </Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <Paginacao
        pagina={lista.data.page.number}
        total={lista.data.page.totalPages}
        onIr={setPagina}
      />
    </section>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-4260
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=85-4759
export function Faturamento() {
  const { id = '' } = useParams();
  const navegar = useNavigate();
  const cache = useQueryClient();
  const podeEmitir = usePode('FATURAMENTO_EMITIR');
  const [erro, setErro] = useState('');
  const fatura = useQuery({
    queryKey: ['faturamento', id],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/faturamentos/{id}', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw new Error('faturamento');
      return data;
    },
  });
  async function cancelar() {
    const { response } = await api.POST('/api/v1/faturamentos/{id}/cancelar', {
      params: { path: { id } },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    await cache.invalidateQueries({ queryKey: ['faturamento', id] });
    await navegar('/faturamento');
  }
  if (fatura.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando o faturamento." />
    );
  }
  if (fatura.isError) return <TelaErro mensagem="Não foi possível abrir o faturamento." />;
  const item = fatura.data;
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Faturamento</h1>
          <p className={estilos.apoio}>{item.numero}</p>
        </div>
        {podeEmitir && item.status !== 'CANCELADO' ? (
          <Botao acao="fatura.cancelar" tipo="Perigo" onClick={() => void cancelar()}>
            Cancelar
          </Botao>
        ) : null}
      </header>
      <Link to="/faturamento" data-acao="fatura.voltar">
        Faturamentos
      </Link>
      {item.status ? (
        <ChipEstado dominio="Faturamento" estado={ROTULO_FATURA[item.status]} />
      ) : null}
      <p>
        Viagem {item.codigoViagem}. Frete {formatarMoeda(item.valorFrete)}. Multa de SLA{' '}
        {formatarMoeda(item.valorMultaSla)}. Total {formatarMoeda(item.valorTotal)}.
      </p>
      <p>Emissão {formatarData(item.dataEmissao)}</p>
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Descrição</th>
            <th>Frete</th>
          </tr>
        </thead>
        <tbody>
          {(item.itens ?? []).map((linha) => (
            <tr key={`${linha.idPedido}-${linha.descricao}`}>
              <td>{linha.descricao}</td>
              <td>{formatarMoeda(linha.valorFrete)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
    </section>
  );
}
