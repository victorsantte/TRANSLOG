import { useAuth } from '../auth/contexto';
import { frameDaRota } from '../permissoes/frames';

export function Inicio() {
  const { sessao } = useAuth();
  const titulo = sessao ? frameDaRota('/inicio', sessao.perfil) : 'Início (Operacional)';
  return (
    <section>
      <h1>{titulo}</h1>
      <p>Em construção</p>
    </section>
  );
}
