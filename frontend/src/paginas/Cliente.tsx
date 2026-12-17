import { Acao, Campo as CampoContrato } from './Acao';
import { executar } from './operacoes';
import { useState } from 'react';
import { NavLink, useParams } from 'react-router';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ErroApi } from '../api/erros';
import { api, normalizarErro } from '../api/cliente';
import type { components } from '../api/schema';
import { usePode } from '../auth/pode';
import { Botao } from '../componentes/Botao';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { Migalhas } from '../componentes/Navegacao';
import { erroDoCampo, formatarData, formatarMoeda, mostrarFaixaFrete } from './comercial';
import { TelaErro } from './Erro';
import { LinkAcao } from '../componentes/Botao';
import estilos from './Cadastro.module.css';

const NOTA = 'Somente leitura: contratos e frete são alterados pelo Financeiro';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=50-3070
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=50-3343
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=50-3704
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=50-4002
export function ClienteDetalhe({ aba }: { aba: 'dados' | 'contatos' | 'contratos' | 'frete' }) {
  const { id } = useParams();
  const numero = Number(id);
  const podePrecificar = usePode('PRECIFICACAO_GERENCIAR');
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
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Abrindo o cliente." />;
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível abrir o cliente." />;

  const cliente = consulta.data;
  const tabelas = (cliente.contratos ?? []).flatMap((contrato) => contrato.tabelasFrete ?? []);
  const base = `/clientes/${numero}`;

  return (
    <section className={estilos.pagina}>
      <Migalhas niveis={['Comercial', 'Clientes', cliente.razaoSocial ?? 'Cliente']} />
      <header className={estilos.cabeca}>
        <div>
          <h1>{cliente.nomeFantasia || cliente.razaoSocial}</h1>
          <p className={estilos.apoio}>{cliente.razaoSocial}</p>
        </div>
      </header>
      {mostrarFaixaFrete(podePrecificar, tabelas) ? (
        <FaixaAlerta
          nivel="Atenção"
          mostrarTitulo={false}
          mensagem="Cadastre ao menos uma tabela de frete válida"
        />
      ) : null}
      {!podePrecificar && (aba === 'contratos' || aba === 'frete') ? (
        <FaixaAlerta nivel="Info" mostrarTitulo={false} mensagem={NOTA} />
      ) : null}
      <nav className={estilos.abas} aria-label="Abas do cliente">
        <NavLink to={base} end data-acao="cliente.aba.dados">
          Dados
        </NavLink>
        <NavLink to={`${base}/contatos`} data-acao="cliente.aba.contatos">
          Contatos
        </NavLink>
        <NavLink to={`${base}/contratos`} data-acao="cliente.aba.contratos">
          Contratos
        </NavLink>
        <NavLink to={`${base}/frete`} data-acao="cliente.aba.frete">
          Tabelas de frete
        </NavLink>
      </nav>
      {aba === 'dados' ? <Dados cliente={cliente} /> : null}
      {aba === 'contatos' ? <Contatos cliente={cliente} /> : null}
      {aba === 'contratos' ? (
        <>
          {podePrecificar && (
            <Acao
              titulo="Novo contrato"
              salvar={(d) =>
                executar('clientes/' + cliente.id + '/contratos', 'POST', {
                  numeroContrato: d.get('n'),
                  dataInicio: d.get('de'),
                  dataFim: d.get('ate') || undefined,
                  prazoSlaHoras: Number(d.get('sla')),
                  percentualAlertaSla: Number(d.get('alerta')),
                  percentualMultaAtraso: Number(d.get('multa')),
                  status: 'ATIVO',
                })
              }
            >
              <CampoContrato nome="n" label="Número do contrato" />
              <CampoContrato nome="de" tipo="date" label="Início" />
              <CampoContrato nome="ate" tipo="date" label="Fim" opcional />
              <CampoContrato nome="sla" tipo="number" label="SLA (h)" />
              <CampoContrato nome="alerta" tipo="number" label="Alerta (%)" valor={20} />
              <CampoContrato nome="multa" tipo="number" label="Multa por atraso (%)" valor={0} />
            </Acao>
          )}
          <Contratos
            key={JSON.stringify(cliente.contratos)}
            cliente={cliente}
            podeEditar={podePrecificar}
          />
        </>
      ) : null}
      {aba === 'frete' ? <ListaFrete cliente={cliente} podeEditar={podePrecificar} /> : null}
    </section>
  );
}

