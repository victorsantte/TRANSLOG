import { useQueryClient } from '@tanstack/react-query';
import { URL_API } from '../api/cliente';
import { lerToken } from '../api/sessao';

type TipoProblema = 'AVARIA' | 'ATRASO' | 'DEVOLUCAO';

export function useAcoesProblema() {
  const cliente = useQueryClient();

  async function registrar(
    pedidoId: string,
    descricao: string,
    tipo: TipoProblema,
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

  async function foto(ocorrenciaId: number, arquivo: File, nome: string, documento: string) {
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

  return { registrar, foto };
}
