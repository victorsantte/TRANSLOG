import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router';
import { api, URL_API } from '../api/cliente';
import { lerToken } from '../api/sessao';
import { MinhaViagemPainel, type EntregaVista, type ModeloViagem } from './MinhaViagemPainel';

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
  const cliente = useQueryClient();
  const navegar = useNavigate();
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

  async function problema(
    pedidoId: string,
    descricao: string,
    tipo: 'AVARIA' | 'ATRASO' | 'DEVOLUCAO',
  ): Promise<number> {
    const token = lerToken();
    if (!token) throw new Error('sessão');
    const resposta = await fetch(`${URL_API}/api/v1/pedidos/${pedidoId}/ocorrencias`, {
      method: 'POST',
      headers: { authorization: `Bearer ${token}`, 'content-type': 'application/json' },
      body: JSON.stringify({ tipo, descricao }),
    });
    if (!resposta.ok) throw new Error('problema');
    const corpo = (await resposta.json()) as { id?: number };
    if (corpo.id == null) throw new Error('problema');
    await cliente.invalidateQueries({ queryKey: ['minha-viagem'] });
    return corpo.id;
  }

  async function fotoDoProblema(
    ocorrenciaId: number,
    arquivo: File,
    nome: string,
    documento: string,
  ) {
    const token = lerToken();
    if (!token) throw new Error('sessão');
    const params = new URLSearchParams({
      tipo: 'FOTO',
      nomeRecebedor: nome,
      documentoRecebedor: documento,
    });
    const corpo = new FormData();
    corpo.append('arquivo', arquivo);
    const resposta = await fetch(
      `${URL_API}/api/v1/ocorrencias/${ocorrenciaId}/comprovantes?${params.toString()}`,
      { method: 'POST', headers: { authorization: `Bearer ${token}` }, body: corpo },
    );
    if (!resposta.ok) throw new Error('foto');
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
    onAbrir: (pedidoId) => void navegar(`/motorista/entrega/${pedidoId}`),
    onConfirmar: (pedidoId) => void navegar(`/motorista/entrega/${pedidoId}/confirmar`),
    onProblema: problema,
    onFotoProblema: fotoDoProblema,
  };
  return <MinhaViagemPainel modelo={modelo} />;
}
