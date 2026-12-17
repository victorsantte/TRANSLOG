import { useQueryClient } from '@tanstack/react-query';
import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { api, normalizarErro } from '../api/cliente';
import { guardarToken, lerToken, limparToken } from '../api/sessao';
import { ehPerfil } from '../permissoes/menus';
import { ContextoAuth, type Sessao } from './contexto';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [sessao, setSessao] = useState<Sessao | null>(null);
  const [carregando, setCarregando] = useState(true);

  const cache = useQueryClient();
  const sair = useCallback(() => {
    limparToken();
    cache.clear();
    setSessao(null);
  }, [cache]);

  const carregar = useCallback(async () => {
    const token = lerToken();
    if (!token) {
      setSessao(null);
      return;
    }
    const { data, response } = await api.GET('/api/v1/me');
    if (!response.ok || !data?.usuario) {
      sair();
      return;
    }
    const perfil = data.usuario.perfil?.nome;
    if (!ehPerfil(perfil)) {
      sair();
      return;
    }
    setSessao({
      token,
      nome: data.usuario.nome ?? '',
      email: data.usuario.email ?? '',
      perfil,
      permissoes: data.permissoes ?? [],
    });
  }, [sair]);

  useEffect(() => {
    void carregar().finally(() => setCarregando(false));
    const aoSair = () => sair();
    window.addEventListener('translog:sair', aoSair);
    return () => window.removeEventListener('translog:sair', aoSair);
  }, [carregar, sair]);

  async function entrar(email: string, senha: string): Promise<void> {
    const { data, response } = await api.POST('/api/v1/auth/login', {
      body: { email, senha },
    });
    if (!response.ok || !data?.accessToken) {
      throw await normalizarErro(response);
    }
    cache.clear();
    guardarToken(data.accessToken);
    await carregar();
  }

  return (
    <ContextoAuth.Provider value={{ sessao, carregando, entrar, sair }}>
      {children}
    </ContextoAuth.Provider>
  );
}