type Cliente = components['schemas']['ClienteView'];

function Dados({ cliente }: { cliente: Cliente }) {
  const cache = useQueryClient();
  const [razaoSocial, setRazaoSocial] = useState(cliente.razaoSocial ?? '');
  const [nomeFantasia, setNomeFantasia] = useState(cliente.nomeFantasia ?? '');
  const [cnpj, setCnpj] = useState(cliente.cnpj ?? '');
  const [email, setEmail] = useState(cliente.email ?? '');
  const [telefone, setTelefone] = useState(cliente.telefone ?? '');
  const [ativo, setAtivo] = useState(cliente.ativo !== false);
  const [falha, setFalha] = useState<ErroApi | null>(null);
  const salvar = useMutation({
    mutationFn: async () => {
      const { response } = await api.PUT('/api/v1/clientes/{id}', {
        params: { path: { id: cliente.id ?? 0 } },
        body: { razaoSocial, nomeFantasia, cnpj, email, telefone, ativo },
      });
      if (!response.ok) throw await normalizarErro(response);
    },
    onSuccess: async () => {
      setFalha(null);
      await cache.invalidateQueries({ queryKey: ['cliente', cliente.id] });
    },
    onError: (erro) => setFalha(erro instanceof ErroApi ? erro : null),
  });
  const campos = falha?.campos ?? {};
  return (
    <form
      className={estilos.painel}
      onSubmit={(evento) => {
        evento.preventDefault();
        salvar.mutate();
      }}
    >
      {falha && falha.status !== 400 ? (
        <FaixaAlerta nivel="Atenção" mostrarTitulo={false} mensagem={falha.message} />
      ) : null}
      <div className={estilos.grade}>
        <Campo
          rotulo="Razão social"
          valor={razaoSocial}
          erro={erroDoCampo(campos, 'razaoSocial')}
          onChange={setRazaoSocial}
        />
        <Campo
          rotulo="Nome fantasia"
          valor={nomeFantasia}
          erro={erroDoCampo(campos, 'nomeFantasia')}
          onChange={setNomeFantasia}
        />
        <Campo rotulo="CNPJ" valor={cnpj} erro={erroDoCampo(campos, 'cnpj')} onChange={setCnpj} />
        <Campo
          rotulo="E-mail"
          tipo="email"
          valor={email}
          erro={erroDoCampo(campos, 'email')}
          onChange={setEmail}
        />
        <Campo
          rotulo="Telefone"
          valor={telefone}
          erro={erroDoCampo(campos, 'telefone')}
          onChange={setTelefone}
        />
        <label>
          Status
          <select
            value={ativo ? 'true' : 'false'}
            data-acao="cliente.ativo"
            onChange={(evento) => setAtivo(evento.target.value === 'true')}
          >
            <option value="true">Ativo</option>
            <option value="false">Inativo</option>
          </select>
        </label>
      </div>
      <Botao acao="cliente.salvar.dados" type="submit" disabled={salvar.isPending}>
        Salvar dados
      </Botao>
    </form>
  );
}

type Contato = {
  nome: string;
  cargo: string;
  email: string;
  telefone: string;
  principal: boolean;
};

