import { createContext, useContext } from 'react';
import type { Perfil } from '../permissoes/menus';

export type Sessao = {
  token: string;
  nome: string;
  email: string;
  perfil: Perfil;
  permissoes: string[];
};

export type Auth = {
  sessao: Sessao | null;
  carregando: boolean;
  entrar: (email: string, senha: string) => Promise<void>;
  sair: () => void;
};

export const ContextoAuth = createContext<Auth | null>(null);

export function useAuth(): Auth {
  const valor = useContext(ContextoAuth);
  if (!valor) throw new Error('AuthProvider ausente');
  return valor;
}
