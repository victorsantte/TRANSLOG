import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, URL_API } from '../api/cliente';
import { lerToken } from '../api/sessao';
import { MinhaViagemPainel, type EntregaVista, type ModeloViagem } from './MinhaViagemPainel';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=91-1837
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=91-1996
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=92-1896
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
  const cliente = useQueryClient();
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

  async function confirmar(pedidoId: string) {
    const token = lerToken();
    if (!token) return;
    const resposta = await fetch(
      `${URL_API}/api/v1/motorista/minha-viagem/pedidos/${pedidoId}/entregar?descricao=Entrega%20confirmada`,
      { method: 'POST', headers: { authorization: `Bearer ${token}` } },
    );
    if (!resposta.ok) throw new Error('entrega');
    await cliente.invalidateQueries({ queryKey: ['minha-viagem'] });
  }

  async function problema(pedidoId: string, descricao: string) {
    const { response } = await api.POST('/api/v1/pedidos/{pedidoId}/ocorrencias', {
      params: { path: { pedidoId } },
      body: { tipo: 'AVARIA', descricao },
    });
    if (!response.ok) throw new Error('problema');
    await cliente.invalidateQueries({ queryKey: ['minha-viagem'] });
  }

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
    onConfirmar: (pedidoId) => void confirmar(pedidoId),
    onProblema: (pedidoId, descricao) => void problema(pedidoId, descricao),
  };
  return <MinhaViagemPainel modelo={modelo} />;
}
