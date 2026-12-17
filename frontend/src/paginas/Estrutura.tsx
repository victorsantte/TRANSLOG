import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { URL_API } from '../api/cliente';
import { lerToken, limparToken } from '../api/sessao';
import { Botao } from '../componentes/Botao';
import s from './Cadastro.module.css';

type Recurso = 'setores' | 'estabelecimentos';
type Registro = { id: number; nome: string; [campo: string]: number | string };
type Operacao = { id?: number; dados?: Record<string, string | number> };
const endereco = [
  ['razaoSocial', 'Razão social da transportadora', 150],
  ['inscricaoEstadual', 'Inscrição estadual da unidade', 20],
  ['rntrc', 'RNTRC da transportadora (editar na matriz)', 8],
  ['cnpj', 'CNPJ (14 caracteres)', 14],
  ['codigoIbge', 'Código IBGE do município', 7],
  ['cep', 'CEP sem hífen', 8],
  ['logradouro', 'Logradouro', 150],
  ['numero', 'Número', 10],
  ['complemento', 'Complemento (opcional)', 60],
  ['bairro', 'Bairro', 80],
  ['latitude', 'Latitude', 12],
  ['longitude', 'Longitude', 12],
] as const;

async function requisitar(caminho: string, method = 'GET', dados?: Operacao['dados']) {
  const resp = await fetch(URL_API + '/api/v1/' + caminho, {
    method,
    headers: {
      Authorization: 'Bearer ' + (lerToken() ?? ''),
      ...(dados ? { 'Content-Type': 'application/json' } : {}),
    },
    body: JSON.stringify(dados),
  });
  if (resp.status === 401) {
    limparToken();
    window.dispatchEvent(new Event('translog:sair'));
  }
  if (!resp.ok) {
    const problema = (await resp.json().catch(() => null)) as { detail?: string } | null;
    throw new Error(problema?.detail ?? 'Não foi possível concluir a operação.');
  }
  return resp;
}

