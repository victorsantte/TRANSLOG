import { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { paginas, type Dados } from './operacoes';
import { usePode } from '../auth/pode';
import { Botao } from '../componentes/Botao';
import { Chip } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { EstadoTabela } from '../componentes/Tabela';
import { formatarData } from './comercial';
import { erroDoPeriodo, formatarMoeda, somarValores } from './financeiro';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const TOM = {
  PENDENTE: 'atencao',
  PAGO: 'sucesso',
  RECEBIDO: 'sucesso',
  ATRASADO: 'critico',
} as const;

const ICONE = {
  PENDENTE: 'relogio',
  PAGO: 'check',
  RECEBIDO: 'check',
  ATRASADO: 'alerta',
} as const;

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-4975
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=85-4856
export function Lancamentos() {
  const podeContas = usePode('CONTAS_CONSULTAR');
  const cache = useQueryClient();
  const [tipo, setTipo] = useState<'RECEBER' | 'PAGAR'>('RECEBER');
  const [status, setStatus] = useState<'' | 'PENDENTE' | 'PAGO' | 'RECEBIDO' | 'ATRASADO'>('');
  const [de, setDe] = useState('');
  const [ate, setAte] = useState('');
  const [escolhido, setEscolhido] = useState<number | null>(null);
  const [data, setData] = useState('');
  const [erro, setErro] = useState('');
  const periodo = de || ate ? erroDoPeriodo(de, ate) : null;
  const consulta = useQuery({
    queryKey: ['lancamentos', tipo, status, de, ate],
    enabled: periodo === null,
    queryFn: async () => {
      const params = new URLSearchParams({ tipo });
      if (status) params.set('status', status);
      if (de) params.set('vencimentoDe', de);
      if (ate) params.set('vencimentoAte', ate);
      return paginas<Dados<'LancamentoView'>>('lancamentos?' + params);
    },
  });
  async function liquidar() {
    if (escolhido == null || !data) {
      setErro('Escolha o lançamento e a data de liquidação.');
      return;
    }
    const { response } = await api.PUT('/api/v1/lancamentos/{id}/liquidar', {
      params: { path: { id: escolhido } },
      body: { dataLiquidacao: data },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setErro('');
    setEscolhido(null);
    await cache.invalidateQueries({ queryKey: ['lancamentos'] });
  }
  if (consulta.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os lançamentos." />
    );
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível listar os lançamentos." />;
  const linhas = consulta.data;
  const total = somarValores(linhas.map((item) => item.valor));
  const atual = linhas.find((item) => item.id === escolhido);
  const podeLiquidar =
    podeContas && atual != null && (atual.status === 'PENDENTE' || atual.status === 'ATRASADO');
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Lançamentos</h1>
          <p className={estilos.apoio}>
            Contas a receber e a pagar. O sistema registra, não movimenta dinheiro.
          </p>
        </div>
      </header>
      <div className={estilos.tipos}>
        <Botao
          acao="lancamento.receber"
          tipo={tipo === 'RECEBER' ? 'Primário' : 'Secundário'}
          onClick={() => setTipo('RECEBER')}
        >
          A receber
        </Botao>
        <Botao
          acao="lancamento.pagar"
          tipo={tipo === 'PAGAR' ? 'Primário' : 'Secundário'}
          onClick={() => setTipo('PAGAR')}
        >
          A pagar
        </Botao>
      </div>
      <div className={estilos.ferramentas}>
        <label>
          Status
          <select
            aria-label="Status"
            value={status}
            onChange={(evento) =>
              setStatus(evento.target.value as '' | 'PENDENTE' | 'PAGO' | 'RECEBIDO' | 'ATRASADO')
            }
          >
            <option value="">Pendente, pago, recebido ou atrasado</option>
            <option value="PENDENTE">Pendente</option>
            <option value="PAGO">Pago</option>
            <option value="RECEBIDO">Recebido</option>
            <option value="ATRASADO">Atrasado</option>
          </select>
        </label>
        <label>
          De
          <input
            type="date"
            aria-label="Vencimento de"
            value={de}
            onChange={(e) => setDe(e.target.value)}
          />
        </label>
        <label>
          Até
          <input
            type="date"
            aria-label="Vencimento até"
            value={ate}
            onChange={(e) => setAte(e.target.value)}
          />
        </label>
      </div>
      {ate && periodo ? (
        <p className={estilos.erro} role="alert">
          {periodo}
        </p>
      ) : null}
      <p>O atraso é calculado em dias corridos a partir do vencimento.</p>
      {linhas.length === 0 ? (
        <EstadoTabela
          estado="Vazio"
          titulo="Nenhum lançamento"
          mensagem="A consulta não trouxe linhas."
        />
      ) : (
        <table className={estilos.tabela}>
          <thead>
            <tr>
              <th>Descrição</th>
              <th>Vencimento</th>
              <th>Valor</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {linhas.map((item) => (
              <tr
                key={item.id}
                className={item.id === escolhido ? estilos.ativa : undefined}
                onClick={() => setEscolhido(item.id ?? null)}
              >
                <td>
                  <button
                    type="button"
                    data-acao="lancamento.escolher"
                    onClick={() => setEscolhido(item.id ?? null)}
                  >
                    {item.descricao}
                  </button>
                </td>
                <td>
                  {formatarData(item.dataVencimento)}
                  {item.status === 'ATRASADO' &&
                    item.dataVencimento &&
                    ' · ' +
                      Math.max(
                        0,
                        Math.floor(
                          (Date.parse(new Date().toLocaleDateString('sv-SE')) -
                            Date.parse(item.dataVencimento)) /
                            86400000,
                        ),
                      ) +
                      ' dias'}
                </td>
                <td>{formatarMoeda(item.valor)}</td>
                <td>
                  {item.status ? (
                    <Chip
                      texto={item.status}
                      tom={TOM[item.status]}
                      icone={<Icone nome={ICONE[item.status]} />}
                    />
                  ) : null}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <p>Total dos lançamentos listados {formatarMoeda(total)}</p>
      {podeContas ? (
        <div className={estilos.ferramentas}>
          <label>
            Data de liquidação
            <input
              type="date"
              aria-label="Data de liquidação"
              value={data}
              onChange={(evento) => setData(evento.target.value)}
            />
          </label>
          <Botao
            acao="lancamento.liquidar"
            disabled={!podeLiquidar}
            onClick={() => void liquidar()}
          >
            {tipo === 'PAGAR' ? 'Marcar como pago' : 'Marcar como recebido'}
          </Botao>
        </div>
      ) : null}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
    </section>
  );
}
