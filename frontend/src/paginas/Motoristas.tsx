import { CadastroMotorista, Registros } from './GestaoMotorista';
import { useState } from 'react';
import { NavLink, useNavigate, useParams } from 'react-router';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { serializarConsulta } from '../api/pagina';
import { usePode } from '../auth/pode';
import { Botao } from '../componentes/Botao';
import { BarraCapacidade } from '../componentes/BarraCapacidade';
import { Chip } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { formatarData } from './comercial';
import { TelaErro } from './Erro';
import { estadoDoConsumo, faixasDeMotivos, percentualConsumo, percentualDescanso } from './frota';
import estilos from './Cadastro.module.css';

const TAMANHO = 20;

/** Máscara do frame: três primeiros e dois últimos dígitos. */
function cpfVisivel(cpf: string | undefined): string {
  const digitos = (cpf ?? '').replace(/\D/g, '');
  if (digitos.length !== 11) return '—';
  return `${digitos.slice(0, 3)}.***.***-${digitos.slice(9)}`;
}

function rotuloVinculo(tipo: string | undefined): string {
  if (tipo === 'PROPRIO') return 'Vínculo próprio';
  if (tipo === 'TERCEIRIZADO') return 'Vínculo terceirizado';
  return 'Vínculo —';
}

function rotuloApto(status: string | undefined): string {
  if (status === 'APTO') return 'Apto';
  if (status === 'INAPTO') return 'Inapto';
  return status ?? '—';
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-5562
export function Motoristas() {
  const navegar = useNavigate();
  const [pagina, setPagina] = useState(0);
  const consulta = useQuery({
    queryKey: ['motoristas', pagina],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/motoristas', {
        params: { query: { pageable: { page: pagina, size: TAMANHO } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('motoristas');
      return data;
    },
  });
  if (consulta.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os motoristas." />
    );
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível listar os motoristas." />;
  return (
    <section className={estilos.pagina}>
      <h1>Motoristas</h1>
      <CadastroMotorista />
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Nome</th>
            <th>Vínculo</th>
            <th>Status</th>
            <th>Ações</th>
          </tr>
        </thead>
        <tbody>
          {consulta.data.content.map((item) => (
            <tr key={item.id}>
              <td>{item.nome}</td>
              <td>{item.tipoVinculo}</td>
              <td>
                <Chip
                  texto={item.status ?? '—'}
                  tom={item.status === 'INAPTO' ? 'critico' : 'sucesso'}
                  icone={<Icone nome={item.status === 'APTO' ? 'check' : 'alerta'} />}
                />
              </td>
              <td>
                <Botao
                  acao={`motorista.abrir.${item.id}`}
                  tipo="Secundário"
                  onClick={() => void navegar(`/motoristas/${item.id}`)}
                >
                  Abrir
                </Botao>
              </td>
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

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=63-3188
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=63-3477
export function Motorista({ aba }: { aba: 'dados' | 'jornada' }) {
  const { id = '' } = useParams();
  const podeMotivos = usePode('MOTORISTA_GERENCIAR');
  const podeJornada = usePode('JORNADA_GERENCIAR');
  const ficha = useQuery({
    queryKey: ['motorista', id],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/motoristas/{id}', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw new Error('motorista');
      return data;
    },
  });
  if (ficha.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Abrindo o motorista." />;
  }
  if (ficha.isError) return <TelaErro mensagem="Não foi possível abrir o motorista." />;
  const base = `/motoristas/${id}`;
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>{ficha.data.nome}</h1>
          <p className={estilos.apoio}>{ficha.data.tipoVinculo}</p>
        </div>
        <Chip
          texto={ficha.data.status ?? '—'}
          tom={ficha.data.status === 'INAPTO' ? 'critico' : 'sucesso'}
          icone={<Icone nome="check" />}
        />
      </header>
      <nav className={estilos.abas}>
        <NavLink to={base} end data-acao="motorista.aba.dados">
          Dados
        </NavLink>
        <NavLink to={`${base}/jornada`} data-acao="motorista.aba.jornada">
          Jornada
        </NavLink>
      </nav>
      {aba === 'dados' ? (
        <>
          <CadastroMotorista key={JSON.stringify(ficha.data)} m={ficha.data} />
          <Dados id={id} podeMotivos={podeMotivos} />
        </>
      ) : (
        <Jornada
          id={id}
          podeRegistrar={podeJornada}
          minimo={ficha.data.regraJornada?.descansoMinimoHoras}
        />
      )}
    </section>
  );
}

function Dados({ id, podeMotivos }: { id: string; podeMotivos: boolean }) {
  const documentos = useQuery({
    queryKey: ['motorista', id, 'documentos'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/motoristas/{id}/documentos', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw new Error('documentos');
      return data;
    },
  });
  const aptidao = useQuery({
    queryKey: ['motorista', id, 'aptidao'],
    enabled: podeMotivos,
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/motoristas/{id}/aptidao', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw new Error('aptidao');
      return data;
    },
  });
  const motivos = faixasDeMotivos(aptidao.data?.motivos ?? []);
  return (
    <div className={estilos.painel}>
      <h2>Documentos</h2>
      {(documentos.data ?? []).map((doc) => (
        <p key={doc.id}>
          {doc.tipo} · {doc.numero} · {doc.situacao} · {doc.categoria ?? '—'} ·{' '}
          {formatarData(doc.dataValidade)}
        </p>
      ))}
      {podeMotivos ? (
        <>
          <h2>Motivos</h2>
          {motivos.length === 0 ? <p>Nenhum motivo.</p> : null}
          {motivos.map((motivo) => (
            <FaixaAlerta
              key={motivo.texto}
              nivel={motivo.nivel}
              mostrarTitulo={false}
              mensagem={motivo.texto}
            />
          ))}
        </>
      ) : null}
    </div>
  );
}

export function Jornada({
  id,
  podeRegistrar,
  minimo,
}: {
  id: string;
  podeRegistrar: boolean;
  minimo?: number;
}) {
  const cache = useQueryClient();
  const situacao = useQuery({
    queryKey: ['motorista', id, 'jornada'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/motoristas/{id}/jornada', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw new Error('jornada');
      return data;
    },
  });
  const descanso = useMutation({
    mutationFn: async () => {
      const { response } = await api.POST('/api/v1/motoristas/{id}/descansos', {
        params: { path: { id } },
        body: { dataInicio: new Date().toISOString() },
      });
      if (!response.ok) throw await normalizarErro(response);
    },
    onSuccess: async () => {
      await cache.invalidateQueries({ queryKey: ['motorista', id] });
    },
  });
  if (situacao.isPending) return <p>Carregando a jornada.</p>;
  if (situacao.isError) return <p>Não foi possível abrir a jornada.</p>;
  const dados = situacao.data;
  const direcao =
    dados.horasDirigidas != null && dados.limiteHorasDirecao != null
      ? percentualConsumo(dados.horasDirigidas, dados.limiteHorasDirecao)
      : null;
  const jornada =
    dados.horasJornada != null && dados.limiteHorasJornada != null
      ? percentualConsumo(dados.horasJornada, dados.limiteHorasJornada)
      : null;
  const folga =
    dados.descansoRestanteHoras != null && minimo != null
      ? percentualDescanso(dados.descansoRestanteHoras, minimo)
      : null;
  return (
    <div className={estilos.painel}>
      <h2>Jornada</h2>
      {direcao != null ? (
        <BarraCapacidade
          rotulo={`${dados.horasDirigidas} h de ${dados.limiteHorasDirecao} h de direção`}
          estado={estadoDoConsumo(direcao)}
          percentual={direcao}
        />
      ) : (
        <p>Limite de direção indisponível.</p>
      )}
      {jornada != null ? (
        <BarraCapacidade
          rotulo={`${dados.horasJornada} h de ${dados.limiteHorasJornada} h de jornada`}
          estado={estadoDoConsumo(jornada)}
          percentual={jornada}
        />
      ) : (
        <p>Limite de jornada indisponível.</p>
      )}
      {folga != null ? (
        <BarraCapacidade
          rotulo={`${dados.descansoRestanteHoras} h restantes de ${minimo} h de descanso`}
          estado={estadoDoConsumo(100 - folga)}
          percentual={folga}
        />
      ) : (
        <p>Mínimo de descanso indisponível.</p>
      )}
      {dados.emDescanso ? <p>Em descanso</p> : null}
      {podeRegistrar && <Registros id={id} />}
      {podeRegistrar && !dados.emDescanso ? (
        <Botao
          acao="jornada.descanso"
          onClick={() => descanso.mutate()}
          disabled={descanso.isPending}
        >
          Registrar descanso
        </Botao>
      ) : null}
    </div>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=63-3770
export function MeusDados() {
  const ficha = useQuery({
    queryKey: ['motorista', 'meu'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/motoristas/meu');
      if (!response.ok || !data) throw new Error('meu');
      return data;
    },
  });
  if (ficha.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Abrindo os seus dados." />
    );
  }
  if (ficha.isError) return <TelaErro mensagem="Não foi possível abrir os seus dados." />;
  return (
    <section className={estilos.pagina}>
      <h1>Meus dados</h1>
      <p>{ficha.data.nome}</p>
      <p>
        CPF {cpfVisivel(ficha.data.cpf)} · {rotuloVinculo(ficha.data.tipoVinculo)}
      </p>
      <Chip
        texto={rotuloApto(ficha.data.status)}
        tom={ficha.data.status === 'INAPTO' ? 'critico' : 'sucesso'}
        icone={<Icone nome="check" />}
      />
    </section>
  );
}