export function Estrutura({ recurso }: { recurso: Recurso }) {
  const unidade = recurso === 'estabelecimentos';
  const titulo = unidade ? 'Estabelecimentos' : 'Setores';
  const [tipoNovo, setTipoNovo] = useState('MATRIZ');
  const [edicao, editar] = useState<Registro | 'novo' | null>(null);
  const [busca, buscar] = useState('');
  const cliente = useQueryClient();
  const lista = useQuery<Registro[]>({
    queryKey: ['estrutura', recurso],
    queryFn: async () => {
      const resp = await requisitar(unidade ? 'estabelecimentos/administracao' : 'setores');
      return resp.json() as Promise<Registro[]>;
    },
  });
  const gravar = useMutation({
    mutationFn: ({ id, dados }: Operacao) =>
      requisitar(
        recurso + (id ? '/' + String(id) : ''),
        !dados ? 'DELETE' : id ? 'PUT' : 'POST',
        dados,
      ),
    onSuccess: async () => {
      editar(null);
      buscar('');
      await Promise.all(
        [['estrutura', recurso], [recurso], ['usuarios']].map((queryKey) =>
          cliente.invalidateQueries({ queryKey }),
        ),
      );
    },
  });
  function abrir(item: typeof edicao) {
    gravar.reset();
    setTipoNovo('MATRIZ');
    editar(item);
  }
  const atual = edicao === 'novo' ? null : edicao;
  const linhas = lista.data?.filter((r) =>
    [r.nome, r.cnpj, r.cidade, r.descricao]
      .join(' ')
      .toLowerCase()
      .includes(busca.trim().toLowerCase()),
  );
  return (
    <section className={s.pagina}>
      <header className={s.cabeca}>
        <h1>{titulo}</h1>
        {!edicao && (
          <Botao acao={recurso + '.novo'} onClick={() => abrir('novo')}>
            {unidade ? 'Novo estabelecimento' : 'Novo setor'}
          </Botao>
        )}
      </header>
      {gravar.isError && (
        <p role="alert" className={s.erro}>
          {gravar.error.message}
        </p>
      )}
      {gravar.isSuccess && !edicao && <p role="status">Cadastro atualizado com sucesso.</p>}
      {edicao ? (
        <form
          className={s.pagina}
          onSubmit={(e) => {
            e.preventDefault();
            const dados: Record<string, string | number> = {};
            new FormData(e.currentTarget).forEach((v, k) => {
              dados[k] =
                k === 'latitude' || k === 'longitude'
                  ? Number(v)
                  : typeof v === 'string'
                    ? v.trim()
                    : '';
            });
            if (dados.tipo === 'FILIAL') delete dados.rntrc;
            gravar.mutate({ id: atual?.id, dados });
          }}
        >
          <h2>
            {atual ? 'Editar' : 'Cadastrar'} {unidade ? 'estabelecimento' : 'setor'}
          </h2>
          {unidade && (
            <p className={s.apoio}>
              Cadastre a matriz primeiro. Para filiais, use a mesma razão social e raiz do CNPJ. O
              código IBGE determina cidade e UF. Tipo e CNPJ ficam fixos após o cadastro.
            </p>
          )}
          <div className={s.grade}>
            <label>
              Nome
              <input
                required
                name="nome"
                maxLength={unidade ? 100 : 60}
                defaultValue={atual?.nome}
              />
            </label>
            {unidade ? (
              <>
                <label>
                  Tipo
                  {atual ? (
                    <input name="tipo" readOnly value={atual.tipo} />
                  ) : (
                    <select
                      name="tipo"
                      value={tipoNovo}
                      onChange={(e) => setTipoNovo(e.target.value)}
                    >
                      <option value="MATRIZ">Matriz</option>
                      <option value="FILIAL">Filial</option>
                    </select>
                  )}
                </label>
                {endereco.map(([k, label, max]) => {
                  if (k === 'rntrc' && !atual && tipoNovo === 'FILIAL') return null;
                  const limite = k === 'latitude' ? 90 : k === 'longitude' ? 180 : undefined;
                  return (
                    <label key={k}>
                      {label}
                      <input
                        name={k}
                        defaultValue={atual?.[k]}
                        required={!['complemento', 'inscricaoEstadual', 'rntrc'].includes(k)}
                        maxLength={max}
                        readOnly={
                          (!!atual && k === 'cnpj') || (k === 'rntrc' && atual?.tipo === 'FILIAL')
                        }
                        pattern={
                          k === 'cnpj'
                            ? '[0-9A-Z]{12}[0-9]{2}'
                            : k === 'cep' || k === 'codigoIbge'
                              ? '[0-9]{' + String(max) + '}'
                              : undefined
                        }
                        type={limite ? 'number' : 'text'}
                        min={limite ? -limite : undefined}
                        max={limite}
                        step={limite ? 'any' : undefined}
                      />
                    </label>
                  );
                })}
              </>
            ) : (
              <label>
                Descrição
                <input required name="descricao" maxLength={150} defaultValue={atual?.descricao} />
              </label>
            )}
          </div>
          <footer className={s.acoes}>
            <Botao acao={recurso + '.salvar'} type="submit" disabled={gravar.isPending}>
              Salvar
            </Botao>
            <Botao
              acao={recurso + '.cancelar'}
              tipo="Secundário"
              disabled={gravar.isPending}
              onClick={() => abrir(null)}
            >
              Cancelar
            </Botao>
          </footer>
        </form>
      ) : (
        <>
          <div className={s.ferramentas}>
            <label>
              Buscar
              <input
                type="search"
                value={busca}
                onChange={(e) => buscar(e.target.value)}
                placeholder={unidade ? 'Nome, CNPJ ou cidade' : 'Nome ou descrição'}
              />
            </label>
          </div>
          {lista.isPending ? (
            <p>Carregando…</p>
          ) : lista.isError ? (
            <p role="alert">{lista.error.message}</p>
          ) : !linhas?.length ? (
            <p>Nenhum registro encontrado.</p>
          ) : (
            <div style={{ overflowX: 'auto' }}>
              <table className={s.tabela}>
                <thead>
                  <tr>
                    <th>Nome</th>
                    <th>{unidade ? 'Tipo e CNPJ' : 'Descrição'}</th>
                    {unidade && <th>Localização</th>}
                    <th>Ações</th>
                  </tr>
                </thead>
                <tbody>
                  {linhas.map((r) => (
                    <tr key={r.id}>
                      <td>{r.nome}</td>
                      <td>{unidade ? String(r.tipo) + ' · ' + String(r.cnpj) : r.descricao}</td>
                      {unidade && (
                        <td>
                          {r.cidade} / {r.uf}
                        </td>
                      )}
                      <td>
                        <div className={s.acoes}>
                          <Botao
                            acao={recurso + '.editar'}
                            tipo="Secundário"
                            disabled={gravar.isPending}
                            onClick={() => abrir(r)}
                          >
                            Editar
                          </Botao>
                          <Botao
                            acao={recurso + '.excluir'}
                            tipo="Perigo"
                            disabled={gravar.isPending}
                            onClick={() => {
                              if (
                                window.confirm('Excluir “' + r.nome + '”? Esta ação é permanente.')
                              )
                                gravar.mutate({ id: r.id });
                            }}
                          >
                            Excluir
                          </Botao>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </section>
  );
}
