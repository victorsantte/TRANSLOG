import { useQuery } from '@tanstack/react-query';
import { api } from '../api/cliente';
export function useViagemAtual(monitorar = false) {
  return useQuery({
    refetchInterval: monitorar ? 60000 : false,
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
}