function Contatos({ cliente }: { cliente: Cliente }) {
  const cache = useQueryClient();
  const [linhas, setLinhas] = useState<Contato[]>(
    (cliente.contatos ?? []).map((contato) => ({
      nome: contato.nome ?? '',
      cargo: contato.cargo ?? '',
      email: contato.email ?? '',
      telefone: contato.telefone ?? '',
      principal: contato.principal === true,
    })),
  );
  const [falha, setFalha] = useState<ErroApi | null>(null);
  const salvar = useMutation({
    mutationFn: async () => {
      const { response } = await api.PUT('/api/v1/clientes/{id}/contatos', {
        params: { path: { id: cliente.id ?? 0 } },
        body: { contatos: linhas },
      });
      if (!response.ok) throw await normalizarErro(response);
    },
    onSuccess: async () => {
      setFalha(null);
      await cache.invalidateQueries({ queryKey: ['cliente', cliente.id] });
    },
    onError: (erro) => setFalha(erro instanceof ErroApi ? erro : null),
  });

  function atualizar(indice: number, parcial: Partial<Contato>) {
    setLinhas((atual) =>
      atual.map((item, posicao) => (posicao === indice ? { ...item, ...parcial } : item)),
    );
  }

  return (
    <form
      className={estilos.painel}
      onSubmit={(evento) => {
        evento.preventDefault();
        salvar.mutate();
      }}
    >
      {falha ? (
        <FaixaAlerta
          nivel={falha.status === 409 ? 'Atenção' : 'Crítico'}
          mostrarTitulo={false}
          mensagem={falha.status === 400 ? 'Um ou mais campos são inválidos' : falha.message}
        />
      ) : null}
      {linhas.map((contato, indice) => (
        <div className={estilos.grade} key={indice}>
          <Campo
            rotulo={`Nome ${indice + 1}`}
            valor={contato.nome}
            erro={falha?.campos[`contatos[${indice}].nome`]}
            onChange={(valor) => atualizar(indice, { nome: valor })}
          />
          <Campo
            rotulo={`Cargo ${indice + 1}`}
            valor={contato.cargo}
            erro={falha?.campos[`contatos[${indice}].cargo`]}
            onChange={(valor) => atualizar(indice, { cargo: valor })}
          />
          <Campo
            rotulo={`E-mail ${indice + 1}`}
            tipo="email"
            valor={contato.email}
            erro={falha?.campos[`contatos[${indice}].email`]}
            onChange={(valor) => atualizar(indice, { email: valor })}
          />
          <Campo
            rotulo={`Telefone ${indice + 1}`}
            valor={contato.telefone}
            erro={falha?.campos[`contatos[${indice}].telefone`]}
            onChange={(valor) => atualizar(indice, { telefone: valor })}
          />
          <label>
            Principal
            <input
              type="checkbox"
              checked={contato.principal}
              data-acao={`cliente.contato.principal.${indice}`}
              onChange={(evento) => atualizar(indice, { principal: evento.target.checked })}
            />
          </label>
        </div>
      ))}
      <Botao
        acao="cliente.contato.novo"
        tipo="Secundário"
        onClick={() =>
          setLinhas((atual) => [
            ...atual,
            { nome: '', cargo: '', email: '', telefone: '', principal: false },
          ])
        }
      >
        Novo contato
      </Botao>
      <Botao acao="cliente.salvar.contatos" type="submit" disabled={salvar.isPending}>
        Salvar contatos
      </Botao>
    </form>
  );
}

