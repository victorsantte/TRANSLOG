import { Link } from 'react-router';
import { useAuth } from '../auth/contexto';
import { ROTA_INICIAL } from '../permissoes/menus';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-7727
export function SemPermissao() {
  const { sessao } = useAuth();
  const destino = sessao ? ROTA_INICIAL[sessao.perfil] : '/login';
  return (
    <section>
      <h1>Sem permissão</h1>
      <p>Você não pode abrir esta tela.</p>
      <Link to={destino} data-acao="sem-permissao.voltar">
        Voltar
      </Link>
    </section>
  );
}
