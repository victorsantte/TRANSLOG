import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { ErroApi } from '../api/erros';
import { Ajuste, Trilha, Conferencia } from './PercursoAtivo';
import { paginas, type Dados } from './operacoes';
import { useAuth } from '../auth/contexto';
import { ehErroApi, usePode } from '../auth/pode';
import { Botao } from '../componentes/Botao';
import { ChipEstado } from '../componentes/ChipEstado';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { formatarMoeda } from './financeiro';
import { paraIso } from './operacao';
import { formatarSaida, rotuloStatus } from './statusViagem';
import {
  estadoDaMontagem,
  TEXTO_EXCEDIDO,
  TEXTO_INCOMPATIVEL,
  TEXTO_PERTO,
} from './regrasMontagem';
import { motivoDaAcao, type AcaoViagem, type StatusViagem } from './regrasViagem';
import { SemPermissao } from './SemPermissao';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const TEXTO_COORDENADAS =
  'Coordenadas indisponíveis. A parada traz o endereço só pelo id, e o evento de rastreamento não traz latitude nem longitude.';

function falha(erro: unknown, reserva: string) {
  if (ehErroApi(erro) && erro.status === 403) return <SemPermissao />;
  return <TelaErro mensagem={reserva} />;
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-2893
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-3165
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-3322
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-3501
export function MontarViagem() {
  const navegar = useNavigate();
  const [selecionados, setSelecionados] = useState<string[]>([]);
  const [veiculoId, setVeiculoId] = useState('');
  const [motoristaId, setMotoristaId] = useState('');
  const [saida, setSaida] = useState('');
  const [erro, setErro] = useState('');
  const pedidos = useQuery({
    queryKey: ['pedidos', 'aguardar'],
    queryFn: async () => {
      return paginas<Dados<'PedidoResumo'>>('pedidos?status=AGUARDANDO_CONSOLIDACAO');
    },
  });
  const veiculos = useQuery({
    queryKey: ['veiculos', 'aptos'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/veiculos/aptos');
      if (!response.ok || !data) throw new Error('veículos');
      return data;
    },
  });
  const motoristas = useQuery({
    queryKey: ['motoristas', 'aptos'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/motoristas/aptos');
      if (!response.ok || !data) throw new Error('motoristas');
      return data;
    },
  });
  const veiculo = useQuery({
    queryKey: ['veiculo', veiculoId],
    enabled: veiculoId.length > 0,
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/veiculos/{id}', {
        params: { path: { id: veiculoId } },
      });
      if (!response.ok || !data) throw new Error('veículo');
      return data;
    },
  });

  if (pedidos.isPending || veiculos.isPending || motoristas.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando a montagem." />;
  }
  if (pedidos.isError) return falha(pedidos.error, 'Não foi possível listar os pedidos.');
  if (veiculos.isError || motoristas.isError) {
    return <TelaErro mensagem="Não foi possível listar veículo ou motorista apto." />;
  }

  const escolhidos = pedidos.data.filter(
    (item) => item.id != null && selecionados.includes(item.id),
  );
  const pedido = escolhidos.length === 0 ? undefined : escolhidos[0];
  const estado = estadoDaMontagem(
    escolhidos.map((item) => ({
      tipo: item.tipoCarga,
      pesoKg: item.pesoTotalKg,
      volumeM3: item.volumeTotalM3,
    })),
    veiculo.data ? { kg: veiculo.data.capacidadeMaxKg, m3: veiculo.data.capacidadeMaxM3 } : null,
  );
  const cdDiferente = escolhidos.some((x) => x.idCd !== pedido?.idCd);
  const bloqueado = cdDiferente || estado === 'excedido' || estado === 'incompativel';

  function alternar(id: string) {
    setSelecionados((atual) =>
      atual.includes(id) ? atual.filter((item) => item !== id) : [...atual, id],
    );
  }

  async function criar() {
    if (!pedido?.id || pedido.idCd == null || !veiculoId || !motoristaId || !saida || bloqueado) {
      return;
    }
    setErro('');
    const { data, response } = await api.POST('/api/v1/viagens', {
      body: {
        pedidos: escolhidos.map((item) => item.id).filter((id) => id != null),
        veiculoId,
        motoristaId,
        idCd: pedido.idCd,
        dataSaidaPrevista: paraIso(saida),
      },
    });
    if (!response.ok || !data?.id) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    await navegar(`/viagens/${data.id}`);
  }

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Montar viagem</h1>
          {cdDiferente && <p role="alert">Selecione pedidos do mesmo centro de distribuição.</p>}
          <p className={estilos.apoio}>
            O pedido em espera define o CD. Não há frame com o nome Viagem — Nova.
          </p>
        </div>
      </header>
      <div className={estilos.grade}>
        <fieldset>
          <legend>Pedidos</legend>
          {pedidos.data.map((item) => (
            <label key={item.id}>
              <input
                type="checkbox"
                checked={item.id != null && selecionados.includes(item.id)}
                data-acao={`viagem.pedido.${item.id}`}
                onChange={() => item.id && alternar(item.id)}
              />
              {item.numeroPedido}
            </label>
          ))}
        </fieldset>
        <label>
          Veículo
          <select
            value={veiculoId}
            data-acao="viagem.veiculo"
            onChange={(evento) => setVeiculoId(evento.target.value)}
          >
            <option value="">Selecione</option>
            {veiculos.data.map((item) => (
              <option key={item.id} value={item.id}>
                {item.placa}
              </option>
            ))}
          </select>
        </label>
        <label>
          Motorista
          <select
            value={motoristaId}
            data-acao="viagem.motorista"
            onChange={(evento) => setMotoristaId(evento.target.value)}
          >
            <option value="">Selecione</option>
            {motoristas.data.map((item) => (
              <option key={item.id} value={item.id}>
                {item.nome}
              </option>
            ))}
          </select>
        </label>
        <label>
          Saída prevista
          <input
            type="datetime-local"
            value={saida}
            data-acao="viagem.saida"
            onChange={(evento) => setSaida(evento.target.value)}
          />
        </label>
      </div>
      <p>CD do pedido: {pedido?.idCd ?? '—'}.</p>
      {estado === 'perto' ? (
        <>
          <p>Perto do limite</p>
          <FaixaAlerta nivel="Atenção" mostrarTitulo={false} mensagem={TEXTO_PERTO} />
        </>
      ) : null}
      {estado === 'excedido' ? (
        <>
          <p>Excedido</p>
          <FaixaAlerta nivel="Crítico" mostrarTitulo={false} mensagem={TEXTO_EXCEDIDO} />
        </>
      ) : null}
      {estado === 'incompativel' ? (
        <>
          <p>Incompatibilidade</p>
          <FaixaAlerta nivel="Atenção" mostrarTitulo={false} mensagem={TEXTO_INCOMPATIVEL} />
        </>
      ) : null}
      <Botao
        acao="viagem.criar"
        disabled={!pedido?.id || !veiculoId || !motoristaId || !saida || bloqueado}
        onClick={() => void criar()}
      >
        Criar viagem
      </Botao>
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
    </section>
  );
}

