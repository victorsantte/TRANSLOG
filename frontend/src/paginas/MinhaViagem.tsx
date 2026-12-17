import { Compartilhar } from './PercursoAtivo';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router';
import type { components } from '../api/schema';
import { api } from '../api/cliente';
import {
  MinhaViagemPainel,
  type EntregaVista,
  type ModeloViagem,
  type PosicaoVista,
  type TrilhaVista,
} from './MinhaViagemPainel';
import { useAcoesProblema } from './problemaMotorista';

const ULTIMAS_POSICOES = 5;

function ultimasPosicoes(lista: components['schemas']['PosicaoViagemView'][]): PosicaoVista[] {
  return lista
    .flatMap((posicao) =>
      posicao.capturadoEm !== undefined &&
      typeof posicao.latitude === 'number' &&
      typeof posicao.longitude === 'number'
        ? [
            {
              id: posicao.id ?? posicao.capturadoEm,
              capturadoEm: posicao.capturadoEm,
              latitude: posicao.latitude,
              longitude: posicao.longitude,
            },
          ]
        : [],
    )
    .slice(-ULTIMAS_POSICOES)
    .reverse();
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=91-1837
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=91-1996
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=92-1896
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=98-2218
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=92-1935
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=98-2152

function enderecoDe(entrega: {
  endereco?: { logradouro?: string; numero?: string; cidade?: string; uf?: string };
}): string {
  const endereco = entrega.endereco;
  if (!endereco) return 'Endereço não informado';
  return [endereco.logradouro, endereco.numero, endereco.cidade, endereco.uf]
    .filter(Boolean)
    .join(', ');
}

export function MinhaViagem() {
  const navegar = useNavigate();
  const { registrar, foto } = useAcoesProblema();
  const consulta = useQuery({
    queryKey: ['minha-viagem'],
    queryFn: async () => {
      try {
        const { data, response } = await api.GET('/api/v1/motorista/minha-viagem');
        if (response.status === 404) return { tipo: 'vazia' as const };
        if (!response.ok || !data) return { tipo: 'erro' as const };
        return { tipo: 'viagem' as const, dados: data };
      } catch {
        return { tipo: 'rede' as const };
      }
    },
  });

  const viagemId = consulta.data?.tipo === 'viagem' ? consulta.data.dados.viagemId : undefined;
  const trilha = useQuery({
    queryKey: ['minha-viagem-posicoes', viagemId],
    enabled: Boolean(viagemId),
    queryFn: async (): Promise<TrilhaVista> => {
      if (!viagemId) return { tipo: 'indisponivel' };
      try {
        const { data, response } = await api.GET('/api/v1/motorista/viagens/{viagemId}/posicoes', {
          params: { path: { viagemId } },
        });
        if (!response.ok || !data) return { tipo: 'indisponivel' };
        return { tipo: 'ok', posicoes: ultimasPosicoes(data) };
      } catch {
        return { tipo: 'indisponivel' };
      }
    },
  });

  if (consulta.isPending) return <MinhaViagemPainel modelo={{ tipo: 'carregando' }} />;
  if (!consulta.data || consulta.data.tipo === 'erro') {
    return <MinhaViagemPainel modelo={{ tipo: 'erro' }} />;
  }
  if (consulta.data.tipo === 'rede') {
    return <MinhaViagemPainel modelo={{ tipo: 'rede', onTentar: () => void consulta.refetch() }} />;
  }
  if (consulta.data.tipo === 'vazia') return <MinhaViagemPainel modelo={{ tipo: 'vazia' }} />;

  const dados = consulta.data.dados;
  const entregas: EntregaVista[] = (dados.entregas ?? []).map((entrega) => ({
    pedidoId: entrega.pedidoId ?? '',
    numero: entrega.numero ?? 'Pedido',
    destinatario: entrega.destinatario ?? 'Destinatário não informado',
    endereco: enderecoDe(entrega),
    pendente: entrega.pendente ?? false,
  }));
  const modelo: ModeloViagem = {
    tipo: 'viagem',
    codigo: dados.codigo ?? 'Viagem',
    status: dados.status ?? '',
    entregas,
    trilha: trilha.data ?? { tipo: 'carregando' },
    onAbrir: (pedidoId) => void navegar(`/motorista/entrega/${pedidoId}`),
    onConfirmar: (pedidoId) => void navegar(`/motorista/entrega/${pedidoId}/confirmar`),
    onProblema: registrar,
    onFotoProblema: foto,
  };
  return (
    <>
      {viagemId && dados.status === 'EM_ROTA' && <Compartilhar id={viagemId} />}
      <MinhaViagemPainel modelo={modelo} />
    </>
  );
}
