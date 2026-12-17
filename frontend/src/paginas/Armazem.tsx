import { paginas, type Dados } from './operacoes';
import { ConfigurarArmazem } from './ConfigurarArmazem';
import { useEffect, useState } from 'react';
import { NavLink } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { serializarConsulta } from '../api/pagina';
import { usePode } from '../auth/pode';
import { Botao } from '../componentes/Botao';
import { ChipEstado } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { formatarData } from './comercial';
import { acaoDaAvaria, erroDoArquivo, textoCampo, textoDaPosicao } from './operacao';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const NOTA = 'Somente leitura: o Armazém é operado pelo perfil Operacional';
const ROTULO_AVARIA = {
  PENDENTE: 'Pendente',
  JUSTIFICADA: 'Justificada',
  ENCERRADA: 'Encerrada',
} as const;
const ROTULO_MOVIMENTO = {
  RECEBIMENTO: 'Recebimento',
  TRANSFERENCIA: 'Transferência',
  EXPEDICAO: 'Expedição',
} as const;

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=70-3307
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=70-3591
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=70-3873
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=75-3940
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=75-4227
export function Armazem({ aba }: { aba: 'posicoes' | 'lotes' | 'avarias' }) {
  const podeOperar = usePode('ARMAZEM_GERENCIAR');
  const [cd, setCd] = useState<number | null>(null);
  const centros = useQuery({
    queryKey: ['centros'],
    queryFn: async () => {
      return paginas<Dados<'CentroView'>>('centros-distribuicao');
    },
  });
  const escolhido = cd ?? centros.data?.[0]?.id ?? null;
  const nome = centros.data?.find((item) => item.id === escolhido)?.nome ?? 'Centro';
  if (centros.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando o armazém." />;
  }
  if (centros.isError) return <TelaErro mensagem="Não foi possível abrir o armazém." />;
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Armazém</h1>
          <p className={estilos.apoio}>{nome}</p>
        </div>
        {centros.data.length > 1 ? (
          <label>
            Centro
            <select
              aria-label="Centro"
              value={escolhido ?? ''}
              onChange={(evento) => setCd(Number(evento.target.value))}
            >
              {centros.data.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.nome}
                </option>
              ))}
            </select>
          </label>
        ) : null}
      </header>
      {podeOperar ? null : <FaixaAlerta nivel="Info" mostrarTitulo={false} mensagem={NOTA} />}
      <nav className={estilos.abas}>
        <NavLink to="/armazem/posicoes" data-acao="armazem.aba.posicoes">
          Posições
        </NavLink>
        <NavLink to="/armazem/lotes" data-acao="armazem.aba.lotes">
          Lotes e movimentação
        </NavLink>
        <NavLink to="/armazem/avarias" data-acao="armazem.aba.avarias">
          Avarias
        </NavLink>
      </nav>
      {podeOperar && aba === 'posicoes' && (
        <ConfigurarArmazem c={centros.data.find((c) => c.id === escolhido)} />
      )}
      {escolhido == null ? (
        <EstadoTabela
          estado="Vazio"
          titulo="Sem centro"
          mensagem="Não há centro de distribuição."
        />
      ) : aba === 'posicoes' ? (
        <Posicoes idCd={escolhido} nome={nome} />
      ) : aba === 'lotes' ? (
        <Lotes idCd={escolhido} podeOperar={podeOperar} />
      ) : (
        <Avarias idCd={escolhido} podeOperar={podeOperar} />
      )}
    </section>
  );
}

export function CelulaPosicao({
  codigo,
  ocupada,
  codigoLote,
  bloqueada = false,
}: {
  codigo: string;
  ocupada: boolean;
  codigoLote: string | null;
  bloqueada?: boolean;
}) {
  const texto = textoDaPosicao(ocupada, codigoLote, bloqueada);
  return (
    <article
      className={`${estilos.posicao} ${texto.estado === 'ocupada' ? estilos.ocupada : ''} ${texto.estado === 'bloqueada' ? estilos.bloqueada : ''}`}
    >
      <strong>{codigo}</strong>
      {texto.estado === 'bloqueada' ? (
        <span role="img" aria-label="cadeado">
          <Icone nome="cadeado" />
        </span>
      ) : null}
      <span>{texto.texto}</span>
    </article>
  );
}