function Acao({
  acao,
  rotulo,
  status,
  codigo,
  onClick,
}: {
  acao: AcaoViagem;
  rotulo: string;
  status: StatusViagem;
  codigo: string;
  onClick: () => void;
}) {
  const motivo = motivoDaAcao(acao, status, codigo);
  const nome = {
    iniciada: 'viagem.iniciar',
    finalizada: 'viagem.finalizar',
    cancelada: 'viagem.cancelar',
  }[acao];
  return (
    <div>
      <Botao acao={nome} disabled={motivo !== null} onClick={onClick}>
        {rotulo}
      </Botao>
      {motivo ? <p>{motivo}</p> : null}
    </div>
  );
}

function useViagem(id: string) {
  return useQuery({
    queryKey: ['viagem', id],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/viagens/{id}', {
        params: { path: { id } },
      });
      if (response.status === 403) throw new ErroApi(403, 'sem permissão', null);
      if (!response.ok || !data) throw new Error('viagem');
      return data;
    },
  });
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-3969
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-4303
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-4653
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=80-4349
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=80-4627
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=124-4141
export function ViagemDetalhe() {
  const { id = '' } = useParams();
  const cache = useQueryClient();
  const podeGerir = usePode('VIAGEM_GERENCIAR');
  const podeConsultarContas = usePode('CONTAS_CONSULTAR');
  const podeEmitir = usePode('FATURAMENTO_EMITIR');
  const podeRelatorio = usePode('RELATORIO_FINANCEIRO');
  const podeCustos = podeConsultarContas || podeEmitir || podeRelatorio;
  const podeFiscal = usePode('FISCAL_GERENCIAR');
  const { sessao } = useAuth();
  const [erro, setErro] = useState('');
  const viagem = useViagem(id);

  async function agir(acao: 'iniciar' | 'finalizar' | 'cancelar') {
    setErro('');
    const params = { path: { id } };
    const chamada =
      acao === 'iniciar'
        ? api.POST('/api/v1/viagens/{id}/iniciar', { params })
        : acao === 'finalizar'
          ? api.POST('/api/v1/viagens/{id}/finalizar', { params })
          : api.POST('/api/v1/viagens/{id}/cancelar', { params });
    const { response } = await chamada;
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    await cache.invalidateQueries({ queryKey: ['viagem', id] });
  }

  if (viagem.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando a viagem." />;
  }
  if (viagem.isError) return falha(viagem.error, 'Não foi possível abrir a viagem.');
  const item = viagem.data;
  const status = item.status;
  const codigo = item.codigoViagem ?? '—';

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>{codigo}</h1>
          <p className={estilos.apoio}>
            {item.veiculo?.placa ?? '—'} · {item.motorista?.nome ?? '—'}
          </p>
        </div>
        {status ? <ChipEstado dominio="Viagem" estado={rotuloStatus(status)} /> : null}
      </header>
      <p>
        Saída prevista {formatarSaida(item.dataSaidaPrevista)}. Início{' '}
        {formatarSaida(item.dataInicioReal)}. Fim {formatarSaida(item.dataFimReal)}.
      </p>
      <p>
        <Link to={`/viagens/${id}/roteiro`} data-acao="viagem.roteiro">
          Roteiro
        </Link>
        {podeCustos ? (
          <>
            {' '}
            <Link to={`/viagens/${id}/custos`} data-acao="viagem.custos">
              Custos
            </Link>
          </>
        ) : null}
        {podeFiscal ? (
          <>
            {' '}
            <Link to={`/fiscal/espelho/${id}`} data-acao="viagem.espelho">
              Abrir espelho fiscal
            </Link>
          </>
        ) : null}
        {podeFiscal && (sessao?.perfil === 'Financeiro' || sessao?.perfil === 'Diretoria') ? (
          <>
            {' '}
            <Link to={`/fiscal/ciot/${id}`} data-acao="viagem.ciot">
              Abrir CIOT e vale-pedágio
            </Link>
          </>
        ) : null}
      </p>
      {podeGerir && status ? (
        <div className={estilos.ferramentas}>
          <Acao
            acao="iniciada"
            rotulo="Iniciar"
            status={status}
            codigo={codigo}
            onClick={() => void agir('iniciar')}
          />
          <Acao
            acao="finalizada"
            rotulo="Finalizar"
            status={status}
            codigo={codigo}
            onClick={() => void agir('finalizar')}
          />
          <Acao
            acao="cancelada"
            rotulo="Cancelar"
            status={status}
            codigo={codigo}
            onClick={() => void agir('cancelar')}
          />
        </div>
      ) : null}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
      {podeGerir && (status === 'PLANEJADA' || status === 'EM_ROTA') && <Conferencia v={item} />}
      {(status === 'EM_ROTA' || status === 'CONCLUIDA') && (
        <Trilha id={id} ativa={status === 'EM_ROTA'} />
      )}
      <Percurso paradas={item.paradas ?? []} />
    </section>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=76-3671
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=80-4095
export function ViagemRoteiro() {
  const gerir = usePode('VIAGEM_GERENCIAR');
  const { id = '' } = useParams();
  const viagem = useViagem(id);
  if (viagem.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando o roteiro." />;
  }
  if (viagem.isError) return falha(viagem.error, 'Não foi possível abrir o roteiro.');
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Roteiro</h1>
          <p className={estilos.apoio}>{viagem.data.codigoViagem}</p>
        </div>
      </header>
      <Link to={`/viagens/${id}`} data-acao="viagem.voltar">
        Viagem
      </Link>
      {gerir && viagem.data.status === 'PLANEJADA' && (
        <Ajuste key={JSON.stringify(viagem.data.paradas)} v={viagem.data} />
      )}
      <Percurso paradas={viagem.data.paradas ?? []} />
    </section>
  );
}

