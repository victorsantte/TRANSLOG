import { useEffect, useState } from 'react';
import { Link, Outlet, useLocation } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { useAuth } from '../auth/contexto';
import { api } from '../api/cliente';
import { Busca } from '../componentes/Campos';
import { BarraLateral, GrupoMenu } from '../componentes/Navegacao';
import estilosMenu from '../componentes/Navegacao.module.css';
import { Avatar, Contador } from '../componentes/Pecas';
import { Icone } from '../componentes/icones';
import { registrarNavegacao } from '../diagnostico/eventos';
import { itensDoPerfil } from '../permissoes/menus';
import { AvisoSessao } from '../sessao/AvisoSessao';
import estilos from './Casca.module.css';

function iniciaisDe(nome: string): string {
  const partes = nome.split(' ').filter(Boolean);
  const letras = partes.slice(0, 2).map((parte) => parte[0].toUpperCase());
  return letras.join('') || 'TL';
}

export function Casca() {
  const { sessao, sair } = useAuth();
  const local = useLocation();
  const [contaAberta, setContaAberta] = useState(false);
  const itens = sessao ? itensDoPerfil(sessao.perfil) : [];
  const grupos = [...new Set(itens.map((item) => item.grupo))];
  const naoLidas = useQuery({
    queryKey: ['notificacoes', 'nao-lidas'],
    enabled: Boolean(sessao),
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/notificacoes/nao-lidas');
      if (!response.ok) return 0;
      return data?.naoLidas ?? 0;
    },
  });

  useEffect(() => {
    registrarNavegacao('', `${local.pathname}${local.search}`);
  }, [local.pathname, local.search]);

  return (
    <div
      className={
        sessao?.perfil === 'Motorista' ? `${estilos.casca} ${estilos.motorista}` : estilos.casca
      }
    >
      {sessao ? (
        <BarraLateral>
          {grupos.map((grupo) => (
            <GrupoMenu key={grupo} grupo={grupo}>
              {itens
                .filter((item) => item.grupo === grupo)
                .map((item) => (
                  <Link
                    key={item.id}
                    to={item.rota}
                    data-acao={`menu.${item.id}`}
                    className={local.pathname === item.rota ? estilosMenu.ativo : estilosMenu.item}
                  >
                    <Icone nome="documento" />
                    <span>{item.rotulo}</span>
                  </Link>
                ))}
            </GrupoMenu>
          ))}
        </BarraLateral>
      ) : null}
      <div className={estilos.coluna}>
        {sessao ? (
          <header className={estilosMenu.superior}>
            <Busca rotulo="Busca" placeholder="Buscar" />
            <span className={estilos.sino} aria-label="Notificações não lidas">
              <Icone nome="alerta" />
              <Contador numero={String(naoLidas.data ?? 0)} tom="Marca" />
            </span>
            <div className={estilos.conta}>
              <button
                type="button"
                data-acao="sessao.menu"
                aria-expanded={contaAberta}
                aria-label="Conta"
                onClick={() => setContaAberta((aberto) => !aberto)}
              >
                <Avatar iniciais={iniciaisDe(sessao.nome)} tom="Cobalto-claro" tamanho="M" />
              </button>
              {contaAberta ? (
                <div className={estilos.menu}>
                  <button
                    type="button"
                    data-acao="sessao.minha-conta"
                    disabled
                    title="A tela Minha conta não entra na F3."
                  >
                    Minha conta
                  </button>
                  <button type="button" data-acao="sessao.sair" onClick={sair}>
                    Sair
                  </button>
                </div>
              ) : null}
            </div>
          </header>
        ) : null}
        {sessao ? <AvisoSessao token={sessao.token} onRelogar={sair} /> : null}
        <div className={estilos.miolo}>
          <Outlet />
        </div>
      </div>
    </div>
  );
}
