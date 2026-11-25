import { Link, Outlet, useLocation } from 'react-router';
import { useEffect } from 'react';
import { useAuth } from '../auth/contexto';
import { BarraLateral, GrupoMenu } from '../componentes/Navegacao';
import { registrarNavegacao } from '../diagnostico/eventos';
import { itensDoPerfil } from '../permissoes/menus';
import estilos from './Casca.module.css';

export function Casca() {
  const { sessao, sair } = useAuth();
  const local = useLocation();
  const itens = sessao ? itensDoPerfil(sessao.perfil) : [];
  const grupos = [...new Set(itens.map((item) => item.grupo))];

  useEffect(() => {
    registrarNavegacao('', `${local.pathname}${local.search}`);
  }, [local.pathname, local.search]);

  return (
    <div className={estilos.casca}>
      {sessao ? (
        <BarraLateral>
          {grupos.map((grupo) => (
            <GrupoMenu key={grupo} grupo={grupo}>
              {itens
                .filter((item) => item.grupo === grupo)
                .map((item) => (
                  <Link key={item.id} to={item.rota} data-acao={`menu.${item.id}`}>
                    {item.rotulo}
                    {item.acesso[sessao.perfil] === 'consulta' ? ' (consulta)' : ''}
                  </Link>
                ))}
            </GrupoMenu>
          ))}
          <button type="button" data-acao="sessao.sair" onClick={sair}>
            Sair
          </button>
        </BarraLateral>
      ) : null}
      <div className={estilos.miolo}>
        <Outlet />
      </div>
    </div>
  );
}
