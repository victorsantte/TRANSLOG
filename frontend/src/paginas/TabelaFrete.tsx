import { useState } from 'react';
import { useNavigate, useParams } from 'react-router';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ErroApi } from '../api/erros';
import { api, normalizarErro } from '../api/cliente';
import { usePode } from '../auth/pode';
import { Botao } from '../componentes/Botao';
import { Chip } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { Migalhas } from '../componentes/Navegacao';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { formatarData, formatarMoeda } from './comercial';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const NOTA = 'Somente leitura: contratos e frete são alterados pelo Financeiro';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=51-4500
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=52-4520
export function TabelaFrete() {
  const { id, idContrato, idTabela } = useParams();
  const numero = Number(id);
  const contratoId = Number(idContrato);
  const nova = idTabela === 'nova';
  const tabelaId = nova ? 0 : Number(idTabela);
  const podeEditar = usePode('PRECIFICACAO_GERENCIAR');
  const podeCliente = usePode('CLIENTE_GERENCIAR');
  const podeFaturar = usePode('FATURAMENTO_EMITIR');
  const podeCalcular = podeEditar || podeCliente || podeFaturar;
  const consulta = useQuery({
    queryKey: ['cliente', numero],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/clientes/{id}', {
        params: { path: { id: numero } },
      });
      if (!response.ok || !data) throw new Error('cliente');
      return data;
    },
  });

  if (consulta.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Abrindo a tabela de frete." />
    );
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível abrir a tabela de frete." />;

  const cliente = consulta.data;
  const contrato = cliente.contratos?.find((item) => item.id === contratoId);
  const tabela = contrato?.tabelasFrete?.find((item) => item.id === tabelaId);

  return (
    <section className={estilos.pagina}>
      <Migalhas
        niveis={[
          'Comercial',
          'Clientes',
          cliente.razaoSocial ?? 'Cliente',
          tabela?.nome ?? 'Tabela de frete',
        ]}
      />
      <header className={estilos.cabeca}>
        <div>
          <h1>Tabela de frete</h1>
          <p className={estilos.apoio}>
            {tabela
              ? `${tabela.nome} · vigência ${formatarData(tabela.vigenciaInicio)} a ${formatarData(tabela.vigenciaFim)}`
              : 'Nova tabela de frete'}
          </p>
        </div>
      </header>
      {!podeEditar ? <FaixaAlerta nivel="Info" mostrarTitulo={false} mensagem={NOTA} /> : null}
      <Regras
        clienteId={numero}
        contratoId={contratoId}
        tabelaId={tabela?.id}
        nova={nova || !tabela}
        podeEditar={podeEditar}
        inicial={{
          ativa: tabela?.ativa ?? true,
          nome: tabela?.nome ?? '',
          vigenciaInicio: tabela?.vigenciaInicio ?? '',
          vigenciaFim: tabela?.vigenciaFim ?? '',
          regras: (tabela?.regras ?? []).map((regra) => ({
            tipoCalculo: regra.tipoCalculo ?? 'FIXO',
            ufOrigem: regra.ufOrigem ?? '',
            ufDestino: regra.ufDestino ?? '',
            pesoMinKg: regra.pesoMinKg ?? 0,
            pesoMaxKg: regra.pesoMaxKg ?? 0,
            valorBase: regra.valorBase ?? 0,
            valorPorKm: regra.valorPorKm ?? 0,
            valorPorKg: regra.valorPorKg ?? 0,
            percentualAdValorem: regra.percentualAdValorem ?? 0,
          })),
        }}
      />
      {podeCalcular ? <Calculo clienteId={numero} /> : null}
    </section>
  );
}

type Regra = {
  tipoCalculo: 'FIXO' | 'POR_KM' | 'POR_KG' | 'MISTO';
  ufOrigem: string;
  ufDestino: string;
  pesoMinKg: number;
  pesoMaxKg: number;
  valorBase: number;
  valorPorKm: number;
  valorPorKg: number;
  percentualAdValorem: number;
};

