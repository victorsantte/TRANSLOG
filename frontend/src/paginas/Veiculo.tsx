import { FiscalVeiculo } from './FiscalVeiculo';
import { useState } from 'react';
import { NavLink, useNavigate, useParams } from 'react-router';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { usePode } from '../auth/pode';
import { Botao, BotaoIcone } from '../componentes/Botao';
import { BarraCapacidade } from '../componentes/BarraCapacidade';
import { Icone } from '../componentes/icones';
import { Migalhas } from '../componentes/Navegacao';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { ErroApi } from '../api/erros';
import { formatarData } from './comercial';
import { estadoDoConsumo, faixasDeMotivos, percentualIntervalo, percentualPeriodo } from './frota';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-2887
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-3184
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-3490
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-3759
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=62-4062
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=67-5989
export function Veiculo({ aba }: { aba: 'documentos' | 'manutencao' }) {
  const { id = '' } = useParams();
  const navegar = useNavigate();
  const cache = useQueryClient();
  const podeFrota = usePode('FROTA_GERENCIAR');
  const podeManutencao = usePode('MANUTENCAO_GERENCIAR');
  const [bloquear, setBloquear] = useState(false);
  const [liberar, setLiberar] = useState(false);
  const veiculo = useQuery({
    queryKey: ['veiculo', id],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/veiculos/{id}', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw new Error('veiculo');
      return data;
    },
  });
  const aptidao = useQuery({
    queryKey: ['veiculo', id, 'aptidao'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/veiculos/{id}/aptidao', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw new Error('aptidao');
      return data;
    },
  });
  const invalidar = async () => {
    await cache.invalidateQueries({ queryKey: ['veiculo', id] });
    await cache.invalidateQueries({ queryKey: ['veiculos'] });
  };

  if (veiculo.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Abrindo o veículo." />;
  }
  if (veiculo.isError) return <TelaErro mensagem="Não foi possível abrir o veículo." />;
  const item = veiculo.data;
  const motivos = faixasDeMotivos(aptidao.data?.motivos ?? []);
  const base = `/veiculos/${id}`;

  return (
    <section className={estilos.pagina}>
      <Migalhas niveis={['Frota', 'Veículos', item.placa ?? 'Veículo']} />
      <header className={estilos.cabeca}>
        <div>
          <h1>Veículo</h1>
          <p className={estilos.apoio}>
            {item.placa} · {item.modelo} · {item.kmAtual ?? '—'} km
          </p>
        </div>
        {podeFrota ? (
          <div className={estilos.acoes}>
            {item.status === 'BLOQUEADO' ? (
              <Botao acao="veiculo.liberar" onClick={() => setLiberar(true)}>
                Liberar veículo
              </Botao>
            ) : item.status !== 'INATIVO' ? (
              <Botao acao="veiculo.bloquear" tipo="Perigo" onClick={() => setBloquear(true)}>
                Bloquear
              </Botao>
            ) : null}
            {item.status === 'INATIVO' ? (
              <AcaoSimples id={id} caminho="reativar" rotulo="Reativar" acao="veiculo.reativar" />
            ) : (
              <AcaoSimples id={id} caminho="inativar" rotulo="Inativar" acao="veiculo.inativar" />
            )}
          </div>
        ) : null}
      </header>
      <p>
        Status <strong>{item.status}</strong>
        {item.motivoBloqueio ? ` · ${item.motivoBloqueio}` : ''}
      </p>
      {podeFrota && aba === 'documentos' && <FiscalVeiculo v={item} />}
      <nav className={estilos.abas}>
        <NavLink to={base} end data-acao="veiculo.aba.documentos">
          Documentos
        </NavLink>
        <NavLink to={`${base}/manutencao`} data-acao="veiculo.aba.manutencao">
          Manutenção
        </NavLink>
      </nav>
      {aba === 'documentos' ? <Documentos id={id} pode={podeFrota} /> : null}
      {aba === 'manutencao' ? (
        <PlanosDoVeiculo
          id={id}
          kmAtual={item.kmAtual ?? 0}
          podeCriar={podeManutencao}
          onOrdens={() => void navegar('/manutencao/ordens')}
        />
      ) : null}
      <article className={estilos.painel}>
        <h2>{aptidao.data?.apto ? 'Apto' : 'Motivos da inaptidão'}</h2>
        {aptidao.isPending ? <p>Consultando a aptidão.</p> : null}
        {aptidao.data?.apto ? <p>Nenhum motivo de inaptidão.</p> : null}
        {motivos.map((motivo) => (
          <FaixaAlerta
            key={motivo.texto}
            nivel={motivo.nivel}
            mostrarTitulo={false}
            mensagem={motivo.texto}
          />
        ))}
      </article>
      {bloquear ? (
        <Bloqueio
          id={id}
          aoFechar={() => setBloquear(false)}
          aoSalvar={async () => {
            setBloquear(false);
            await invalidar();
          }}
        />
      ) : null}
      {liberar ? (
        <Confirmacao
          titulo="Liberar veículo?"
          acao="veiculo.liberar.confirmar"
          aoFechar={() => setLiberar(false)}
          aoConfirmar={async () => {
            const { response } = await api.POST('/api/v1/veiculos/{id}/liberar', {
              params: { path: { id } },
            });
            if (!response.ok) throw await normalizarErro(response);
            setLiberar(false);
            await invalidar();
          }}
        />
      ) : null}
    </section>
  );
}