function Percurso({
  paradas,
}: {
  paradas: Array<{
    id?: number;
    sequencia?: number;
    tipo?: string;
    status?: string;
    idEndereco?: number;
  }>;
}) {
  return (
    <div>
      <h2>Percurso</h2>
      <p>{TEXTO_COORDENADAS}</p>
      {paradas.length === 0 ? (
        <p>Nenhuma parada.</p>
      ) : (
        <table className={estilos.tabela}>
          <thead>
            <tr>
              <th>Sequência</th>
              <th>Tipo</th>
              <th>Status</th>
              <th>Endereço</th>
            </tr>
          </thead>
          <tbody>
            {paradas.map((parada) => (
              <tr key={parada.id ?? parada.sequencia}>
                <td>{parada.sequencia ?? parada.id ?? '—'}</td>
                <td>{parada.tipo ?? '—'}</td>
                <td>{parada.status ?? '—'}</td>
                <td>{parada.idEndereco ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-3722
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=85-5174
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=85-5246
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=88-3838
export function CustosViagem() {
  const { id = '' } = useParams();
  const cache = useQueryClient();
  const podeGravar = usePode('FISCAL_GERENCIAR');
  const [erro, setErro] = useState('');
  const [descricao, setDescricao] = useState('');
  const [valor, setValor] = useState('');
  const [km, setKm] = useState('');
  const [preco, setPreco] = useState('');
  const custos = useQuery({
    queryKey: ['custos', id],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/viagens/{viagemId}/custos', {
        params: { path: { viagemId: id } },
      });
      if (response.status === 403) throw new ErroApi(403, 'sem permissão', null);
      if (!response.ok || !data) throw new Error('custos');
      return data;
    },
  });

  async function registrar() {
    setErro('');
    const { response } = await api.POST('/api/v1/viagens/{viagemId}/custos', {
      params: { path: { viagemId: id } },
      body: { tipo: 'OUTRO', descricao, valorEstimado: Number(valor) },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setDescricao('');
    setValor('');
    await cache.invalidateQueries({ queryKey: ['custos', id] });
  }

  async function diesel() {
    setErro('');
    const { response } = await api.POST('/api/v1/viagens/{viagemId}/custos/diesel-estimado', {
      params: { path: { viagemId: id } },
      body: { kmPorLitro: Number(km), precoLitro: Number(preco) },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setKm('');
    setPreco('');
    await cache.invalidateQueries({ queryKey: ['custos', id] });
  }

  async function realizado(idCusto: number, valorRealizado: number) {
    setErro('');
    const { response } = await api.PUT('/api/v1/viagens/{viagemId}/custos/{idCusto}/realizado', {
      params: { path: { viagemId: id, idCusto } },
      body: { valorRealizado },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    await cache.invalidateQueries({ queryKey: ['custos', id] });
  }

  if (custos.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os custos." />;
  }
  if (custos.isError) return falha(custos.error, 'Não foi possível listar os custos.');
  const dados = custos.data;

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Custos da viagem</h1>
          <p className={estilos.apoio}>
            Estimado {formatarMoeda(dados.totalEstimado)}. Realizado{' '}
            {formatarMoeda(dados.totalRealizado)}.
          </p>
        </div>
      </header>
      <Link to={`/viagens/${id}`} data-acao="viagem.voltar">
        Viagem
      </Link>
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Descrição</th>
            <th>Estimado</th>
            <th>Realizado</th>
          </tr>
        </thead>
        <tbody>
          {(dados.custos ?? []).map((custo) => (
            <tr key={custo.id}>
              <td>{custo.descricao}</td>
              <td>{formatarMoeda(custo.valorEstimado)}</td>
              <td>
                {custo.valorRealizado != null ? (
                  formatarMoeda(custo.valorRealizado)
                ) : podeGravar && custo.id != null ? (
                  <Botao
                    acao="viagem.custo.realizado"
                    onClick={() => void realizado(custo.id as number, custo.valorEstimado ?? 0)}
                  >
                    Informar realizado
                  </Botao>
                ) : (
                  '—'
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {podeGravar ? (
        <>
          <div className={estilos.grade}>
            <label>
              Descrição
              <input
                value={descricao}
                data-acao="viagem.custo.descricao"
                onChange={(evento) => setDescricao(evento.target.value)}
              />
            </label>
            <label>
              Valor estimado
              <input
                value={valor}
                inputMode="decimal"
                data-acao="viagem.custo.valor"
                onChange={(evento) => setValor(evento.target.value)}
              />
            </label>
          </div>
          <Botao
            acao="viagem.custo.registrar"
            disabled={!descricao || !valor}
            onClick={() => void registrar()}
          >
            Registrar custo
          </Botao>
          <div className={estilos.grade}>
            <label>
              Km por litro
              <input
                value={km}
                inputMode="decimal"
                data-acao="viagem.diesel.km"
                onChange={(evento) => setKm(evento.target.value)}
              />
            </label>
            <label>
              Preço do litro
              <input
                value={preco}
                inputMode="decimal"
                data-acao="viagem.diesel.preco"
                onChange={(evento) => setPreco(evento.target.value)}
              />
            </label>
          </div>
          <Botao acao="viagem.custo.diesel" disabled={!km || !preco} onClick={() => void diesel()}>
            Calcular diesel
          </Botao>
        </>
      ) : null}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
    </section>
  );
}