function Regras({
  clienteId,
  contratoId,
  tabelaId,
  nova,
  podeEditar,
  inicial,
}: {
  clienteId: number;
  contratoId: number;
  tabelaId?: number;
  nova: boolean;
  podeEditar: boolean;
  inicial: {
    ativa: boolean;
    nome: string;
    vigenciaInicio: string;
    vigenciaFim: string;
    regras: Regra[];
  };
}) {
  const navegar = useNavigate();
  const cache = useQueryClient();
  const [nome, setNome] = useState(inicial.nome);
  const [vigenciaInicio, setVigenciaInicio] = useState(inicial.vigenciaInicio);
  const [vigenciaFim, setVigenciaFim] = useState(inicial.vigenciaFim);
  const [ativa, setAtiva] = useState(inicial.ativa);
  const [regras, setRegras] = useState<Regra[]>(
    inicial.regras.length
      ? inicial.regras
      : [
          {
            tipoCalculo: 'FIXO',
            ufOrigem: '',
            ufDestino: '',
            pesoMinKg: 0,
            pesoMaxKg: 0,
            valorBase: 0,
            valorPorKm: 0,
            valorPorKg: 0,
            percentualAdValorem: 0,
          },
        ],
  );
  const [falha, setFalha] = useState<ErroApi | null>(null);
  const salvar = useMutation({
    mutationFn: async () => {
      const body = {
        nome,
        vigenciaInicio,
        vigenciaFim: vigenciaFim || undefined,
        ativa,
        regras,
      };
      const resposta = nova
        ? await api.POST('/api/v1/clientes/{id}/contratos/{idContrato}/tabelas-frete', {
            params: { path: { id: clienteId, idContrato: contratoId } },
            body,
          })
        : await api.PUT('/api/v1/clientes/{id}/contratos/{idContrato}/tabelas-frete/{idTabela}', {
            params: { path: { id: clienteId, idContrato: contratoId, idTabela: tabelaId ?? 0 } },
            body,
          });
      if (!resposta.response.ok) throw await normalizarErro(resposta.response);
    },
    onSuccess: async () => {
      await cache.invalidateQueries({ queryKey: ['cliente', clienteId] });
      await navegar(`/clientes/${clienteId}/frete`);
    },
    onError: (erro) => setFalha(erro instanceof ErroApi ? erro : null),
  });

  return (
    <form
      className={estilos.painel}
      onSubmit={(evento) => {
        evento.preventDefault();
        if (podeEditar) salvar.mutate();
      }}
    >
      {podeEditar ? (
        <div className={estilos.grade}>
          <label>
            Nome
            <input
              value={nome}
              data-acao="frete.nome"
              onChange={(evento) => setNome(evento.target.value)}
            />
          </label>
          <label>
            Vigência início
            <input
              type="date"
              value={vigenciaInicio}
              data-acao="frete.inicio"
              onChange={(evento) => setVigenciaInicio(evento.target.value)}
            />
          </label>
          <label>
            Vigência fim
            <input
              type="date"
              value={vigenciaFim}
              data-acao="frete.fim"
              onChange={(evento) => setVigenciaFim(evento.target.value)}
            />
          </label>
        </div>
      ) : null}
      {falha ? (
        <FaixaAlerta nivel="Atenção" mostrarTitulo={false} mensagem={falha.message} />
      ) : null}
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>UF origem</th>
            <th>UF destino</th>
            <th>Faixa de peso</th>
            <th>Tipo</th>
            <th>Valor</th>
          </tr>
        </thead>
        <tbody>
          {regras.map((regra, indice) => (
            <tr key={indice}>
              <td>
                {podeEditar ? (
                  <input
                    value={regra.ufOrigem}
                    data-acao={`frete.origem.${indice}`}
                    onChange={(evento) =>
                      mudar(setRegras, indice, { ufOrigem: evento.target.value.toUpperCase() })
                    }
                  />
                ) : (
                  regra.ufOrigem
                )}
              </td>
              <td>
                {podeEditar ? (
                  <input
                    value={regra.ufDestino}
                    data-acao={`frete.destino.${indice}`}
                    onChange={(evento) =>
                      mudar(setRegras, indice, { ufDestino: evento.target.value.toUpperCase() })
                    }
                  />
                ) : (
                  regra.ufDestino
                )}
              </td>
              <td>
                {podeEditar ? (
                  <span>
                    <input
                      value={regra.pesoMinKg}
                      data-acao={`frete.peso.min.${indice}`}
                      onChange={(evento) =>
                        mudar(setRegras, indice, { pesoMinKg: Number(evento.target.value) })
                      }
                    />
                    {' – '}
                    <input
                      value={regra.pesoMaxKg}
                      data-acao={`frete.peso.max.${indice}`}
                      onChange={(evento) =>
                        mudar(setRegras, indice, { pesoMaxKg: Number(evento.target.value) })
                      }
                    />
                    {' kg'}
                  </span>
                ) : (
                  `${regra.pesoMinKg} – ${regra.pesoMaxKg} kg`
                )}
              </td>
              <td>
                {podeEditar ? (
                  <select
                    value={regra.tipoCalculo}
                    data-acao={`frete.tipo.${indice}`}
                    onChange={(evento) =>
                      mudar(setRegras, indice, {
                        tipoCalculo: evento.target.value as Regra['tipoCalculo'],
                      })
                    }
                  >
                    <option value="FIXO">FIXO</option>
                    <option value="POR_KM">POR_KM</option>
                    <option value="POR_KG">POR_KG</option>
                    <option value="MISTO">MISTO</option>
                  </select>
                ) : (
                  <Chip texto={regra.tipoCalculo} tom="neutro" icone={<Icone nome="cifrao" />} />
                )}
              </td>
              <td>
                {podeEditar ? (
                  <>
                    {(
                      ['valorBase', 'valorPorKm', 'valorPorKg', 'percentualAdValorem'] as const
                    ).map((k, i) => (
                      <label key={k} style={{ display: 'block' }}>
                        {['Base (R$)', 'R$/km', 'R$/kg', 'Ad valorem (%)'][i]}
                        <input
                          style={{ width: '8rem' }}
                          type="number"
                          min="0"
                          max={i === 3 ? 100 : undefined}
                          step="any"
                          required
                          value={regra[k]}
                          onChange={(e) =>
                            mudar(setRegras, indice, { [k]: Number(e.target.value) })
                          }
                        />
                      </label>
                    ))}
                    <button
                      type="button"
                      disabled={regras.length === 1}
                      onClick={() => setRegras(regras.filter((_, j) => j !== indice))}
                    >
                      Remover faixa
                    </button>
                  </>
                ) : (
                  textoValor(regra)
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {podeEditar ? (
        <>
          <label>
            <input type="checkbox" checked={ativa} onChange={(e) => setAtiva(e.target.checked)} />{' '}
            Tabela ativa
          </label>
          <button
            type="button"
            className="tl-botao"
            onClick={() =>
              setRegras([
                ...regras,
                {
                  tipoCalculo: 'FIXO',
                  ufOrigem: '',
                  ufDestino: '',
                  pesoMinKg: 0,
                  pesoMaxKg: 0,
                  valorBase: 0,
                  valorPorKg: 0,
                  valorPorKm: 0,
                  percentualAdValorem: 0,
                },
              ])
            }
          >
            Adicionar faixa
          </button>
          <Botao acao="frete.salvar" type="submit" disabled={salvar.isPending}>
            Salvar tabela
          </Botao>
        </>
      ) : null}
    </form>
  );
}

function mudar(
  setRegras: (valor: Regra[] | ((atual: Regra[]) => Regra[])) => void,
  indice: number,
  parcial: Partial<Regra>,
) {
  setRegras((atual) =>
    atual.map((item, posicao) => (posicao === indice ? { ...item, ...parcial } : item)),
  );
}

function textoValor(regra: Regra): string {
  if (regra.tipoCalculo === 'POR_KM') return `${formatarMoeda(regra.valorPorKm)} / km`;
  if (regra.tipoCalculo === 'POR_KG') return `${formatarMoeda(regra.valorPorKg)} / kg`;
  if (regra.tipoCalculo === 'MISTO') {
    return `${formatarMoeda(regra.valorBase)} + ${formatarMoeda(regra.valorPorKm)} / km + ${formatarMoeda(regra.valorPorKg)} / kg`;
  }
  return formatarMoeda(regra.valorBase);
}

function Calculo({ clienteId }: { clienteId: number }) {
  const [ufOrigem, setUfOrigem] = useState('');
  const [ufDestino, setUfDestino] = useState('');
  const [pesoKg, setPesoKg] = useState('');
  const [distanciaKm, setDistanciaKm] = useState('');
  const [total, setTotal] = useState<number | null>(null);
  const [falha, setFalha] = useState('');
  const calcular = useMutation({
    mutationFn: async () => {
      const { data, response } = await api.POST('/api/v1/clientes/{id}/frete/calcular', {
        params: { path: { id: clienteId } },
        body: {
          ufOrigem,
          ufDestino,
          pesoKg: Number(pesoKg),
          distanciaKm: Number(distanciaKm),
        },
      });
      if (!response.ok || !data) throw await normalizarErro(response);
      return data;
    },
    onSuccess: (data) => {
      setFalha('');
      setTotal(data.total ?? null);
    },
    onError: (erro) =>
      setFalha(erro instanceof ErroApi ? erro.message : 'Não foi possível calcular'),
  });

  return (
    <form
      className={estilos.painel}
      onSubmit={(evento) => {
        evento.preventDefault();
        calcular.mutate();
      }}
    >
      <h2>Calcular frete</h2>
      <div className={estilos.grade}>
        <label>
          UF origem
          <input
            value={ufOrigem}
            data-acao="frete.calcular.origem"
            onChange={(evento) => setUfOrigem(evento.target.value.toUpperCase())}
          />
        </label>
        <label>
          UF destino
          <input
            value={ufDestino}
            data-acao="frete.calcular.destino"
            onChange={(evento) => setUfDestino(evento.target.value.toUpperCase())}
          />
        </label>
        <label>
          Peso (kg)
          <input
            value={pesoKg}
            data-acao="frete.calcular.peso"
            onChange={(evento) => setPesoKg(evento.target.value)}
          />
        </label>
        <label>
          Distância (km)
          <input
            value={distanciaKm}
            data-acao="frete.calcular.distancia"
            onChange={(evento) => setDistanciaKm(evento.target.value)}
          />
        </label>
      </div>
      <Botao acao="frete.calcular" type="submit" disabled={calcular.isPending}>
        Calcular
      </Botao>
      {falha ? <p className={estilos.erro}>{falha}</p> : null}
      {total != null ? <p>Total {formatarMoeda(total)}</p> : null}
    </form>
  );
}
