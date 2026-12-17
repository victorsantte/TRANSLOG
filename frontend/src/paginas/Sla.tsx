import { useEffect, useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useSearchParams } from 'react-router';
import { URL_API, api } from '../api/cliente';
import { serializarConsulta } from '../api/pagina';
import { lerToken } from '../api/sessao';
import { BarraCapacidade } from '../componentes/BarraCapacidade';
import { Chip, ChipEstado } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { EstadoTabela } from '../componentes/Tabela';
import { TelaErro } from './Erro';
import {
  ROTULOS_SLA,
  comprovantesVisiveis,
  contarSla,
  dataLocal,
  emParalelo,
  filtraPedidos,
  montarTrilha,
  tempoRestante,
  type ComprovanteView,
  type EventoView,
  type OcorrenciaView,
  type SlaView,
  type StatusSla,
} from './regrasSla';
import estilos from './Sla.module.css';

const TAMANHO = 20;
const PARALELO = 5;
const STATUS = Object.keys(ROTULOS_SLA) as StatusSla[];

const LEGENDA = [
  { texto: 'ENTREGUE', tom: 'sucesso', icone: 'check' },
  { texto: 'ATRASO', tom: 'atencao', icone: 'relogio' },
  { texto: 'DEVOLUCAO', tom: 'atencao', icone: 'retorno' },
  { texto: 'AVARIA', tom: 'neutro', icone: 'alerta' },
] as const;

async function lerSla(pedidoId: string): Promise<SlaView | null> {
  const { data, response } = await api.GET('/api/v1/pedidos/{pedidoId}/sla', {
    params: { path: { pedidoId } },
  });
  if (response.status === 404) return null;
  if (!response.ok || !data) throw new Error('sla');
  return data;
}

async function lerTrilha(pedidoId: string): Promise<{
  eventos: EventoView[];
  ocorrencias: OcorrenciaView[];
}> {
  const eventos = await api.GET('/api/v1/pedidos/{pedidoId}/rastreamento', {
    params: { path: { pedidoId } },
  });
  const ocorrencias = await api.GET('/api/v1/pedidos/{pedidoId}/ocorrencias', {
    params: { path: { pedidoId } },
  });
  if (!eventos.response.ok || !eventos.data || !ocorrencias.response.ok || !ocorrencias.data) {
    throw new Error('trilha');
  }
  return { eventos: eventos.data, ocorrencias: ocorrencias.data };
}

