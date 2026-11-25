import { useState } from 'react';
import { useNavigate } from 'react-router';
import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { ErroApi } from '../api/erros';
import { api, normalizarErro } from '../api/cliente';
import { serializarConsulta } from '../api/pagina';
import { usePode } from '../auth/pode';
import { Botao, BotaoIcone } from '../componentes/Botao';
import { Chip } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { formatarCnpj, formatarData } from './comercial';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const TAMANHO = 20;

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=49-2778
export function Clientes() {
  const navegar = useNavigate();
  const podeCliente = usePode('CLIENTE_GERENCIAR');
  const podePreco = usePode('PRECIFICACAO_GERENCIAR');
  const podeCriar = podeCliente && podePreco;
  const [pagina, setPagina] = useState(0);
  const [busca, setBusca] = useState('');
  const [status, setStatus] = useState('');
  const lista = useQuery({
    queryKey: ['clientes', pagina],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/clientes', {
        params: { query: { pageable: { page: pagina, size: TAMANHO, sort: ['id,desc'] } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('Não foi possível listar os clientes');
      return data;
    },
  });

  const termo = busca.trim().toLowerCase();
  const linhas = (lista.data?.content ?? []).filter((cliente) => {
    const texto = `${cliente.razaoSocial ?? ''} ${cliente.cnpj ?? ''}`.toLowerCase();
    if (termo && !texto.includes(termo)) return false;
    if (status === 'ativo' && cliente.ativo === false) return false;
    if (status === 'inativo' && cliente.ativo !== false) return false;
    return true;
  });
  const detalhes = useQueries({
    queries: linhas.map((cliente) => ({
      queryKey: ['cliente', cliente.id],
      enabled: cliente.id != null,
      queryFn: async () => {
        const { data, response } = await api.GET('/api/v1/clientes/{id}', {
          params: { path: { id: cliente.id ?? 0 } },
        });
        if (!response.ok || !data) throw new Error('cliente');
        return data;
      },
    })),
  });

  if (lista.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os clientes." />
    );
  }
  if (lista.isError) return <TelaErro mensagem="Não foi possível listar os clientes." />;

  const meta = lista.data.page;

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Clientes</h1>
          <p className={estilos.apoio}>
            Consulte e mantenha clientes, contratos e tabelas de frete
          </p>
        </div>
        {podeCriar ? (
          <Botao acao="cliente.novo" onClick={() => void navegar('/clientes/novo')}>
            Novo cliente
          </Botao>
        ) : null}
      </header>
      <div className={estilos.ferramentas}>
        <label>
          Buscar
          <input
            value={busca}
            placeholder="Razão social ou CNPJ"
            data-acao="cliente.buscar"
            onChange={(evento) => setBusca(evento.target.value)}
          />
        </label>
        <label>
          Status
          <select
            value={status}
            data-acao="cliente.filtro.status"
            onChange={(evento) => setStatus(evento.target.value)}
          >
            <option value="">Todos os status</option>
            <option value="ativo">Ativo</option>
            <option value="inativo">Inativo</option>
          </select>
        </label>
      </div>
      {linhas.length === 0 ? (
        <EstadoTabela
          estado="Vazio"
          titulo="Nenhum cliente"
          mensagem="A página não tem este filtro."
        />
      ) : (
        <table className={estilos.tabela}>
          <thead>
            <tr>
              <th>Razão social</th>
              <th>CNPJ</th>
              <th>Contrato ativo</th>
              <th>SLA</th>
              <th>Status</th>
              <th>Ações</th>
            </tr>
          </thead>
          <tbody>
            {linhas.map((cliente, indice) => {
              const detalhe = detalhes[indice]?.data;
              const contrato = contratoAtivo(detalhe?.contratos);
              const ativo = cliente.ativo !== false;
              return (
                <tr key={cliente.id}>
                  <td>{cliente.razaoSocial}</td>
                  <td>{cliente.cnpj ? formatarCnpj(cliente.cnpj) : '—'}</td>
                  <td>
                    {detalhes[indice]?.isPending ? (
                      '…'
                    ) : contrato ? (
                      `${contrato.numeroContrato} · até ${formatarData(contrato.dataFim)}`
                    ) : detalhe?.contratos?.length ? (
                      `${detalhe.contratos[0]?.numeroContrato ?? '—'} · encerrado`
                    ) : (
                      <Chip texto="SEM CONTRATO" tom="atencao" icone={<Icone nome="alerta" />} />
                    )}
                  </td>
                  <td>
                    {detalhes[indice]?.isPending
                      ? '…'
                      : contrato?.prazoSlaHoras
                        ? `${contrato.prazoSlaHoras} h`
                        : '—'}
                  </td>
                  <td>
                    <Chip
                      texto={ativo ? 'ATIVO' : 'INATIVO'}
                      tom={ativo ? 'sucesso' : 'neutro'}
                      icone={<Icone nome={ativo ? 'check' : 'proibido'} />}
                    />
                  </td>
                  <td className={estilos.acoes}>
                    <BotaoIcone
                      acao={`cliente.ver.${cliente.id}`}
                      tipo="Secundário"
                      rotulo={`Ver ${cliente.razaoSocial ?? ''}`}
                      onClick={() => void navegar(`/clientes/${cliente.id}`)}
                    >
                      <Icone nome="olho" />
                    </BotaoIcone>
                    <BotaoIcone
                      acao={`cliente.editar.${cliente.id}`}
                      tipo="Secundário"
                      rotulo={`Editar ${cliente.razaoSocial ?? ''}`}
                      onClick={() => void navegar(`/clientes/${cliente.id}`)}
                    >
                      <Icone nome="lapis" />
                    </BotaoIcone>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      )}
      <div className={estilos.rodape}>
        <p>
          Mostrando {linhas.length === 0 ? 0 : pagina * TAMANHO + 1}–
          {pagina * TAMANHO + linhas.length} de {meta.totalElements} registros
        </p>
        <Paginacao
          pagina={pagina + 1}
          total={Math.max(meta.totalPages, 1)}
          onIr={(proxima) => setPagina(proxima - 1)}
        />
      </div>
    </section>
  );
}

function contratoAtivo(
  contratos:
    | { status?: string; numeroContrato?: string; dataFim?: string; prazoSlaHoras?: number }[]
    | undefined,
) {
  return contratos?.find((item) => item.status === 'ATIVO');
}

export function NovoCliente() {
  const navegar = useNavigate();
  const cache = useQueryClient();
  const podeCliente = usePode('CLIENTE_GERENCIAR');
  const podePreco = usePode('PRECIFICACAO_GERENCIAR');
  const podeCriar = podeCliente && podePreco;
  const [razaoSocial, setRazaoSocial] = useState('');
  const [nomeFantasia, setNomeFantasia] = useState('');
  const [cnpj, setCnpj] = useState('');
  const [email, setEmail] = useState('');
  const [telefone, setTelefone] = useState('');
  const [contatoNome, setContatoNome] = useState('');
  const [cargo, setCargo] = useState('');
  const [contatoEmail, setContatoEmail] = useState('');
  const [contatoTelefone, setContatoTelefone] = useState('');
  const [numeroContrato, setNumeroContrato] = useState('');
  const [dataInicio, setDataInicio] = useState('');
  const [dataFim, setDataFim] = useState('');
  const [prazoSlaHoras, setPrazoSlaHoras] = useState('48');
  const [percentualAlertaSla, setPercentualAlertaSla] = useState('20');
  const [percentualMultaAtraso, setPercentualMultaAtraso] = useState('0');
  const [tabela, setTabela] = useState('');
  const [vigenciaInicio, setVigenciaInicio] = useState('');
  const [ufOrigem, setUfOrigem] = useState('PE');
  const [ufDestino, setUfDestino] = useState('CE');
  const [pesoMinKg, setPesoMinKg] = useState('0');
  const [pesoMaxKg, setPesoMaxKg] = useState('1000');
  const [valorBase, setValorBase] = useState('10');
  const [falha, setFalha] = useState<ErroApi | null>(null);

  const salvar = useMutation({
    mutationFn: async () => {
      const contato = {
        email: contatoEmail,
        telefone: contatoTelefone,
        nome: contatoNome,
        cargo,
        principal: true,
      };
      const { data, response } = await api.POST('/api/v1/clientes', {
        body: {
          cliente: { razaoSocial, nomeFantasia, cnpj, email, telefone, ativo: true },
          contatos: contatoNome || contatoEmail ? [contato] : [],
          contrato: {
            numeroContrato,
            dataInicio,
            dataFim: dataFim || undefined,
            prazoSlaHoras: Number(prazoSlaHoras),
            percentualAlertaSla: Number(percentualAlertaSla),
            percentualMultaAtraso: Number(percentualMultaAtraso),
            status: 'ATIVO',
          },
          tabelaFrete: {
            nome: tabela,
            vigenciaInicio,
            ativa: true,
            regras: [
              {
                tipoCalculo: 'FIXO',
                ufOrigem,
                ufDestino,
                pesoMinKg: Number(pesoMinKg),
                pesoMaxKg: Number(pesoMaxKg),
                valorBase: Number(valorBase),
                valorPorKm: 0,
                valorPorKg: 0,
                percentualAdValorem: 0,
              },
            ],
          },
        },
      });
      if (!response.ok || !data) throw await normalizarErro(response);
      return data;
    },
    onSuccess: async (data) => {
      await cache.invalidateQueries({ queryKey: ['clientes'] });
      await navegar(`/clientes/${data.id}`);
    },
    onError: (erro) => setFalha(erro instanceof ErroApi ? erro : null),
  });

  if (!podeCriar) {
    return (
      <section className={estilos.pagina}>
        <h1>Clientes</h1>
        <FaixaAlerta
          nivel="Info"
          mostrarTitulo={false}
          mensagem="Somente leitura: contratos e frete são alterados pelo Financeiro"
        />
      </section>
    );
  }

  const campos = falha?.campos ?? {};
  const faixa = falha && falha.status !== 400 ? falha.message : '';

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Novo cliente</h1>
          <p className={estilos.apoio}>O cadastro inclui o contrato e uma tabela de frete válida</p>
        </div>
      </header>
      <form
        noValidate
        className={estilos.painel}
        onSubmit={(evento) => {
          evento.preventDefault();
          setFalha(null);
          salvar.mutate();
        }}
      >
        {faixa ? <FaixaAlerta nivel="Atenção" mostrarTitulo={false} mensagem={faixa} /> : null}
        <div className={estilos.grade}>
          <Campo
            rotulo="Razão social"
            valor={razaoSocial}
            erro={campos['cliente.razaoSocial']}
            onChange={setRazaoSocial}
          />
          <Campo
            rotulo="Nome fantasia"
            valor={nomeFantasia}
            erro={campos['cliente.nomeFantasia']}
            onChange={setNomeFantasia}
          />
          <Campo rotulo="CNPJ" valor={cnpj} erro={campos['cliente.cnpj']} onChange={setCnpj} />
          <Campo
            rotulo="E-mail"
            tipo="email"
            valor={email}
            erro={campos['cliente.email']}
            onChange={setEmail}
          />
          <Campo
            rotulo="Telefone"
            valor={telefone}
            erro={campos['cliente.telefone']}
            onChange={setTelefone}
          />
          <Campo
            rotulo="Nome do contato"
            valor={contatoNome}
            erro={campos['contatos[0].nome']}
            onChange={setContatoNome}
          />
          <Campo
            rotulo="Cargo"
            valor={cargo}
            erro={campos['contatos[0].cargo']}
            onChange={setCargo}
          />
          <Campo
            rotulo="E-mail do contato"
            tipo="email"
            valor={contatoEmail}
            erro={campos['contatos[0].email']}
            onChange={setContatoEmail}
          />
          <Campo
            rotulo="Telefone do contato"
            valor={contatoTelefone}
            erro={campos['contatos[0].telefone']}
            onChange={setContatoTelefone}
          />
          <Campo
            rotulo="Número do contrato"
            valor={numeroContrato}
            erro={campos['contrato.numeroContrato']}
            onChange={setNumeroContrato}
          />
          <Campo
            rotulo="Início do contrato"
            tipo="date"
            valor={dataInicio}
            erro={campos['contrato.dataInicio']}
            onChange={setDataInicio}
          />
          <Campo rotulo="Fim do contrato" tipo="date" valor={dataFim} onChange={setDataFim} />
          <Campo
            rotulo="SLA em horas"
            valor={prazoSlaHoras}
            erro={campos['contrato.prazoSlaHoras']}
            onChange={setPrazoSlaHoras}
          />
          <Campo
            rotulo="Alerta de SLA (%)"
            valor={percentualAlertaSla}
            erro={campos['contrato.percentualAlertaSla']}
            onChange={setPercentualAlertaSla}
          />
          <Campo
            rotulo="Multa por atraso (%)"
            valor={percentualMultaAtraso}
            erro={campos['contrato.percentualMultaAtraso']}
            onChange={setPercentualMultaAtraso}
          />
          <Campo
            rotulo="Tabela de frete"
            valor={tabela}
            erro={campos['tabelaFrete.nome']}
            onChange={setTabela}
          />
          <Campo
            rotulo="Vigência da tabela"
            tipo="date"
            valor={vigenciaInicio}
            erro={campos['tabelaFrete.vigenciaInicio']}
            onChange={setVigenciaInicio}
          />
          <Campo
            rotulo="UF origem"
            valor={ufOrigem}
            erro={campos['tabelaFrete.regras[0].ufOrigem']}
            onChange={setUfOrigem}
          />
          <Campo
            rotulo="UF destino"
            valor={ufDestino}
            erro={campos['tabelaFrete.regras[0].ufDestino']}
            onChange={setUfDestino}
          />
          <Campo rotulo="Peso mínimo (kg)" valor={pesoMinKg} onChange={setPesoMinKg} />
          <Campo rotulo="Peso máximo (kg)" valor={pesoMaxKg} onChange={setPesoMaxKg} />
          <Campo
            rotulo="Valor base"
            valor={valorBase}
            erro={campos['tabelaFrete.regras[0].valorBase']}
            onChange={setValorBase}
          />
        </div>
        <footer>
          <Botao
            acao="cliente.cancelar"
            tipo="Secundário"
            onClick={() => void navegar('/clientes')}
          >
            Cancelar
          </Botao>
          <Botao acao="cliente.salvar" type="submit" disabled={salvar.isPending}>
            Salvar cliente
          </Botao>
        </footer>
      </form>
    </section>
  );
}

function Campo({
  rotulo,
  valor,
  onChange,
  erro,
  tipo = 'text',
}: {
  rotulo: string;
  valor: string;
  onChange: (valor: string) => void;
  erro?: string;
  tipo?: string;
}) {
  return (
    <label>
      {rotulo}
      <input
        type={tipo}
        value={valor}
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