function Contratos({ cliente, podeEditar }: { cliente: Cliente; podeEditar: boolean }) {
  const cache = useQueryClient();
  const [escolhido, setEscolhido] = useState(cliente.contratos?.[0]?.id ?? 0);
  const contrato =
    cliente.contratos?.find((item) => item.id === escolhido) ?? cliente.contratos?.[0];
  const [numeroContrato, setNumeroContrato] = useState(contrato?.numeroContrato ?? '');
  const [dataInicio, setDataInicio] = useState(contrato?.dataInicio ?? '');
  const [dataFim, setDataFim] = useState(contrato?.dataFim ?? '');
  const [prazoSlaHoras, setPrazoSlaHoras] = useState(String(contrato?.prazoSlaHoras ?? ''));
  const [percentualAlertaSla, setPercentualAlertaSla] = useState(
    String(contrato?.percentualAlertaSla ?? '20'),
  );
  const [percentualMultaAtraso, setPercentualMultaAtraso] = useState(
    String(contrato?.percentualMultaAtraso ?? '0'),
  );
  const [status, setStatus] = useState<'ATIVO' | 'ENCERRADO'>(
    contrato?.status === 'ENCERRADO' ? 'ENCERRADO' : 'ATIVO',
  );
  const [falha, setFalha] = useState<ErroApi | null>(null);
  const salvar = useMutation({
    mutationFn: async () => {
      const { response } = await api.PUT('/api/v1/clientes/{id}/contratos/{idContrato}', {
        params: { path: { id: cliente.id ?? 0, idContrato: contrato?.id ?? 0 } },
        body: {
          numeroContrato,
          dataInicio,
          dataFim: dataFim || undefined,
          prazoSlaHoras: Number(prazoSlaHoras),
          percentualAlertaSla: Number(percentualAlertaSla),
          percentualMultaAtraso: Number(percentualMultaAtraso),
          status,
        },
      });
      if (!response.ok) throw await normalizarErro(response);
    },
    onSuccess: async () => {
      setFalha(null);
      await cache.invalidateQueries({ queryKey: ['cliente', cliente.id] });
    },
    onError: (erro) => setFalha(erro instanceof ErroApi ? erro : null),
  });

  if (!cliente.contratos?.length) return <p>Nenhum contrato.</p>;

  return (
    <form
      className={estilos.painel}
      onSubmit={(evento) => {
        evento.preventDefault();
        if (podeEditar) salvar.mutate();
      }}
    >
      <label>
        Contrato
        <select
          value={contrato?.id ?? ''}
          data-acao="cliente.contrato.escolher"
          onChange={(evento) => {
            const proximo = cliente.contratos?.find(
              (item) => String(item.id) === evento.target.value,
            );
            setEscolhido(Number(evento.target.value));
            setNumeroContrato(proximo?.numeroContrato ?? '');
            setDataInicio(proximo?.dataInicio ?? '');
            setDataFim(proximo?.dataFim ?? '');
            setPrazoSlaHoras(String(proximo?.prazoSlaHoras ?? ''));
            setPercentualAlertaSla(String(proximo?.percentualAlertaSla ?? '20'));
            setPercentualMultaAtraso(String(proximo?.percentualMultaAtraso ?? '0'));
            setStatus(proximo?.status === 'ENCERRADO' ? 'ENCERRADO' : 'ATIVO');
          }}
        >
          {cliente.contratos.map((item) => (
            <option key={item.id} value={item.id}>
              {item.numeroContrato} · {formatarData(item.dataInicio)}
            </option>
          ))}
        </select>
      </label>
      {falha && falha.status !== 400 ? (
        <FaixaAlerta nivel="Atenção" mostrarTitulo={false} mensagem={falha.message} />
      ) : null}
      <div className={estilos.grade}>
        <Campo
          rotulo="Número do contrato"
          valor={numeroContrato}
          erro={falha?.campos.numeroContrato}
          onChange={setNumeroContrato}
          disabled={!podeEditar}
        />
        <Campo
          rotulo="Início"
          tipo="date"
          valor={dataInicio}
          erro={falha?.campos.dataInicio}
          onChange={setDataInicio}
          disabled={!podeEditar}
        />
        <Campo
          rotulo="Fim"
          tipo="date"
          valor={dataFim}
          onChange={setDataFim}
          disabled={!podeEditar}
        />
        <Campo
          rotulo="SLA em horas"
          valor={prazoSlaHoras}
          erro={falha?.campos.prazoSlaHoras}
          onChange={setPrazoSlaHoras}
          disabled={!podeEditar}
        />
        <Campo
          rotulo="Alerta de SLA (%)"
          valor={percentualAlertaSla}
          onChange={setPercentualAlertaSla}
          disabled={!podeEditar}
        />
        <Campo
          rotulo="Multa por atraso (%)"
          valor={percentualMultaAtraso}
          erro={falha?.campos.percentualMultaAtraso}
          onChange={setPercentualMultaAtraso}
          disabled={!podeEditar}
        />
        <label>
          Status do contrato
          <select
            value={status}
            disabled={!podeEditar}
            data-acao="cliente.contrato.status"
            onChange={(evento) =>
              setStatus(evento.target.value === 'ENCERRADO' ? 'ENCERRADO' : 'ATIVO')
            }
          >
            <option value="ATIVO">Ativo</option>
            <option value="ENCERRADO">Encerrado</option>
          </select>
        </label>
      </div>
      {podeEditar ? (
        <Botao acao="cliente.salvar.contrato" type="submit" disabled={salvar.isPending}>
          Salvar contrato
        </Botao>
      ) : null}
    </form>
  );
}

