import { useQuery } from '@tanstack/react-query';
import { Acao, Campo } from './Acao';
import { executar, paginas, type Dados } from './operacoes';
import { usePode } from '../auth/pode';

type Regra = Dados<'RegraJornadaView'>;
function Limites({ r }: { r?: Regra }) {
  return (
    <Acao
      titulo={r ? 'Editar regra – ' + r.nome : 'Nova regra de jornada'}
      salvar={(d) =>
        executar('regras-jornada' + (r ? '/' + r.id : ''), r ? 'PUT' : 'POST', {
          nome: d.get('nome'),
          limiteHorasDirecaoDia: Number(d.get('dir')),
          limiteHorasJornadaDia: Number(d.get('total')),
          descansoMinimoHoras: Number(d.get('min')),
          vigenciaInicio: d.get('inicio'),
          ativa: d.has('ativa'),
        })
      }
    >
      <Campo nome="nome" label="Regra" valor={r?.nome} />
      <Campo
        nome="dir"
        tipo="number"
        label="Limite de direção (h)"
        valor={r?.limiteHorasDirecaoDia}
      />
      <Campo
        nome="total"
        tipo="number"
        label="Limite da jornada (h)"
        valor={r?.limiteHorasJornadaDia}
      />
      <Campo nome="min" tipo="number" label="Descanso mínimo (h)" valor={r?.descansoMinimoHoras} />
      <Campo nome="inicio" tipo="date" label="Vigência" valor={r?.vigenciaInicio} />
      <label>
        <input name="ativa" type="checkbox" defaultChecked={r?.ativa ?? true} />
        Ativa
      </label>
    </Acao>
  );
}
export function CadastroMotorista({ m }: { m?: Dados<'MotoristaView'> }) {
  const rota = 'motoristas' + (m ? '/' + m.id : '');
  const contas = useQuery({
    queryKey: ['contas-motoristas'],
    enabled: !m,
    queryFn: () => executar<{ id: number; nome: string }[]>('motoristas/contas-disponiveis'),
  });
  const regras = useQuery({
    queryKey: ['regras-jornada'],
    queryFn: () => paginas<Regra>('regras-jornada'),
  });
  return (
    <>
      <Acao
        titulo={m ? 'Editar motorista' : 'Novo motorista'}
        salvar={(d) =>
          executar(rota, m ? 'PUT' : 'POST', {
            ...(!m ? { idUsuario: Number(d.get('usuario')) } : {}),
            nome: d.get('nome'),
            cpf: d.get('cpf'),
            telefone: d.get('telefone'),
            email: d.get('email'),
            tipoVinculo: d.get('tipo'),
            empresaTerceirizada: d.get('tipo') === 'TERCEIRIZADO' ? d.get('empresa') : undefined,
            idRegraJornada: Number(d.get('regra')),
          })
        }
      >
        {!m && (
          <>
            <Campo
              nome="usuario"
              label="Conta de motorista"
              opcoes={(contas.data ?? []).map((c) => [c.id, c.nome + ' · ' + c.id])}
            />
            {contas.isError ? (
              <p role="alert">Erro ao buscar contas.</p>
            ) : contas.data?.length === 0 ? (
              <p>A Administração precisa criar uma conta ativa com perfil Motorista.</p>
            ) : null}
          </>
        )}
        <Campo nome="nome" label="Nome completo" valor={m?.nome} />
        <Campo nome="cpf" label="CPF" valor={m?.cpf} />
        <Campo nome="telefone" label="Telefone" valor={m?.telefone} />
        <Campo nome="email" tipo="email" label="E-mail" valor={m?.email} />
        <Campo
          nome="tipo"
          label="Vínculo"
          valor={m?.tipoVinculo}
          opcoes={[
            ['PROPRIO', 'Próprio'],
            ['TERCEIRIZADO', 'Terceirizado'],
          ]}
        />
        <Campo
          nome="empresa"
          label="Empresa se terceirizado"
          valor={m?.empresaTerceirizada}
          opcional
        />
        <Campo
          nome="regra"
          label="Regra de jornada"
          valor={m?.regraJornada?.id}
          opcoes={(regras.data ?? [])
            .filter((r) => r.ativa || r.id === m?.regraJornada?.id)
            .map((r) => [r.id!, r.nome!])}
        />
        {regras.isError && <p role="alert">Erro ao carregar regras.</p>}
      </Acao>
      {!m ? (
        <details className="tl-acao">
          <summary>Regras de jornada</summary>
          {regras.data?.map((r) => (
            <Limites key={JSON.stringify(r)} r={r} />
          ))}
          <Limites />
        </details>
      ) : (
        <>
          <Acao
            titulo="Adicionar documento"
            salvar={(d) =>
              executar(rota + '/documentos', 'POST', {
                tipo: d.get('tipo'),
                numero: d.get('numero'),
                categoria: d.get('tipo') === 'CNH' ? d.get('categoria') || undefined : undefined,
                dataEmissao: d.get('emissao') || undefined,
                dataValidade: d.get('validade'),
              })
            }
          >
            <Campo
              nome="tipo"
              label="Documento"
              opcoes={[
                ['CNH', 'CNH'],
                ['EXAME_TOXICOLOGICO', 'Exame toxicológico'],
              ]}
            />
            <Campo nome="numero" label="Número" />
            <Campo
              nome="categoria"
              label="Categoria da CNH"
              opcional
              opcoes={['A', 'B', 'C', 'D', 'E'].map((c) => [c, c])}
            />
            <Campo nome="emissao" label="Emissão" tipo="date" opcional />
            <Campo nome="validade" label="Validade" tipo="date" />
          </Acao>
          {m.status === 'INAPTO' ? (
            <Acao
              titulo="Reavaliar aptidão"
              botao="Restabelecer aptidão manual"
              salvar={() => executar(rota + '/apto', 'POST')}
            />
          ) : (
            <Acao
              titulo="Declarar inapto"
              salvar={(d) => executar(rota + '/inapto', 'POST', { motivo: d.get('motivo') })}
            >
              <Campo nome="motivo" label="Motivo" />
            </Acao>
          )}
          <Acao
            titulo={m.ativo ? 'Inativar motorista' : 'Reativar motorista'}
            confirmar="Confirmar a alteração do cadastro?"
            botao="Confirmar"
            salvar={() => executar(rota + (m.ativo ? '/inativar' : '/reativar'), 'POST')}
          />
        </>
      )}
    </>
  );
}