function Posicoes({ idCd, nome }: { idCd: number; nome: string }) {
  const grade = useQuery({
    queryKey: ['posicoes', idCd],
    queryFn: async () => {
      const posicoes = await api.GET('/api/v1/centros-distribuicao/{id}/posicoes', {
        params: { path: { id: idCd }, query: { pageable: { page: 0, size: 100 } } },
        querySerializer: serializarConsulta,
      });
      const lotes = await api.GET('/api/v1/lotes', {
        params: { query: { pageable: { page: 0, size: 100 } } },
        querySerializer: serializarConsulta,
      });
      if (!posicoes.response.ok || !posicoes.data || !lotes.response.ok || !lotes.data) {
        throw new Error('posicoes');
      }
      return { posicoes: posicoes.data.content, lotes: lotes.data.content };
    },
  });
  if (grade.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando as posições." />
    );
  }
  if (grade.isError) return <TelaErro mensagem="Não foi possível listar as posições." />;
  const lotePorPosicao = new Map(
    grade.data.lotes
      .filter((lote) => lote.posicaoAtualId != null)
      .map((lote) => [lote.posicaoAtualId, lote.codigoLote ?? null]),
  );
  return (
    <div className={estilos.pagina}>
      <h2>Grade do {nome}</h2>
      <p className={estilos.legenda}>
        Livre. Ocupada mostra o código do lote. Bloqueio indisponível.
      </p>
      <div className={estilos.posicoes}>
        {grade.data.posicoes.map((posicao) => (
          <CelulaPosicao
            key={posicao.id}
            codigo={posicao.codigo ?? ''}
            ocupada={Boolean(posicao.ocupada)}
            codigoLote={lotePorPosicao.get(posicao.id) ?? null}
          />
        ))}
      </div>
    </div>
  );
}