function ListaFrete({ cliente, podeEditar }: { cliente: Cliente; podeEditar: boolean }) {
  const linhas = (cliente.contratos ?? []).flatMap((contrato) =>
    (contrato.tabelasFrete ?? []).map((tabela) => ({ contrato, tabela })),
  );
  return (
    <div className={estilos.painel}>
      {linhas.length === 0 ? <p>Nenhuma tabela de frete.</p> : null}
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Tabela</th>
            <th>Contrato</th>
            <th>Vigência</th>
            <th>Valor</th>
          </tr>
        </thead>
        <tbody>
          {linhas.map(({ contrato, tabela }) => (
            <tr key={tabela.id}>
              <td>
                <LinkAcao
                  acao={`frete.abrir.${tabela.id}`}
                  to={`/clientes/${cliente.id}/frete/${contrato.id}/${tabela.id}`}
                >
                  {tabela.nome}
                </LinkAcao>
              </td>
              <td>{contrato.numeroContrato}</td>
              <td>
                {formatarData(tabela.vigenciaInicio)} a {formatarData(tabela.vigenciaFim)}
              </td>
              <td>
                {resumoValor(tabela.regras?.[0])}
                {podeEditar && (
                  <Acao
                    titulo="Excluir tabela"
                    botao="Excluir"
                    confirmar={'Excluir a tabela ' + tabela.nome + '?'}
                    salvar={() =>
                      executar(
                        'clientes/' +
                          cliente.id +
                          '/contratos/' +
                          contrato.id +
                          '/tabelas-frete/' +
                          tabela.id,
                        'DELETE',
                      )
                    }
                  />
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {podeEditar &&
        cliente.contratos?.map((c) => (
          <LinkAcao key={c.id} acao="frete.nova" to={`/clientes/${cliente.id}/frete/${c.id}/nova`}>
            Nova tabela · {c.numeroContrato}
          </LinkAcao>
        ))}
    </div>
  );
}

function resumoValor(
  regra:
    | { tipoCalculo?: string; valorBase?: number; valorPorKm?: number; valorPorKg?: number }
    | undefined,
): string {
  if (!regra) return '—';
  if (regra.tipoCalculo === 'POR_KM') return `${formatarMoeda(regra.valorPorKm)} / km`;
  if (regra.tipoCalculo === 'POR_KG') return `${formatarMoeda(regra.valorPorKg)} / kg`;
  if (regra.tipoCalculo === 'MISTO') {
    return `${formatarMoeda(regra.valorBase)} + ${formatarMoeda(regra.valorPorKm)} / km`;
  }
  return formatarMoeda(regra.valorBase);
}

function Campo({
  rotulo,
  valor,
  onChange,
  erro,
  tipo = 'text',
  disabled = false,
}: {
  rotulo: string;
  valor: string;
  onChange: (valor: string) => void;
  erro?: string;
  tipo?: string;
  disabled?: boolean;
}) {
  return (
    <label>
      {rotulo}
      <input
        type={tipo}
        value={valor}
        disabled={disabled}
        title={disabled ? NOTA : undefined}
        aria-invalid={erro ? true : undefined}
        autoComplete="off"
        data-acao={`cliente.campo.${rotulo}`}
        onChange={(evento) => onChange(evento.target.value)}
      />
      {erro ? (
        <span className={estilos.erro} role="alert">
          {erro}
        </span>
      ) : null}
    </label>
  );
}
