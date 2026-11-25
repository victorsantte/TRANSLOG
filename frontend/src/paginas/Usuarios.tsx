import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ErroApi } from '../api/erros';
import { api, normalizarErro } from '../api/cliente';
import { serializarConsulta } from '../api/pagina';
import { Botao, BotaoIcone } from '../componentes/Botao';
import { Chip } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { erroDoCampo } from './comercial';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const TAMANHO = 20;

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=47-1935
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=48-2078
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=48-2201
export function Usuarios() {
  const cliente = useQueryClient();
  const [pagina, setPagina] = useState(0);
  const [busca, setBusca] = useState('');
  const [perfil, setPerfil] = useState('');
  const [status, setStatus] = useState('');
  const [edicao, setEdicao] = useState<number | 'novo' | null>(null);
  const [inativarId, setInativarId] = useState<number | null>(null);

  const lista = useQuery({
    queryKey: ['usuarios', pagina],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/usuarios', {
        params: { query: { pageable: { page: pagina, size: TAMANHO, sort: ['id,desc'] } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('Não foi possível listar os usuários');
      return data;
    },
  });
  const perfis = useQuery({
    queryKey: ['perfis'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/perfis');
      if (!response.ok || !data) throw new Error('perfis');
      return data;
    },
  });
  const setores = useQuery({
    queryKey: ['setores'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/setores');
      if (!response.ok || !data) throw new Error('setores');
      return data;
    },
  });
  const estabelecimentos = useQuery({
    queryKey: ['estabelecimentos'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/estabelecimentos', {
        params: { query: { pageable: { page: 0, size: 100 } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('estabelecimentos');
      return data.content;
    },
  });

  const inativar = useMutation({
    mutationFn: async (id: number) => {
      const { response } = await api.POST('/api/v1/usuarios/{id}/inativar', {
        params: { path: { id } },
      });
      if (!response.ok) throw await normalizarErro(response);
    },
    onSuccess: async () => {
      setInativarId(null);
      await cliente.invalidateQueries({ queryKey: ['usuarios'] });
    },
  });

  if (lista.isPending || perfis.isPending || setores.isPending || estabelecimentos.isPending) {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os usuários." />
    );
  }
  if (lista.isError || perfis.isError || setores.isError || estabelecimentos.isError) {
    return <TelaErro mensagem="Não foi possível listar os usuários." />;
  }

  const termo = busca.trim().toLowerCase();
  const linhas = lista.data.content.filter((usuario) => {
    const texto = `${usuario.nome ?? ''} ${usuario.email ?? ''}`.toLowerCase();
    if (termo && !texto.includes(termo)) return false;
    if (perfil && String(usuario.perfil?.id) !== perfil) return false;
    if (status === 'ativo' && usuario.ativo === false) return false;
    if (status === 'inativo' && usuario.ativo !== false) return false;
    return true;
  });
  const meta = lista.data.page;
  const alvo = linhas.find((usuario) => usuario.id === inativarId);
  const editando = edicao === 'novo' ? null : linhas.find((usuario) => usuario.id === edicao);

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Usuários</h1>
          <p className={estilos.apoio}>Gerencie quem acessa o TransLog e com qual perfil</p>
        </div>
        <Botao acao="usuario.novo" onClick={() => setEdicao('novo')}>
          Novo usuário
        </Botao>
      </header>
      <div className={estilos.ferramentas}>
        <label>
          Buscar
          <input
            value={busca}
            placeholder="Nome ou e-mail"
            data-acao="usuario.buscar"
            onChange={(evento) => setBusca(evento.target.value)}
          />
        </label>
        <label>
          Perfil
          <select
            value={perfil}
            data-acao="usuario.filtro.perfil"
            onChange={(evento) => setPerfil(evento.target.value)}
          >
            <option value="">Todos os perfis</option>
            {perfis.data.map((item) => (
              <option key={item.id} value={item.id}>
                {item.nome}
              </option>
            ))}
          </select>
        </label>
        <label>
          Status
          <select
            value={status}
            data-acao="usuario.filtro.status"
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
          titulo="Nenhum usuário"
          mensagem="A página não tem este filtro."
        />
      ) : (
        <table className={estilos.tabela}>
          <thead>
            <tr>
              <th>Nome</th>
              <th>E-mail</th>
              <th>Perfil</th>
              <th>Estabelecimentos</th>
              <th>Status</th>
              <th>Ações</th>
            </tr>
          </thead>
          <tbody>
            {linhas.map((usuario) => {
              const ativo = usuario.ativo !== false;
              return (
                <tr key={usuario.id} data-registro={usuario.id}>
                  <td>{usuario.nome}</td>
                  <td>{usuario.email}</td>
                  <td>{usuario.perfil?.nome}</td>
                  <td>
                    {rotuloEstabelecimentos(
                      usuario.estabelecimentoIds ?? [],
                      estabelecimentos.data,
                    )}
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
                      acao={`usuario.editar.${usuario.id}`}
                      tipo="Secundário"
                      rotulo={`Editar ${usuario.nome ?? ''}`}
                      onClick={() => setEdicao(usuario.id ?? null)}
                    >
                      <Icone nome="lapis" />
                    </BotaoIcone>
                    <BotaoIcone
                      acao={`usuario.inativar.${usuario.id}`}
                      tipo="Secundário"
                      rotulo={`Inativar ${usuario.nome ?? ''}`}
                      disabled={!ativo}
                      title={ativo ? undefined : 'Usuário já está inativo'}
                      onClick={() => setInativarId(usuario.id ?? null)}
                    >
                      <Icone nome="proibido" />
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
      {edicao !== null ? (
        <FormularioUsuario
          usuario={
            edicao === 'novo'
              ? undefined
              : (editando ?? lista.data.content.find((item) => item.id === edicao))
          }
          perfis={perfis.data}
          setores={setores.data}
          estabelecimentos={estabelecimentos.data}
          aoFechar={() => setEdicao(null)}
          aoSalvar={async () => {
            setEdicao(null);
            await cliente.invalidateQueries({ queryKey: ['usuarios'] });
          }}
        />
      ) : null}
      {alvo ? (
        <div className={estilos.overlay}>
          <section
            className={`${estilos.dialogo} ${estilos.confirma}`}
            role="alertdialog"
            aria-label="Inativar usuário?"
          >
            <div className={estilos.miolo}>
              <Icone nome="alerta" />
              <div>
                <h2>Inativar usuário?</h2>
                <p>
                  {alvo.nome} não poderá mais entrar no TransLog. Esta ação não pode ser desfeita
                  pelo sistema.
                </p>
              </div>
            </div>
            {inativar.error instanceof ErroApi ? (
              <FaixaAlerta
                nivel="Crítico"
                mostrarTitulo={false}
                mensagem={inativar.error.message}
              />
            ) : null}
            <footer>
              <Botao
                acao="usuario.inativar.cancelar"
                tipo="Secundário"
                onClick={() => setInativarId(null)}
              >
                Cancelar
              </Botao>
              <Botao
                acao="usuario.inativar.confirmar"
                tipo="Perigo"
                onClick={() => {
                  if (alvo.id != null) inativar.mutate(alvo.id);
                }}
              >
                Inativar usuário
              </Botao>
            </footer>
          </section>
        </div>
      ) : null}
    </section>
  );
}

function rotuloEstabelecimentos(ids: number[], todos: { id?: number; nome?: string }[]): string {
  if (ids.length === 0) return 'Nenhum';
  const conhecidos = todos.filter((item) => item.id != null);
  if (conhecidos.length > 0 && ids.length === conhecidos.length) return `Todos (${ids.length})`;
  const nomes = ids.map((id) => conhecidos.find((item) => item.id === id)?.nome ?? String(id));
  if (nomes.length === 1) return nomes[0] ?? '—';
  return `${nomes[0]} +${nomes.length - 1}`;
}

type Cadastro = {
  id?: number;
  nome?: string;
  email?: string;
  telefone?: string;
  perfil?: { id?: number };
  setor?: { id?: number };
  estabelecimentoIds?: number[];
};

function FormularioUsuario({
  usuario,
  perfis,
  setores,
  estabelecimentos,
  aoFechar,
  aoSalvar,
}: {
  usuario?: Cadastro;
  perfis: { id?: number; nome?: string }[];
  setores: { id?: number; nome?: string }[];
  estabelecimentos: { id?: number; nome?: string }[];
  aoFechar: () => void;
  aoSalvar: () => Promise<void>;
}) {
  const novo = usuario?.id == null;
  const [nome, setNome] = useState(usuario?.nome ?? '');
  const [email, setEmail] = useState(usuario?.email ?? '');
  const [telefone, setTelefone] = useState(usuario?.telefone ?? '');
  const [senha, setSenha] = useState('');
  const [idPerfil, setIdPerfil] = useState(usuario?.perfil?.id ? String(usuario.perfil.id) : '');
  const [idSetor, setIdSetor] = useState(usuario?.setor?.id ? String(usuario.setor.id) : '');
  const [escolhidos, setEscolhidos] = useState<number[]>(usuario?.estabelecimentoIds ?? []);
  const [falha, setFalha] = useState<ErroApi | null>(null);

  const salvar = useMutation({
    mutationFn: async () => {
      const comum = {
        nome,
        email,
        telefone,
        idPerfil: Number(idPerfil),
        idSetor: Number(idSetor),
        estabelecimentoIds: escolhidos,
      };
      const resposta = novo
        ? await api.POST('/api/v1/usuarios', { body: { ...comum, senha } })
        : await api.PUT('/api/v1/usuarios/{id}', {
            params: { path: { id: usuario.id ?? 0 } },
            body: comum,
          });
      if (!resposta.response.ok) throw await normalizarErro(resposta.response);
    },
    onSuccess: () => aoSalvar(),
    onError: (erro) => setFalha(erro instanceof ErroApi ? erro : null),
  });

  const campos = falha?.campos ?? {};
  const faixa = falha && falha.status !== 400 ? falha.message : '';

  function alternar(id: number) {
    setEscolhidos((atual) =>
      atual.includes(id) ? atual.filter((item) => item !== id) : [...atual, id],
    );
  }

  return (
    <div className={estilos.overlay}>
      <form
        noValidate
        className={estilos.dialogo}
        role="dialog"
        aria-label={novo ? 'Novo usuário' : 'Editar usuário'}
        onSubmit={(evento) => {
          evento.preventDefault();
          setFalha(null);
          salvar.mutate();
        }}
      >
        <header>
          <h2>{novo ? 'Novo usuário' : 'Editar usuário'}</h2>
          <BotaoIcone acao="usuario.fechar" tipo="Fantasma" rotulo="Fechar" onClick={aoFechar}>
            <Icone nome="x" />
          </BotaoIcone>
        </header>
        <div className={estilos.miolo}>
          {faixa ? <FaixaAlerta nivel="Atenção" mostrarTitulo={false} mensagem={faixa} /> : null}
          <div className={estilos.grade}>
            <Campo
              rotulo="Nome completo"
              valor={nome}
              erro={erroDoCampo(campos, 'nome')}
              onChange={setNome}
            />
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
              Perfil
              <select
                value={idPerfil}
                aria-invalid={campos.idPerfil ? true : undefined}
                data-acao="usuario.perfil"
                onChange={(evento) => setIdPerfil(evento.target.value)}
              >
                <option value="">Selecione um perfil</option>
                {perfis.map((item) => (
                  <option key={item.id} value={item.id}>
                    {item.nome}
                  </option>
                ))}
              </select>
              {campos.idPerfil ? <span className={estilos.erro}>{campos.idPerfil}</span> : null}
            </label>
            {novo ? (
              <Campo
                rotulo="Senha"
                tipo="password"
                valor={senha}
                ajuda="A senha tem de 8 a 72 caracteres."
                erro={erroDoCampo(campos, 'senha')}
                onChange={setSenha}
              />
            ) : null}
            <label>
              Setor
              <select
                value={idSetor}
                aria-invalid={campos.idSetor ? true : undefined}
                data-acao="usuario.setor"
                onChange={(evento) => setIdSetor(evento.target.value)}
              >
                <option value="">Selecione um setor</option>
                {setores.map((item) => (
                  <option key={item.id} value={item.id}>
                    {item.nome}
                  </option>
                ))}
              </select>
              {campos.idSetor ? <span className={estilos.erro}>{campos.idSetor}</span> : null}
            </label>
            <fieldset className={estilos.largo}>
              <legend>Estabelecimentos</legend>
              <div className={estilos.checks}>
                {estabelecimentos.map((item) => (
                  <label key={item.id}>
                    <input
                      type="checkbox"
                      checked={item.id != null && escolhidos.includes(item.id)}
                      data-acao={`usuario.estabelecimento.${item.id}`}
                      onChange={() => {
                        if (item.id != null) alternar(item.id);
                      }}
                    />
                    {item.nome}
                  </label>
                ))}
              </div>
              <p className={estilos.apoio}>Selecione um ou mais estabelecimentos.</p>
            </fieldset>
          </div>
        </div>
        <footer>
          <Botao acao="usuario.cancelar" tipo="Secundário" onClick={aoFechar}>
            Cancelar
          </Botao>
          <Botao acao="usuario.salvar" type="submit" disabled={salvar.isPending}>
            Salvar usuário
          </Botao>
        </footer>
      </form>
    </div>
  );
}

function Campo({
  rotulo,
  valor,
  onChange,
  erro,
  ajuda,
  tipo = 'text',
}: {
  rotulo: string;
  valor: string;
  onChange: (valor: string) => void;
  erro?: string;
  ajuda?: string;
  tipo?: string;
}) {
  return (
    <label>
      {rotulo}
      <input
        type={tipo}
        value={valor}
        aria-invalid={erro ? true : undefined}
        autoComplete={tipo === 'password' ? 'new-password' : 'off'}
        data-acao={`usuario.campo.${rotulo}`}
        onChange={(evento) => onChange(evento.target.value)}
      />
      {erro ? (
        <span className={estilos.erro} role="alert">
          {erro}
        </span>
      ) : ajuda ? (
        <span className={estilos.apoio}>{ajuda}</span>
      ) : null}
    </label>
  );
}
