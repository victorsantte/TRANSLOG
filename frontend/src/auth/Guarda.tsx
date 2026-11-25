import type { ReactNode } from 'react';
import { Navigate } from 'react-router';
import { useAuth } from './contexto';
import type { Perfil } from '../permissoes/menus';

export function Guarda({ children, perfis }: { children: ReactNode; perfis?: readonly Perfil[] }) {
  const { sessao, carregando } = useAuth();
  if (carregando) return null;
  if (!sessao) return <Navigate to="/login" replace />;
  if (perfis && !perfis.includes(sessao.perfil)) return <Navigate to="/sem-permissao" replace />;
  return children;
}
