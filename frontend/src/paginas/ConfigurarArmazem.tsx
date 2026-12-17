import { useQuery } from '@tanstack/react-query';
import { Acao, Campo } from './Acao';
import { executar, paginas, type Dados } from './operacoes';

type Centro = Dados<'CentroView'>;
function CadastroCentro({ c }: { c?: Centro }) {
  const unidades = useQuery({
    queryKey: ['unidades-para-cd'],
    queryFn: () => paginas<{ id: number; nome: string }>('estabelecimentos'),
  });
  const campos = {
    logradouro: 'Logradouro',
    numero: 'Número',
    complemento: 'Complemento',
    bairro: 'Bairro',
    cidade: 'Cidade',
    uf: 'UF',
    cep: 'CEP',
    codigoIbge: 'Código IBGE',
    latitude: 'Latitude',
    longitude: 'Longitude',
  } as const;
  return (
    <Acao
      titulo={c ? 'Editar centro de distribuição' : 'Novo centro de distribuição'}
      salvar={(d) => {
        const endereco = Object.fromEntries(
          Object.keys(campos).map((k) => [
            k,
            ['latitude', 'longitude'].includes(k)
              ? Number(String(d.get(k)).replace(',', '.'))
              : d.get(k) || undefined,
          ]),
        );
        if (!Number.isFinite(endereco.latitude) || !Number.isFinite(endereco.longitude))
          throw Error('Confira as coordenadas.');
        return executar('centros-distribuicao' + (c ? '/' + c.id : ''), c ? 'PUT' : 'POST', {
          nome: d.get('nome'),
          idEstabelecimento: Number(d.get('unidade')),
          ativo: d.has('ativo'),
          endereco,
        });
      }}
    >
      <Campo nome="nome" label="Nome" valor={c?.nome} />
      <Campo
        nome="unidade"
        label="Estabelecimento"
        valor={c?.idEstabelecimento}
        opcoes={unidades.data?.map((u) => [u.id, u.nome]) ?? []}
      />
      {(Object.keys(campos) as Array<keyof typeof campos>).map((k) => (
        <Campo
          key={k}
          label={campos[k]}
          nome={k}
          valor={c?.endereco?.[k]}
          opcional={k === 'complemento'}
        />
      ))}
      <label>
        <input type="checkbox" name="ativo" defaultChecked={c?.ativo ?? true} />
        Ativo
      </label>
    </Acao>
  );
}
function CadastroLocal({
  raiz,
  doca,
  local,
}: {
  raiz: string;
  doca: boolean;
  local?: Dados<'DocaView'> | Dados<'PosicaoView'>;
}) {
  const url = local
    ? (doca ? 'docas/' : 'posicoes-estoque/') + local.id
    : raiz + (doca ? '/docas' : '/posicoes');
  const p = local as Dados<'PosicaoView'> | undefined;
  return (
    <>
      <Acao
        titulo={
          (local ? 'Editar ' : 'Cadastrar ') + (doca ? 'doca ' : 'posição ') + (local?.codigo ?? '')
        }
        salvar={(d) =>
          executar(url, local ? 'PUT' : 'POST', {
            codigo: d.get('codigo'),
            ...(doca
              ? { tipo: d.get('tipo') }
              : {
                  corredor: d.get('corredor'),
                  prateleira: d.get('prateleira'),
                  nivel: Number(d.get('nivel')),
                  capacidadeMaxKg: Number(d.get('capacidade')),
                }),
          })
        }
      >
        <Campo nome="codigo" label="Código" valor={local?.codigo} />
        {doca ? (
          <Campo
            nome="tipo"
            label="Tipo"
            opcoes={[
              ['MISTA', 'Mista'],
              ['EXPEDICAO', 'Expedição'],
              ['RECEBIMENTO', 'Recebimento'],
            ]}
            valor={local && 'tipo' in local ? local.tipo : undefined}
          />
        ) : (
          <>
            <Campo nome="corredor" label="Corredor" valor={p?.corredor} />
            <Campo nome="prateleira" label="Prateleira" valor={p?.prateleira} />
            <Campo nome="nivel" label="Nível" tipo="number" valor={p?.nivel} />
            <Campo
              nome="capacidade"
              label="Capacidade (kg)"
              tipo="number"
              valor={p?.capacidadeMaxKg}
            />
          </>
        )}
      </Acao>
      {local && !p?.ocupada && (
        <Acao
          titulo={'Excluir ' + local.codigo}
          confirmar={'Excluir ' + local.codigo + ' deste centro?'}
          botao="Confirmar exclusão"
          salvar={() => executar(url, 'DELETE')}
        />
      )}
    </>
  );
}

export function ConfigurarArmazem({ c }: { c?: Centro }) {
  const raiz = 'centros-distribuicao/' + c?.id;
  const dados = useQuery({
    queryKey: ['config-cd', c?.id],
    enabled: !!c,
    queryFn: () =>
      Promise.all([
        paginas<Dados<'DocaView'>>(raiz + '/docas'),
        paginas<Dados<'PosicaoView'>>(raiz + '/posicoes'),
      ]),
  });
  return (
    <details className="tl-acao">
      <summary>Configuração do armazém</summary>
      <CadastroCentro />
      {c && (
        <>
          <CadastroCentro key={JSON.stringify(c)} c={c} />
          <CadastroLocal raiz={raiz} doca />
          <CadastroLocal raiz={raiz} doca={false} />
          {dados.isError && <p role="alert">Erro ao consultar docas e posições.</p>}
          {dados.data?.map((lista, i) => (
            <details key={i}>
              <summary>
                {i ? 'Posições' : 'Docas'} ({lista.length})
              </summary>
              {lista.map((x) => (
                <CadastroLocal key={JSON.stringify(x)} raiz={raiz} doca={i === 0} local={x} />
              ))}
            </details>
          ))}
        </>
      )}
    </details>
  );
}