export function Registros({ id }: { id: string }) {
  const pode = usePode('VIAGEM_CONSULTAR');
  const rota = 'motoristas/' + id;
  const viagens = useQuery({
    queryKey: ['viagens-motorista', id],
    enabled: pode,
    queryFn: () => paginas<Dados<'ViagemResumo'>>('viagens?motoristaId=' + id),
  });
  const hist = useQuery({
    queryKey: ['motorista', id, 'historico'],
    queryFn: () =>
      executar<{ descanso?: { id: number }; registros: Dados<'RegistroJornadaView'>[] }>(
        rota + '/historico-jornada',
      ),
  });
  const escala = hist.data?.descanso;
  return (
    <>
      {hist.isError && <p role="alert">Não foi possível carregar o histórico de jornada.</p>}
      {escala && (
        <Acao
          titulo="Encerrar descanso"
          botao="Encerrar agora"
          salvar={() =>
            executar(rota + '/descansos/' + escala.id + '/encerrar', 'POST', {
              dataFim: new Date().toISOString(),
            })
          }
        />
      )}
      <Acao
        titulo="Registrar jornada"
        salvar={(d) => {
          const inicio = new Date(String(d.get('inicio'))),
            fim = new Date(String(d.get('fim')));
          if (fim <= inicio) throw Error('O fim deve ser posterior ao início.');
          return executar(rota + '/jornadas', 'POST', {
            viagemId: d.get('viagem'),
            tipoRegistro: d.get('tipo'),
            dataInicio: inicio.toISOString(),
            dataFim: fim.toISOString(),
            horasDirigidas: Number(d.get('horas')),
          });
        }}
      >
        <Campo
          nome="viagem"
          label="Viagem"
          opcoes={
            pode
              ? (viagens.data ?? [])
                  .filter((v) => v.status !== 'CANCELADA')
                  .map((v) => [v.id!, v.codigoViagem!])
              : undefined
          }
        />
        <Campo
          nome="tipo"
          label="Atividade"
          opcoes={[
            ['DIRECAO', 'Direção'],
            ['JORNADA', 'Jornada'],
            ['PAUSA', 'Pausa'],
          ]}
        />
        <Campo nome="inicio" label="Início" tipo="datetime-local" />
        <Campo nome="fim" label="Fim" tipo="datetime-local" />
        <Campo nome="horas" label="Horas dirigidas" tipo="number" />
      </Acao>
      <details className="tl-acao">
        <summary>Últimos registros de jornada</summary>
        {hist.data?.registros.map((r) => (
          <p key={r.id}>
            {r.tipoRegistro} · {new Date(r.dataInicio!).toLocaleString('pt-BR')} –{' '}
            {r.dataFim ? new Date(r.dataFim).toLocaleString('pt-BR') : 'em aberto'} ·{' '}
            {r.horasDirigidas ?? 0} h de direção
          </p>
        ))}
        {hist.data?.registros.length === 0 && 'Nenhum registro.'}
      </details>
    </>
  );
}