function AcaoSimples({
  id,
  caminho,
  rotulo,
  acao,
}: {
  id: string;
  caminho: 'inativar' | 'reativar';
  rotulo: string;
  acao: string;
}) {
  const cache = useQueryClient();
  const mutacao = useMutation({
    mutationFn: async () => {
      const pedido =
        caminho === 'inativar'
          ? api.POST('/api/v1/veiculos/{id}/inativar', { params: { path: { id } } })
          : api.POST('/api/v1/veiculos/{id}/reativar', { params: { path: { id } } });
      const { response } = await pedido;
      if (!response.ok) throw await normalizarErro(response);
    },
    onSuccess: async () => {
      await cache.invalidateQueries({ queryKey: ['veiculo', id] });
    },
  });
  return (
    <Botao acao={acao} tipo="Secundário" onClick={() => mutacao.mutate()}>
      {rotulo}
    </Botao>
  );
}

function Documentos({ id, pode }: { id: string; pode: boolean }) {
  const [linhas, setLinhas] = useState<
    { tipo?: string; exercicio?: number; dataVencimento?: string; situacao?: string }[]
  >([]);
  const [erro, setErro] = useState('');
  const consultar = useMutation({
    mutationFn: async () => {
      const { data, response } = await api.POST('/api/v1/veiculos/{id}/documentos/consultar', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw await normalizarErro(response);
      return data;
    },
    onSuccess: (data) => {
      setErro('');
      setLinhas(data);
    },
    onError: (falha) =>
      setErro(falha instanceof ErroApi ? falha.message : 'Não foi possível consultar.'),
  });
  return (
    <div className={estilos.painel}>
      <p className={estilos.apoio}>Não há GET de documentos. A lista sai da consulta simulada.</p>
      {pode ? (
        <Botao
          acao="veiculo.documentos.consultar"
          tipo="Secundário"
          onClick={() => consultar.mutate()}
        >
          Consultar documentos
        </Botao>
      ) : (
        <p>Consulta indisponível para este perfil.</p>
      )}
      {erro ? <FaixaAlerta nivel="Crítico" mostrarTitulo={false} mensagem={erro} /> : null}
      {linhas.map((doc) => (
        <p key={`${doc.tipo}-${doc.exercicio}`}>
          {doc.tipo} · {doc.exercicio} · {formatarData(doc.dataVencimento)} · {doc.situacao}
        </p>
      ))}
    </div>
  );
}

export function PlanosDoVeiculo({
  id,
  kmAtual,
  podeCriar,
  onOrdens,
}: {
  id: string;
  kmAtual: number;
  podeCriar: boolean;
  onOrdens?: () => void;
}) {
  const cache = useQueryClient();
  const planos = useQuery({
    queryKey: ['veiculo', id, 'planos'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/veiculos/{id}/planos', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw new Error('planos');
      return data;
    },
  });
  const [descricao, setDescricao] = useState('');
  const [intervaloKm, setIntervaloKm] = useState('10000');
  const criar = useMutation({
    mutationFn: async () => {
      const { response } = await api.POST('/api/v1/veiculos/{id}/planos', {
        params: { path: { id } },
        body: {
          descricao,
          criterio: 'KM',
          intervaloKm: Number(intervaloKm),
          kmUltimaManutencao: kmAtual,
        },
      });
      if (!response.ok) throw await normalizarErro(response);
    },
    onSuccess: async () => {
      setDescricao('');
      await cache.invalidateQueries({ queryKey: ['veiculo', id, 'planos'] });
    },
  });
  if (planos.isPending) return <p>Carregando os planos.</p>;
  if (planos.isError) return <p>Não foi possível listar os planos.</p>;
  const hoje = new Date();
  return (
    <div className={estilos.painel}>
      <h2>Planos preventivos</h2>
      {planos.data.length === 0 ? <p>Nenhum plano.</p> : null}
      {planos.data.map((plano) => {
        const km =
          plano.kmUltimaManutencao != null && plano.kmProxima != null
            ? percentualIntervalo(kmAtual, plano.kmUltimaManutencao, plano.kmProxima)
            : null;
        const data =
          plano.dataUltimaManutencao && plano.dataProxima
            ? percentualPeriodo(plano.dataUltimaManutencao, plano.dataProxima, hoje)
            : null;
        return (
          <article key={plano.id}>
            <strong>{plano.descricao}</strong>
            <p>
              {plano.criterio} · {plano.status}
            </p>
            {km != null ? (
              <BarraCapacidade
                rotulo={`${Math.round(km)}% do intervalo de km`}
                estado={estadoDoConsumo(km)}
                percentual={km}
              />
            ) : (
              <p>Intervalo de km indisponível.</p>
            )}
            {data != null ? (
              <BarraCapacidade
                rotulo={`${Math.round(data)}% do prazo`}
                estado={estadoDoConsumo(data)}
                percentual={data}
              />
            ) : (
              <p>Prazo indisponível.</p>
            )}
          </article>
        );
      })}
      {podeCriar ? (
        <form
          onSubmit={(evento) => {
            evento.preventDefault();
            criar.mutate();
          }}
        >
          <label>
            Descrição
            <input
              value={descricao}
              data-acao="plano.descricao"
              onChange={(evento) => setDescricao(evento.target.value)}
            />
          </label>
          <label>
            Intervalo km
            <input
              value={intervaloKm}
              data-acao="plano.intervalo"
              onChange={(evento) => setIntervaloKm(evento.target.value)}
            />
          </label>
          <Botao acao="plano.novo" type="submit">
            Novo plano
          </Botao>
          {onOrdens ? (
            <Botao acao="manutencao.ordens" tipo="Secundário" onClick={onOrdens}>
              Ordens de serviço
            </Botao>
          ) : null}
        </form>
      ) : null}
    </div>
  );
}

function Bloqueio({
  id,
  aoFechar,
  aoSalvar,
}: {
  id: string;
  aoFechar: () => void;
  aoSalvar: () => Promise<void>;
}) {
  const [motivo, setMotivo] = useState('');
  const [erro, setErro] = useState('');
  const salvar = useMutation({
    mutationFn: async () => {
      if (!motivo.trim()) {
        setErro('Informe o motivo.');
        return;
      }
      const { response } = await api.POST('/api/v1/veiculos/{id}/bloquear', {
        params: { path: { id } },
        body: { motivo },
      });
      if (!response.ok) throw await normalizarErro(response);
      await aoSalvar();
    },
    onError: (falha) =>
      setErro(falha instanceof ErroApi ? falha.message : 'Não foi possível bloquear.'),
  });
  return (
    <div className={estilos.overlay}>
      <form
        className={estilos.dialogo}
        role="dialog"
        aria-label="Bloquear veículo"
        onSubmit={(evento) => {
          evento.preventDefault();
          salvar.mutate();
        }}
      >
        <header>
          <h2>Bloquear veículo</h2>
          <BotaoIcone
            acao="veiculo.bloquear.fechar"
            tipo="Fantasma"
            rotulo="Fechar"
            onClick={aoFechar}
          >
            <Icone nome="x" />
          </BotaoIcone>
        </header>
        <div className={estilos.miolo}>
          <label>
            Motivo
            <input
              value={motivo}
              data-acao="veiculo.bloquear.motivo"
              aria-invalid={erro ? true : undefined}
              onChange={(evento) => setMotivo(evento.target.value)}
            />
            {erro ? (
              <span className={estilos.erro} role="alert">
                {erro}
              </span>
            ) : null}
          </label>
        </div>
        <footer>
          <Botao acao="veiculo.bloquear.cancelar" tipo="Secundário" onClick={aoFechar}>
            Cancelar
          </Botao>
          <Botao acao="veiculo.bloquear.confirmar" type="submit">
            Bloquear
          </Botao>
        </footer>
      </form>
    </div>
  );
}

function Confirmacao({
  titulo,
  acao,
  aoFechar,
  aoConfirmar,
}: {
  titulo: string;
  acao: string;
  aoFechar: () => void;
  aoConfirmar: () => Promise<void>;
}) {
  const [erro, setErro] = useState('');
  return (
    <div className={estilos.overlay}>
      <section className={estilos.dialogo} role="alertdialog" aria-label={titulo}>
        <div className={estilos.miolo}>
          <h2>{titulo}</h2>
          {erro ? <p role="alert">{erro}</p> : null}
        </div>
        <footer>
          <Botao acao="veiculo.liberar.cancelar" tipo="Secundário" onClick={aoFechar}>
            Cancelar
          </Botao>
          <Botao
            acao={acao}
            onClick={() => {
              void aoConfirmar().catch((falha: unknown) =>
                setErro(falha instanceof ErroApi ? falha.message : 'Não foi possível liberar.'),
              );
            }}
          >
            Confirmar
          </Botao>
        </footer>
      </section>
    </div>
  );
}