function Lotes({ idCd, podeOperar }: { idCd: number; podeOperar: boolean }) {
  const cache = useQueryClient();
  const [pedidoId, setPedidoId] = useState('');
  const [loteId, setLoteId] = useState<number | null>(null);
  const [erro, setErro] = useState('');
  const dados = useQuery({
    queryKey: ['lotes', idCd],
    queryFn: async () => {
      const pedidos = await api.GET('/api/v1/pedidos', {
        params: {
          query: {
            pageable: { page: 0, size: 100, sort: ['dataCriacao,desc'] },
            idCliente: undefined,
          },
        },
        querySerializer: serializarConsulta,
      });
      const lotes = await api.GET('/api/v1/lotes', {
        params: { query: { pageable: { page: 0, size: 100, sort: ['id,desc'] } } },
        querySerializer: serializarConsulta,
      });
      const posicoes = await api.GET('/api/v1/centros-distribuicao/{id}/posicoes', {
        params: {
          path: { id: idCd },
          query: { pageable: { page: 0, size: 100, sort: ['id,desc'] } },
        },
        querySerializer: serializarConsulta,
      });
      const docas = await api.GET('/api/v1/centros-distribuicao/{id}/docas', {
        params: { path: { id: idCd } },
      });
      if (!pedidos.response.ok || !pedidos.data || !lotes.response.ok || !lotes.data) {
        throw new Error('lotes');
      }
      if (!posicoes.response.ok || !posicoes.data || !docas.response.ok || !docas.data) {
        throw new Error('apoio');
      }
      const doCd = new Set(
        pedidos.data.content.filter((item) => item.idCd === idCd).map((item) => item.id),
      );
      return {
        pedidos: pedidos.data.content.filter((item) => item.idCd === idCd),
        lotes: lotes.data.content.filter((item) => item.pedidoId && doCd.has(item.pedidoId)),
        posicoes: posicoes.data.content,
        docas: docas.data,
      };
    },
  });
  async function receber() {
    if (!pedidoId) return;
    const { response } = await api.POST('/api/v1/lotes', { body: { pedidoId } });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setErro('');
    await cache.invalidateQueries({ queryKey: ['lotes', idCd] });
  }
  async function movimentar(formulario: HTMLFormElement) {
    if (loteId == null) return;
    const dadosForm = new FormData(formulario);
    const tipo = textoCampo(dadosForm.get('tipo')) as 'RECEBIMENTO' | 'TRANSFERENCIA' | 'EXPEDICAO';
    const docaId = Number(textoCampo(dadosForm.get('docaId')));
    const posicao = textoCampo(dadosForm.get('posicaoDestinoId'));
    const { response } = await api.POST('/api/v1/lotes/{id}/movimentacoes', {
      params: { path: { id: loteId } },
      body: {
        tipo,
        docaId,
        posicaoDestinoId: posicao ? Number(posicao) : undefined,
        observacao: textoCampo(dadosForm.get('observacao')) || undefined,
      },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setLoteId(null);
    setErro('');
    await cache.invalidateQueries({ queryKey: ['lotes', idCd] });
    await cache.invalidateQueries({ queryKey: ['posicoes', idCd] });
  }
  if (dados.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os lotes." />;
  }
  if (dados.isError) return <TelaErro mensagem="Não foi possível listar os lotes." />;
  const numeros = new Map(dados.data.pedidos.map((item) => [item.id, item.numeroPedido]));
  const pesos = new Map(dados.data.pedidos.map((item) => [item.id, item.pesoTotalKg]));
  const codigos = new Map(dados.data.posicoes.map((item) => [item.id, item.codigo]));
  return (
    <div className={estilos.pagina}>
      {podeOperar ? (
        <div className={estilos.ferramentas}>
          <label>
            Pedido
            <select
              aria-label="Pedido do lote"
              value={pedidoId}
              onChange={(evento) => setPedidoId(evento.target.value)}
            >
              <option value="">Selecione</option>
              {dados.data.pedidos.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.numeroPedido}
                </option>
              ))}
            </select>
          </label>
          <Botao acao="lote.receber" onClick={() => void receber()}>
            Receber lote
          </Botao>
        </div>
      ) : null}
      <p>
        O peso é o do pedido associado, não do lote. Se o pedido tiver mais de um lote, o mesmo
        número se repete em cada linha. Somar as linhas não dá o total. Lotes de pedidos fora desta
        página não aparecem.
      </p>
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Lote</th>
            <th>Pedido</th>
            <th>Posição</th>
            <th>Peso</th>
            <th>Status</th>
            <th>Quando</th>
            {podeOperar ? <th>Ações</th> : null}
          </tr>
        </thead>
        <tbody>
          {dados.data.lotes.map((lote) => (
            <tr key={lote.id}>
              <td>{lote.codigoLote}</td>
              <td>{numeros.get(lote.pedidoId) ?? 'indisponível'}</td>
              <td>{codigos.get(lote.posicaoAtualId) ?? '—'}</td>
              <td>
                {pesos.get(lote.pedidoId) == null
                  ? 'indisponível'
                  : `${pesos.get(lote.pedidoId)} kg`}
              </td>
              <td>{lote.status}</td>
              <td>{formatarData(lote.dataRecebimento)}</td>
              {podeOperar ? (
                <td>
                  <Botao
                    acao="lote.movimentar"
                    tipo="Secundário"
                    onClick={() => setLoteId(lote.id ?? null)}
                  >
                    Movimentar lote
                  </Botao>
                </td>
              ) : null}
            </tr>
          ))}
        </tbody>
      </table>
      {loteId != null && podeOperar ? (
        <form
          className={estilos.grade}
          onSubmit={(evento) => {
            evento.preventDefault();
            void movimentar(evento.currentTarget);
          }}
        >
          <label>
            Movimentação
            <select name="tipo" aria-label="Tipo de movimentação" defaultValue="RECEBIMENTO">
              {Object.entries(ROTULO_MOVIMENTO).map(([valor, rotulo]) => (
                <option key={valor} value={valor}>
                  {rotulo}
                </option>
              ))}
            </select>
          </label>
          <label>
            Doca
            <select name="docaId" aria-label="Doca" required>
              {dados.data.docas.map((doca) => (
                <option key={doca.id} value={doca.id}>
                  {doca.codigo}
                </option>
              ))}
            </select>
          </label>
          <label>
            Posição de destino
            <select name="posicaoDestinoId" aria-label="Posição de destino" defaultValue="">
              <option value="">Sem destino</option>
              {dados.data.posicoes.map((posicao) => (
                <option key={posicao.id} value={posicao.id}>
                  {posicao.codigo}
                </option>
              ))}
            </select>
          </label>
          <label>
            Observação
            <input name="observacao" aria-label="Observação" />
          </label>
          <Botao acao="lote.confirmar-movimento" type="submit">
            Registrar movimentação
          </Botao>
        </form>
      ) : null}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
    </div>
  );
}

