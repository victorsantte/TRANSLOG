import { useAuth } from './contexto';
import type { Permissao } from '../permissoes/menus';
import { ErroApi } from '../api/erros';

export function usePode(permissao: Permissao): boolean {
  const { sessao } = useAuth();
  return sessao?.permissoes.includes(permissao) ?? false;
}

export function ehErroApi(erro: unknown): erro is ErroApi {
  return erro instanceof ErroApi;
}
