import { LocalizacaoMotorista } from '../paginas/LocalizacaoMotorista';
import { useEffect, useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { useAuth } from '../auth/contexto';
import { api } from '../api/cliente';
import { BarraLateral, GrupoMenu } from '../componentes/Navegacao';
import estilosMenu from '../componentes/Navegacao.module.css';
import { Avatar, Contador } from '../componentes/Pecas';
import { Icone, type NomeIcone } from '../componentes/icones';
import { registrarNavegacao } from '../diagnostico/eventos';
import { itensDoPerfil } from '../permissoes/menus';
import { AvisoSessao } from '../sessao/AvisoSessao';
import estilos from './Casca.module.css';

const icones: Record<string, NomeIcone> = {
  dashboard: 'grade',
  pedidos: 'pacote',
  armazem: 'caixa',
  viagens: 'caminhao',
  sla: 'alerta',
  veiculos: 'chave',
  clientes: 'pessoas',
  custos: 'cifrao',
  lancamentos: 'cifrao',
  relatorios: 'grafico',
  auditoria: 'relogio',
};
function BuscaMenu({ itens }: { itens: ReturnType<typeof itensDoPerfil> }) {
  const [busca, setBusca] = useState('');
  const navegar = useNavigate();
  const termo = busca.trim().toLocaleLowerCase('pt-BR');
  const opcoes = itens.filter((i) => i.rotulo.toLocaleLowerCase('pt-BR').includes(termo));
  return (
    <form
      className={estilos.busca}
      role="search"
      onSubmit={(e) => {
        e.preventDefault();
        if (termo && opcoes[0]) {
          void navegar(opcoes[0].rota);
          setBusca('');
        }
      }}
      onBlur={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget)) setBusca('');
      }}
    >
      <input
        type="search"
        aria-label="Buscar no menu"
        placeholder="Buscar no menu"
        value={busca}
        onChange={(e) => setBusca(e.target.value)}
        onKeyDown={(e) => {
          if (e.key === 'Escape') setBusca('');
        }}
      />
      {termo && (
        <div>
          {opcoes.map((i) => (
            <Link key={i.id} to={i.rota} onClick={() => setBusca('')}>
              {i.rotulo}
            </Link>
          ))}
          {!opcoes.length && <p>Nenhum módulo encontrado</p>}
        </div>
      )}
    </form>
  );
}
function iniciaisDe(nome: string): string {
  const partes = nome.split(' ').filter(Boolean);
  const letras = partes.slice(0, 2).map((parte) => parte[0].toUpperCase());
  return letras.join('') || 'TL';
}

export function Casca() {
  const { sessao, sair } = useAuth();
  const local = useLocation();
  const navegar = useNavigate();
  const [contaAberta, setContaAberta] = useState(false);
  const itens = sessao ? itensDoPerfil(sessao.perfil) : [];
  const painel = local.pathname === '/dashboard';
  const [aberta, setAberta] = useState(false);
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
        sessao?.perfil === 'Motorista'
          ? `${estilos.casca} ${estilos.motorista}`
          : painel
            ? [estilos.casca, estilos.painel, aberta ? estilos.aberta : ''].join(' ')
            : estilos.casca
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
                    onClick={() => setAberta(false)}
                    to={item.rota}
                    data-acao={`menu.${item.id}`}
                    className={local.pathname === item.rota ? estilosMenu.ativo : estilosMenu.item}
                  >
                    <Icone nome={painel ? (icones[item.id] ?? 'documento') : 'documento'} />
                    <span>{item.rotulo}</span>
                  </Link>
                ))}
            </GrupoMenu>
          ))}
        </BarraLateral>
      ) : null}
      <div className={estilos.coluna}>
        {sessao ? (
          <header className={`${estilosMenu.superior} ${estilos.cabeca}`}>
            {painel && (
              <>
                <button
                  className={estilos.abrir}
                  aria-expanded={aberta}
                  onClick={() => setAberta(!aberta)}
                  type="button"
                >
                  Menu
                </button>
                <BuscaMenu itens={itens} />
              </>
            )}
            <button
              type="button"
              className={estilos.sino}
              data-acao="notificacoes.abrir"
              aria-label="Notificações não lidas"
              onClick={() => void navegar('/notificacoes')}
            >
              <Icone nome="alerta" />
              <Contador numero={String(naoLidas.data ?? 0)} tom="Marca" />
            </button>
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
                  {sessao.perfil === 'Motorista' ? (
                    <>
                      <button
                        type="button"
                        data-acao="sessao.minhas-viagens"
                        onClick={() => {
                          setContaAberta(false);
                          void navegar('/motorista/viagem');
                        }}
                      >
                        Minhas viagens
                      </button>
                      <button
                        type="button"
                        data-acao="sessao.meus-dados"
                        onClick={() => void navegar('/meus-dados')}
                      >
                        Meus dados
                      </button>
                    </>
                  ) : null}
                  <button
                    type="button"
                    className={estilos.minhaConta}
                    data-acao="sessao.minha-conta"
                    onClick={() => void navegar('/minha-conta')}
                  >
                    Minha conta
                  </button>
                  <button
                    type="button"
                    data-acao="sessao.sair"
                    onClick={() => {
                      sessionStorage.removeItem('translog.gps');
                      sair();
                    }}
                  >
                    Sair
                  </button>
                </div>
              ) : null}
            </div>
          </header>
        ) : null}
        {sessao ? <AvisoSessao token={sessao.token} onRelogar={sair} /> : null}
        <div className={estilos.miolo}>
          {sessao?.perfil === 'Motorista' && (
            <LocalizacaoMotorista naViagem={local.pathname === '/motorista/viagem'} />
          )}
          <Outlet />
        </div>
      </div>
    </div>
  );
}