function loteMaisRecente(lotes: readonly { id?: number }[]): number | undefined {
  return lotes.reduce<number | undefined>((maior, lote) => {
    if (lote.id == null) return maior;
    return maior == null || lote.id > maior ? lote.id : maior;
  }, undefined);
}

function Avarias({ idCd, podeOperar }: { idCd: number; podeOperar: boolean }) {
  const cache = useQueryClient();
  const [pedidoId, setPedidoId] = useState('');
  const [loteId, setLoteId] = useState('');
  const [descricao, setDescricao] = useState('');
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [erro, setErro] = useState('');
  const [tratamento, setTratamento] = useState<{
    id: number;
    acao: 'justificar' | 'encerrar';
  } | null>(null);
  const [justificativa, setJustificativa] = useState('');
  const dados = useQuery({
    queryKey: ['avarias', idCd],
    queryFn: async () => {
      const pedidos = await api.GET('/api/v1/pedidos', {
        params: {
          query: { pageable: { page: 0, size: 100, sort: ['dataCriacao,desc'] } },
        },
        querySerializer: serializarConsulta,
      });
      if (!pedidos.response.ok || !pedidos.data) {
        throw new Error('avarias');
      }
      const doCd = pedidos.data.content.filter((item) => item.idCd === idCd);
      const listas = await Promise.all(
        doCd.map(async (pedido) => {
          const resposta = await api.GET('/api/v1/pedidos/{pedidoId}/avarias', {
            params: { path: { pedidoId: pedido.id ?? '' } },
          });
          if (!resposta.response.ok || !resposta.data) return [];
          return resposta.data.map((avaria) => ({
            ...avaria,
            numero: pedido.numeroPedido,
          }));
        }),
      );
      return {
        pedidos: doCd,
        avarias: listas.flat(),
      };
    },
  });
  const lotesPedido = useQuery({
    queryKey: ['lotes-avaria', pedidoId],
    enabled: pedidoId !== '',
    queryFn: async () => {
      const lotes = await api.GET('/api/v1/lotes', {
        params: {
          query: {
            pedidoId,
            pageable: { page: 0, size: 100, sort: ['id,desc'] },
          },
        },
        querySerializer: serializarConsulta,
      });
      if (!lotes.response.ok || !lotes.data) throw new Error('lotes');
      return lotes.data.content;
    },
  });
  useEffect(() => {
    const lista = lotesPedido.data ?? [];
    setLoteId((atual) => {
      if (atual !== '' && lista.some((lote) => String(lote.id) === atual)) return atual;
      const recente = loteMaisRecente(lista);
      return recente == null ? '' : String(recente);
    });
  }, [lotesPedido.data]);
  async function registrar() {
    const falhaArquivo = erroDoArquivo(arquivo);
    if (!pedidoId || !descricao.trim()) {
      setErro('Informe o pedido e a descrição.');
      return;
    }
    if (falhaArquivo) {
      setErro(falhaArquivo);
      return;
    }
    if (!loteId) {
      setErro('Este pedido não tem lote.');
      return;
    }
    const corpo = new FormData();
    if (arquivo) corpo.append('evidencia', arquivo);
    const { response } = await api.POST('/api/v1/pedidos/{pedidoId}/avarias', {
      params: {
        path: { pedidoId },
        query: { loteId: Number(loteId), descricao: descricao.trim() },
      },
      body: { evidencia: '' },
      bodySerializer: () => corpo,
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setDescricao('');
    setArquivo(null);
    setErro('');
    await cache.invalidateQueries({ queryKey: ['avarias', idCd] });
  }
  async function tratar() {
    if (!tratamento || !justificativa.trim()) {
      setErro('Informe a justificativa.');
      return;
    }
    const caminho =
      tratamento.acao === 'justificar'
        ? '/api/v1/avarias/{id}/justificar'
        : '/api/v1/avarias/{id}/encerrar';
    const { response } = await api.POST(caminho, {
      params: { path: { id: tratamento.id } },
      body: { justificativa: justificativa.trim() },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setTratamento(null);
    setJustificativa('');
    setErro('');
    await cache.invalidateQueries({ queryKey: ['avarias', idCd] });
  }
  if (dados.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando as avarias." />;
  }
  if (dados.isError) return <TelaErro mensagem="Não foi possível listar as avarias." />;
  const lotesDoPedido = [...(lotesPedido.data ?? [])].sort((a, b) => (b.id ?? 0) - (a.id ?? 0));
  return (
    <div className={estilos.pagina}>
      <p>Mostrando avarias dos pedidos carregados nesta página.</p>
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Pedido</th>
            <th>Descrição</th>
            <th>Data</th>
            <th>Situação</th>
            {podeOperar ? <th>Ação</th> : null}
          </tr>
        </thead>
        <tbody>
          {dados.data.avarias.map((avaria) => {
            const acao = acaoDaAvaria(avaria.status, podeOperar);
            return (
              <tr key={avaria.id}>
                <td>{avaria.numero}</td>
                <td>
                  {avaria.descricao}
                  {avaria.evidencia?.nomeOriginal ? ` · ${avaria.evidencia.nomeOriginal}` : ''}
                </td>
                <td>{formatarData(avaria.dataRegistro)}</td>
                <td>
                  {avaria.status ? (
                    <ChipEstado dominio="Avaria" estado={ROTULO_AVARIA[avaria.status]} />
                  ) : null}
                </td>
                {podeOperar ? (
                  <td>
                    {acao === 'justificar' ? (
                      <Botao
                        acao="avaria.justificar"
                        onClick={() => setTratamento({ id: avaria.id ?? 0, acao })}
                      >
                        Justificar
                      </Botao>
                    ) : null}
                    {acao === 'encerrar' ? (
                      <Botao
                        acao="avaria.encerrar"
                        onClick={() => setTratamento({ id: avaria.id ?? 0, acao })}
                      >
                        Encerrar avaria
                      </Botao>
                    ) : null}
                  </td>
                ) : null}
              </tr>
            );
          })}
        </tbody>
      </table>
      {podeOperar ? (
        <form
          className={estilos.grade}
          onSubmit={(evento) => {
            evento.preventDefault();
            void registrar();
          }}
        >
          <h2>Registrar avaria</h2>
          <label>
            Pedido
            <select
              aria-label="Pedido da avaria"
              value={pedidoId}
              onChange={(evento) => {
                setPedidoId(evento.target.value);
                setLoteId('');
              }}
            >
              <option value="">Selecione</option>
              {dados.data.pedidos.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.numeroPedido}
                </option>
              ))}
            </select>
          </label>
          <label>
            Lote
            <select
              aria-label="Lote da avaria"
              value={loteId}
              onChange={(evento) => setLoteId(evento.target.value)}
            >
              {lotesDoPedido.length === 0 ? (
                <option value="">Este pedido não tem lote.</option>
              ) : (
                lotesDoPedido.map((lote) => (
                  <option key={lote.id} value={String(lote.id)}>
                    {lote.codigoLote}
                  </option>
                ))
              )}
            </select>
          </label>
          <label>
            Descrição
            <textarea
              aria-label="Descrição da avaria"
              value={descricao}
              onChange={(evento) => setDescricao(evento.target.value)}
            />
          </label>
          <label>
            Foto da avaria
            <input
              type="file"
              aria-label="Foto da avaria"
              accept="image/jpeg,image/png,application/pdf"
              onChange={(evento) => setArquivo(evento.target.files?.[0] ?? null)}
            />
            <span>JPEG, PNG ou PDF. Até 10 MB por arquivo e 12 MB por envio.</span>
          </label>
          <Botao acao="avaria.registrar" type="submit">
            Registrar avaria
          </Botao>
        </form>
      ) : null}
      {tratamento && podeOperar ? (
        <div className={estilos.grade}>
          <label>
            Justificativa
            <textarea
              aria-label="Justificativa"
              value={justificativa}
              onChange={(evento) => setJustificativa(evento.target.value)}
            />
          </label>
          <Botao acao="avaria.confirmar" onClick={() => void tratar()}>
            Confirmar
          </Botao>
        </div>
      ) : null}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
    </div>
  );
}