function Miniatura({ comprovante }: { comprovante: ComprovanteView }) {
  const arquivo = useQuery({
    queryKey: ['comprovante', comprovante.id],
    enabled: comprovante.id != null,
    queryFn: async () => {
      const resposta = await fetch(`${URL_API}/api/v1/comprovantes/${comprovante.id}/arquivo`, {
        headers: { Authorization: `Bearer ${lerToken() ?? ''}` },
      });
      if (!resposta.ok) throw new Error('comprovante');
      return URL.createObjectURL(await resposta.blob());
    },
  });
  useEffect(() => {
    const url = arquivo.data;
    return () => {
      if (url) URL.revokeObjectURL(url);
    };
  }, [arquivo.data]);
  if (!arquivo.data) return null;
  return (
    <img
      className={estilos.miniatura}
      src={arquivo.data}
      alt={comprovante.arquivoId ? `Comprovante ${comprovante.arquivoId}` : 'Comprovante'}
      width={72}
      height={48}
    />
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-4954
export function Sla() {
  const cliente = useQueryClient();
  const [parametros, definirParametros] = useSearchParams();
  const [pagina, setPagina] = useState(0);
  const [escolha, setEscolha] = useState<string | null>(null);
  const pedidos = useQuery({
    queryKey: ['sla', 'pedidos', pagina],
    queryFn: async () => {
      const lista = await api.GET('/api/v1/pedidos', {
        params: {
          query: { pageable: { page: pagina, size: TAMANHO, sort: ['dataCriacao,desc'] } },
        },
        querySerializer: serializarConsulta,
      });
      const clientes = await api.GET('/api/v1/clientes', {
        params: { query: { pageable: { page: 0, size: 100 } } },
        querySerializer: serializarConsulta,
      });
      if (!lista.response.ok || !lista.data || !clientes.response.ok || !clientes.data) {
        throw new Error('pedidos');
      }
      const nomes = new Map(
        clientes.data.content.flatMap((item) =>
          item.id == null ? [] : [[item.id, item.razaoSocial ?? 'Indisponível'] as const],
        ),
      );
      const conteudo = lista.data.content.filter(
        (pedido): pedido is typeof pedido & { id: string } => Boolean(pedido.id),
      );
      const slas = await emParalelo(conteudo, PARALELO, (pedido) =>
        cliente.query({
          queryKey: ['pedido-sla', pedido.id],
          queryFn: () => lerSla(pedido.id),
          staleTime: 30_000,
        }),
      );
      return conteudo.map((pedido, indice) => ({
        id: pedido.id,
        numero: pedido.numeroPedido ?? pedido.id,
        cliente:
          pedido.idCliente == null
            ? 'Indisponível'
            : (nomes.get(pedido.idCliente) ?? 'Indisponível'),
        sla: slas[indice],
      }));
    },
  });
  const visiveis = filtraPedidos(pedidos.data ?? [], parametros.get('q') ?? '');
  const selecionado = visiveis.some((linha) => linha.id === escolha)
    ? escolha
    : (visiveis[0]?.id ?? null);
  const painel = useQuery({
    queryKey: ['sla', 'trilha', selecionado],
    enabled: Boolean(selecionado),
    queryFn: () => lerTrilha(selecionado ?? ''),
  });

  if (pedidos.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando o SLA." />;
  }
  if (pedidos.isError) {
    return <TelaErro mensagem="Não foi possível listar o SLA dos pedidos." />;
  }

  const contagem = contarSla(visiveis.flatMap((linha) => (linha.sla ? [linha.sla] : [])));
  const linhaPainel = visiveis.find((linha) => linha.id === selecionado);
  const pontos = painel.data ? montarTrilha(painel.data.eventos, painel.data.ocorrencias) : [];
  const fotos = painel.data ? comprovantesVisiveis(painel.data.ocorrencias) : [];

  return (
    <section className={estilos.pagina}>
      <header>
        <h1>SLA e ocorrências</h1>
        <p className={estilos.apoio}>
          Página {pagina + 1} · Indicadores dos pedidos desta página.{' '}
          <button disabled={!pagina} onClick={() => setPagina(pagina - 1)}>
            Anterior
          </button>{' '}
          <button
            disabled={(pedidos.data?.length ?? 0) < TAMANHO}
            onClick={() => setPagina(pagina + 1)}
          >
            Próxima
          </button>
        </p>
      </header>
      <div className={estilos.ferramentas}>
        <label>
          Buscar pedidos
          <input
            type="text"
            data-acao="sla.buscar"
            placeholder="Número do pedido ou cliente"
            value={parametros.get('q') ?? ''}
            onChange={(evento) => {
              const proximo = new URLSearchParams(parametros);
              if (evento.target.value.trim()) proximo.set('q', evento.target.value);
              else proximo.delete('q');
              definirParametros(proximo, { replace: true });
            }}
          />
        </label>
      </div>
      <div className={estilos.cards}>
        {STATUS.map((status) => (
          <article
            key={status}
            className={estilos.card}
            data-contagem={status}
            data-total={contagem[status]}
          >
            <strong>{contagem[status]}</strong>
            <ChipEstado dominio="SLA" estado={ROTULOS_SLA[status]} />
          </article>
        ))}
      </div>
      <div className={estilos.corpo}>
        {visiveis.length === 0 ? (
          <EstadoTabela
            estado="Vazio"
            titulo="Nenhum pedido"
            mensagem="A busca não achou pedidos nesta página."
          />
        ) : (
          <table className={estilos.tabela}>
            <thead>
              <tr>
                <th>Pedido</th>
                <th>Cliente</th>
                <th>Tempo restante</th>
                <th>SLA</th>
              </tr>
            </thead>
            <tbody>
              {visiveis.map((linha) => {
                const prazo = linha.sla ? tempoRestante(linha.sla) : null;
                const rotulo = linha.sla?.status ? ROTULOS_SLA[linha.sla.status] : null;
                return (
                  <tr
                    key={linha.id}
                    className={linha.id === selecionado ? estilos.selecionada : undefined}
                  >
                    <td>
                      <button
                        type="button"
                        className={estilos.pedido}
                        data-acao="sla.selecionar"
                        aria-pressed={linha.id === selecionado}
                        onClick={() => setEscolha(linha.id)}
                      >
                        {linha.numero}
                      </button>
                    </td>
                    <td>{linha.cliente}</td>
                    <td>
                      {prazo?.percentual == null ? (
                        (prazo?.texto ?? 'Indisponível')
                      ) : (
                        <BarraCapacidade
                          rotulo={prazo.texto}
                          estado={prazo.estado ?? 'Verde'}
                          percentual={prazo.percentual}
                        />
                      )}
                    </td>
                    <td>
                      {rotulo ? <ChipEstado dominio="SLA" estado={rotulo} /> : 'Indisponível'}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
        {linhaPainel ? (
          <aside className={estilos.painel}>
            <p className={estilos.tituloPainel}>
              {linhaPainel.numero}
              {linhaPainel.sla?.status ? ` · ${ROTULOS_SLA[linhaPainel.sla.status]}` : ''}
            </p>
            {painel.isPending ? <p>Carregando a trilha.</p> : null}
            {painel.isError ? <p>Não foi possível ler a trilha.</p> : null}
            <ol className={estilos.trilha} aria-label="Trilha de rastreamento">
              {pontos.map((ponto) => (
                <li key={ponto.chave} data-trilha={ponto.rotulo}>
                  <span className={estilos.data}>{dataLocal(ponto.instante)}</span>
                  <Chip texto={ponto.rotulo} tom={ponto.tom} icone={<Icone nome={ponto.icone} />} />
                </li>
              ))}
            </ol>
            <p className={estilos.legendaTitulo}>Tipos de ocorrência</p>
            <ul className={estilos.legenda}>
              {LEGENDA.map((item) => (
                <li key={item.texto}>
                  <Chip texto={item.texto} tom={item.tom} icone={<Icone nome={item.icone} />} />
                </li>
              ))}
            </ul>
            {fotos.length > 0 ? (
              <div className={estilos.miniaturas}>
                {fotos.map((foto) => (
                  <Miniatura key={foto.id} comprovante={foto} />
                ))}
              </div>
            ) : null}
          </aside>
        ) : null}
      </div>
    </section>
  );
}
