import { useState } from 'react';
import { useSearchParams } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api } from '../api/cliente';
import { serializarConsulta } from '../api/pagina';
import { usePode } from '../auth/pode';
import { Chip } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { comoMapa, diferencas, formatarDataHora } from './comercial';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const TAMANHO = 20;
const ENTIDADES = [
  'usuario',
  'pedido_transporte',
  'viagem',
  'faturamento',
  'motorista',
  'veiculo',
  'sla_acompanhamento',
];
const OPERACAO: Record<string, string> = {
  CREATE: 'CRIAR',
  UPDATE: 'ALTERAR',
  DELETE: 'EXCLUIR',
};
const ENTIDADE: Record<string, string> = {
  usuario: 'Usuário',
  pedido_transporte: 'Pedido',
  viagem: 'Viagem',
  faturamento: 'Faturamento',
  motorista: 'Motorista',
  veiculo: 'Veículo',
  sla_acompanhamento: 'SLA',
};

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=48-3087
export function Auditoria() {
  const parametros = useSearchParams()[0];
  const podeUsuarios = usePode('USUARIO_GERENCIAR');
  const [pagina, setPagina] = useState(0);
  const [entidade, setEntidade] = useState(parametros.get('entidade') ?? '');
  const [idUsuario, setIdUsuario] = useState(parametros.get('idUsuario') ?? '');
  const idRegistro = parametros.get('idRegistro') ?? '';
  const [de, setDe] = useState('');
  const [ate, setAte] = useState('');
  const [escolhido, setEscolhido] = useState<number | null>(null);

  const usuarios = useQuery({
    queryKey: ['usuarios', 'nomes'],
    enabled: podeUsuarios,
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/usuarios', {
        params: { query: { pageable: { page: 0, size: 100, sort: ['nome,asc'] } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('usuarios');
      return data.content;
    },
  });
  const lista = useQuery({
    queryKey: ['auditoria', pagina, entidade, idUsuario, idRegistro, de, ate],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/auditoria', {
        params: {
          query: {
            pageable: { page: pagina, size: TAMANHO },
            entidade: entidade || undefined,
            idUsuario: idUsuario ? Number(idUsuario) : undefined,
            idRegistro: idRegistro ? Number(idRegistro) : undefined,
            de: de ? new Date(`${de}T00:00:00-03:00`).toISOString() : undefined,
            ate: ate ? new Date(`${ate}T23:59:59-03:00`).toISOString() : undefined,
          },
        },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('Não foi possível consultar a auditoria');
      return data;
    },
  });

  if (lista.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando a auditoria." />
    );
  }
  if (lista.isError) return <TelaErro mensagem="Não foi possível consultar a auditoria." />;

  const nomes = new Map((usuarios.data ?? []).map((usuario) => [usuario.id, usuario.nome ?? '']));
  const linhas = lista.data.content;
  const aberto = linhas.find((item) => item.id === escolhido) ?? linhas.at(0);
  const meta = lista.data.page;

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Auditoria</h1>
          <p className={estilos.apoio}>Consulte quem alterou o quê e quando</p>
        </div>
      </header>
      <FaixaAlerta
        nivel="Info"
        titulo="Auditoria"
        mensagem="Registros de auditoria não podem ser alterados."
      />
      <div className={estilos.ferramentas}>
        <label>
          Entidade
          <select
            value={entidade}
            data-acao="auditoria.entidade"
            onChange={(evento) => {
              setEntidade(evento.target.value);
              setPagina(0);
              setEscolhido(null);
            }}
          >
            <option value="">Todas as entidades</option>
            {ENTIDADES.map((item) => (
              <option key={item} value={item}>
                {ENTIDADE[item] ?? item}
              </option>
            ))}
          </select>
        </label>
        <label>
          Usuário
          <select
            value={idUsuario}
            data-acao="auditoria.usuario"
            onChange={(evento) => {
              setIdUsuario(evento.target.value);
              setPagina(0);
            }}
          >
            <option value="">Todos os usuários</option>
            {(usuarios.data ?? []).map((usuario) => (
              <option key={usuario.id} value={usuario.id}>
                {usuario.nome}
              </option>
            ))}
          </select>
        </label>
        <label>
          De
          <input
            type="date"
            value={de}
            data-acao="auditoria.de"
            onChange={(evento) => setDe(evento.target.value)}
          />
        </label>
        <label>
          Até
          <input
            type="date"
            value={ate}
            data-acao="auditoria.ate"
            onChange={(evento) => setAte(evento.target.value)}
          />
        </label>
      </div>
      <div className={estilos.par}>
        {linhas.length === 0 ? (
          <EstadoTabela
            estado="Vazio"
            titulo="Nenhum registro"
            mensagem="A consulta não retornou linhas."
          />
        ) : (
          <table className={estilos.tabela}>
            <thead>
              <tr>
                <th>Data/hora</th>
                <th>Usuário</th>
                <th>Entidade</th>
                <th>Operação</th>
                <th>IP</th>
              </tr>
            </thead>
            <tbody>
              {linhas.map((item) => (
                <tr
                  key={item.id}
                  data-acao={`auditoria.ver.${item.id}`}
                  className={item.id === aberto?.id ? estilos.ativa : undefined}
                  onClick={() => setEscolhido(item.id ?? null)}
                >
                  <td>{formatarDataHora(item.dataRegistro)}</td>
                  <td>{nomeDoUsuario(item.idUsuario, nomes, podeUsuarios)}</td>
                  <td>{ENTIDADE[item.entidade ?? ''] ?? item.entidade}</td>
                  <td>
                    <Chip
                      texto={rotuloOperacao(item.operacao)}
                      tom="neutro"
                      icone={<Icone nome="documento" />}
                    />
                  </td>
                  <td>{item.ipOrigem || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {aberto ? <Painel registro={aberto} nomes={nomes} podeUsuarios={podeUsuarios} /> : null}
      </div>
      <div className={estilos.rodape}>
        <p>
          Mostrando {linhas.length === 0 ? 0 : pagina * TAMANHO + 1}–
          {pagina * TAMANHO + linhas.length} de {meta.totalElements} registros
        </p>
        <Paginacao
          pagina={pagina + 1}
          total={Math.max(meta.totalPages, 1)}
          onIr={(proxima) => {
            setPagina(proxima - 1);
            setEscolhido(null);
          }}
        />
      </div>
    </section>
  );
}

function rotuloOperacao(operacao: string | undefined): string {
  if (!operacao) return '—';
  return OPERACAO[operacao] ?? operacao;
}

function nomeDoUsuario(
  id: number | undefined,
  nomes: Map<number | undefined, string>,
  podeUsuarios: boolean,
): string {
  if (id == null) return '—';
  if (!podeUsuarios) return String(id);
  return nomes.get(id) || String(id);
}

function Painel({
  registro,
  nomes,
  podeUsuarios,
}: {
  registro: {
    idUsuario?: number;
    operacao?: string;
    valoresAnteriores?: unknown;
    valoresNovos?: unknown;
  };
  nomes: Map<number | undefined, string>;
  podeUsuarios: boolean;
}) {
  const mudancas = diferencas(
    comoMapa(registro.valoresAnteriores),
    comoMapa(registro.valoresNovos),
  );
  return (
    <aside className={estilos.painel} role="region" aria-label="Antes × Depois">
      <h2>Antes × Depois</h2>
      <p className={estilos.apoio}>
        Usuário {nomeDoUsuario(registro.idUsuario, nomes, podeUsuarios)} ·{' '}
        {rotuloOperacao(registro.operacao)}
      </p>
      {mudancas.length === 0 ? <p>Nenhum campo diferente neste registro.</p> : null}
      {mudancas.map((item) => (
        <div key={item.campo}>
          <strong>{item.campo} · alterado</strong>
          <div className={estilos.par}>
            <span>{item.antes}</span>
            <span>{item.depois}</span>
          </div>
        </div>
      ))}
    </aside>
  );
}
