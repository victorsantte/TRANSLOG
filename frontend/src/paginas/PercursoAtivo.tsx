import { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Acao } from './Acao';
import { executar, type Dados } from './operacoes';
import { lerToken } from '../api/sessao';

export function Compartilhar({ id }: { id: string }) {
  const cache = useQueryClient();
  const [msg, M] = useState('');
  const [ocupado, B] = useState(false);
  function enviar() {
    const token = lerToken();
    if (!navigator.geolocation) {
      M('Localização indisponível neste navegador.');
      return;
    }
    B(true);
    M('Obtendo posição…');
    navigator.geolocation.getCurrentPosition(
      async (p) => {
        try {
          if (lerToken() !== token) return;
          await executar('motorista/viagens/' + id + '/posicoes', 'POST', {
            latitude: p.coords.latitude,
            longitude: p.coords.longitude,
            capturadoEm: new Date(p.timestamp).toISOString(),
          });
          M('Posição enviada às ' + new Date().toLocaleTimeString('pt-BR'));
          await cache.invalidateQueries({ queryKey: ['minha-viagem-posicoes', id] });
        } catch (e) {
          M(e instanceof Error ? e.message : 'Falha no envio.');
        } finally {
          B(false);
        }
      },
      (e) => {
        M(
          e.code === 1
            ? 'Permita o acesso à localização nas configurações do navegador.'
            : 'Não foi possível obter a posição. Tente novamente.',
        );
        B(false);
      },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 },
    );
  }
  return (
    <section className="tl-box">
      <button disabled={ocupado} onClick={enviar}>
        Compartilhar localização
      </button>
      <p>Envia uma única posição para esta viagem.</p>
      <span role="status">{msg}</span>
    </section>
  );
}

export function Trilha({ id, ativa }: { id: string; ativa: boolean }) {
  const consulta = useQuery({
    queryKey: ['gps-da-viagem', id],
    queryFn: () => executar<Dados<'PosicaoViagemView'>[]>('motorista/viagens/' + id + '/posicoes'),
    refetchInterval: ativa ? 30000 : false,
    retry: false,
  });
  const pontos = (consulta.data ?? []).filter((v) => v.latitude != null && v.longitude != null);
  const ult = pontos.at(-1);
  return (
    <details className="tl-acao">
      <summary>Rastreamento GPS · {pontos.length} posições</summary>
      {consulta.isError ? (
        'Não foi possível consultar a trilha.'
      ) : consulta.isPending ? (
        'Consultando…'
      ) : !ult ? (
        'Sem posições registradas.'
      ) : (
        <>
          <p>Última atualização: {new Date(ult.capturadoEm!).toLocaleString('pt-BR')}</p>
          <ol>
            {pontos
              .slice(-20)
              .reverse()
              .map((v) => (
                <li key={v.id}>
                  {new Date(v.capturadoEm!).toLocaleString('pt-BR')} ·{' '}
                  <a
                    target="_blank"
                    rel="noreferrer"
                    href={
                      'https://www.openstreetmap.org/?mlat=' +
                      v.latitude +
                      '&mlon=' +
                      v.longitude +
                      '#map=16/' +
                      v.latitude +
                      '/' +
                      v.longitude
                    }
                  >
                    Abrir posição no mapa
                  </a>
                </li>
              ))}
          </ol>
        </>
      )}
      <button onClick={() => void consulta.refetch()}>Atualizar posições</button>
    </details>
  );
}

type V = Dados<'ViagemView'>;
export function Ajuste({ v }: { v: V }) {
  const [ordem, S] = useState(() =>
    (v.paradas ?? [])
      .filter((x) => x.status === 'PENDENTE' && x.id != null)
      .sort((a, b) => Number(a.sequencia) - Number(b.sequencia)),
  );
  const end = useQuery({
    queryKey: ['enderecos-viagem', v.id, v.version],
    queryFn: async () => {
      const mapa = new Map<number, string>();
      for (const p of v.pedidos ?? []) {
        if (!p.id) continue;
        const pedido = await executar<Dados<'PedidoView'>>('pedidos/' + p.id);
        for (const e of [pedido.origem, pedido.destino])
          if (e?.id)
            mapa.set(e.id, [e.logradouro, e.numero, e.cidade, e.uf].filter(Boolean).join(', '));
      }
      return mapa;
    },
  });
  function mover(i: number, j: number) {
    const a = [...ordem];
    a.splice(j, 0, ...a.splice(i, 1));
    S(a);
  }
  return (
    <Acao
      titulo="Ajustar sequência de paradas"
      botao="Salvar roteiro"
      salvar={() =>
        executar('viagens/' + v.id + '/roteiro', 'PUT', { paradas: ordem.map((p) => p.id) })
      }
    >
      <ol style={{ gridColumn: '1/-1' }}>
        {ordem.map((p, i) => (
          <li key={p.id}>
            {p.tipo} · {end.data?.get(p.idEndereco!) ?? 'Endereço ' + p.idEndereco} ·{' '}
            {v.pedidos?.find((x) => x.idParadaEntrega === p.id)?.numero}
            <button type="button" disabled={i === 0} onClick={() => mover(i, i - 1)}>
              Subir
            </button>{' '}
            <button type="button" disabled={i === ordem.length - 1} onClick={() => mover(i, i + 1)}>
              Descer
            </button>
          </li>
        ))}
      </ol>
    </Acao>
  );
}

export function Conferencia({ v }: { v: V }) {
  const dados = useQuery({
    queryKey: ['conferencia', v.id, v.status],
    retry: false,
    queryFn: async () => {
      const linhas: string[] = [];
      for (const p of v.pedidos ?? []) {
        if (!p.id || p.status === 'CANCELADO') continue;
        const av = await executar<Dados<'AvariaView'>[]>('pedidos/' + p.id + '/avarias');
        const ocorrencias =
          v.status === 'EM_ROTA'
            ? await executar<Dados<'OcorrenciaView'>[]>('pedidos/' + p.id + '/ocorrencias')
            : [];
        const final = ocorrencias.find((o) => o.viagemId === v.id && o.tipo !== 'ATRASO');
        linhas.push(
          p.numero +
            ' · ' +
            (av.some((a) => a.status === 'PENDENTE') ? 'Avaria pendente' : 'Sem avaria pendente') +
            (v.status === 'EM_ROTA' ? ' · ' + (final?.tipo ?? 'Falta ocorrência final') : ''),
        );
      }
      if (v.status === 'PLANEJADA') {
        const [veiculos, motoristas] = await Promise.all(
          ['veiculos', 'motoristas'].map((r) => executar<{ id: string }[]>(r + '/aptos')),
        );
        linhas.push(
          veiculos.some((a) => a.id === v.veiculo?.id) ? 'Veículo apto' : 'Verifique o veículo',
          motoristas.some((a) => a.id === v.motorista?.id)
            ? 'Motorista apto'
            : 'Verifique o motorista',
        );
      }
      return linhas;
    },
  });
  return (
    <details className="tl-acao">
      <summary>Conferência antes de {v.status === 'PLANEJADA' ? 'iniciar' : 'finalizar'}</summary>
      {v.status === 'PLANEJADA' && (
        <p>
          Confirme com o setor fiscal o CT-e dos pedidos e o MDF-e da viagem, com os XMLs. A
          validação final ocorre na saída.
        </p>
      )}
      {dados.isError
        ? 'Não foi possível conferir todos os dados.'
        : dados.isPending
          ? 'Consultando…'
          : dados.data.map((x, i) => <p key={i}>{x}</p>)}
      <button onClick={() => void dados.refetch()}>Conferir novamente</button>
    </details>
  );
}
