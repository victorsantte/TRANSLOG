import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { useAuth } from '../auth/contexto';
import { Botao } from '../componentes/Botao';
import { Modal } from '../componentes/Modal';
import { EstadoTabela } from '../componentes/Tabela';
import { formatarMoeda } from './comercial';
import type { components } from '../api/schema';
import estilos from './Cadastro.module.css';

type Ciot = components['schemas']['CiotView'];

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-6567
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=85-5030
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=85-5102
export function CiotVale() {
  const { viagemId = '' } = useParams();
  const { sessao } = useAuth();
  const edita = sessao?.perfil === 'Financeiro';
  const cache = useQueryClient();
  const [busca, setBusca] = useState('');
  const [modal, setModal] = useState<'ciot' | 'vale' | null>(null);
  const [numero, setNumero] = useState('');
  const [valor, setValor] = useState('');
  const [erro, setErro] = useState('');
  const viagem = useQuery({
    queryKey: ['viagem', viagemId],
    enabled: Boolean(viagemId),
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/viagens/{id}', {
        params: { path: { id: viagemId } },
      });
      if (!response.ok || !data) throw new Error('viagem');
      return data;
    },
  });
  const ciot = useQuery({
    queryKey: ['fiscal', 'ciot', viagemId],
    enabled: Boolean(viagemId),
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/viagens/{viagemId}/ciot', {
        params: { path: { viagemId } },
      });
      if (response.status === 404) return null;
      if (!response.ok || !data) throw new Error('ciot');
      return data;
    },
  });
  const vales = useQuery({
    queryKey: ['fiscal', 'vales', viagemId],
    enabled: Boolean(viagemId),
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/viagens/{viagemId}/vales-pedagio', {
        params: { path: { viagemId } },
      });
      if (!response.ok || !data) throw new Error('vales');
      return data;
    },
  });

  async function registrar() {
    if (!numero || !valor) return;
    setErro('');
    const body = { numero, valor: Number(valor.replace(',', '.')) };
    const chamada =
      modal === 'ciot'
        ? api.POST('/api/v1/viagens/{viagemId}/ciot', { params: { path: { viagemId } }, body })
        : api.POST('/api/v1/viagens/{viagemId}/vales-pedagio', {
            params: { path: { viagemId } },
            body,
          });
    const { response } = await chamada;
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setModal(null);
    setNumero('');
    setValor('');
    await cache.invalidateQueries({ queryKey: ['fiscal', 'ciot', viagemId] });
    await cache.invalidateQueries({ queryKey: ['fiscal', 'vales', viagemId] });
  }

  if (viagem.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando a viagem." />;
  }
  if (viagem.isError) return <p role="alert">Não foi possível abrir a viagem.</p>;

  const termo = busca.trim().toLocaleLowerCase('pt-BR');
  const cabe = (item: { numero?: string; valor?: number }) =>
    !termo || `${item.numero ?? ''} ${item.valor ?? ''}`.toLocaleLowerCase('pt-BR').includes(termo);
  const ciotVisivel = ciot.data && cabe(ciot.data) ? ciot.data : null;
  const valesVisiveis = (vales.data ?? []).filter((vale) => cabe(vale));

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>CIOT e vale-pedágio</h1>
          <p className={estilos.apoio}>
            {viagem.data.codigoViagem ?? '—'} · {viagem.data.veiculo?.placa ?? '—'}
          </p>
        </div>
      </header>
      <Link to={`/viagens/${viagemId}`}>Ver viagem</Link>
      <label>
        Buscar viagem
        <input
          value={busca}
          placeholder="Buscar viagem"
          data-acao="fiscal.ciot.busca"
          onChange={(evento) => setBusca(evento.target.value)}
        />
      </label>
      <p>Registro por viagem.</p>
      {ciot.isPending ? <p>Carregando o CIOT.</p> : null}
      {ciotVisivel ? <CiotLinha ciot={ciotVisivel} /> : <p>Nenhum CIOT nesta viagem.</p>}
      <Botao
        acao="fiscal.ciot.abrir"
        disabled={!edita || Boolean(ciot.data)}
        onClick={() => setModal('ciot')}
      >
        Registrar CIOT
      </Botao>
      {edita ? null : <p>Somente consulta</p>}
      {edita && ciot.data ? <p>Esta viagem já tem CIOT.</p> : null}
      <h2>Vale-pedágio</h2>
      {valesVisiveis.length === 0 ? <p>Nenhum vale-pedágio nesta viagem.</p> : null}
      {valesVisiveis.map((vale) => (
        <p key={vale.id}>
          {vale.numero ?? '—'} · {formatarMoeda(vale.valor)}
        </p>
      ))}
      <Botao acao="fiscal.vale.abrir" disabled={!edita} onClick={() => setModal('vale')}>
        Registrar vale-pedágio
      </Botao>
      {edita ? null : <p>Somente consulta</p>}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
      <Modal
        tipo="Formulário"
        titulo={modal === 'vale' ? 'Registrar vale-pedágio' : 'Registrar CIOT'}
        aberto={Boolean(modal)}
        aoFechar={() => setModal(null)}
      >
        <label>
          Número
          <input
            value={numero}
            data-acao="fiscal.registro.numero"
            onChange={(evento) => setNumero(evento.target.value)}
          />
        </label>
        <label>
          Valor
          <input
            value={valor}
            inputMode="decimal"
            data-acao="fiscal.registro.valor"
            onChange={(evento) => setValor(evento.target.value)}
          />
        </label>
        <p>
          {modal === 'vale'
            ? 'Registrar o vale-pedágio. Número e valor.'
            : 'Registrar o CIOT desta viagem. Número e valor.'}
        </p>
        <Botao acao="fiscal.registro.cancelar" tipo="Secundário" onClick={() => setModal(null)}>
          Cancelar
        </Botao>
        <Botao
          acao="fiscal.registro.confirmar"
          disabled={!numero || !valor}
          onClick={() => void registrar()}
        >
          Registrar
        </Botao>
        {!numero || !valor ? <p>Informe número e valor.</p> : null}
      </Modal>
    </section>
  );
}

function CiotLinha({ ciot }: { ciot: Ciot }) {
  return (
    <p>
      CIOT {ciot.numero ?? '—'} · {formatarMoeda(ciot.valor)} · {ciot.status ?? '—'}
    </p>
  );
}
