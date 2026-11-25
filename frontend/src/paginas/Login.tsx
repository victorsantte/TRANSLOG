import { useState, type SubmitEvent } from 'react';
import { Navigate, useNavigate } from 'react-router';
import { Botao } from '../componentes/Botao';
import { FaixaAlerta } from '../componentes/Pecas';
import { Icone } from '../componentes/icones';
import { useAuth } from '../auth/contexto';
import { ehErroApi } from '../auth/pode';
import { ROTA_INICIAL } from '../permissoes/menus';
import estilos from './Login.module.css';

const MENSAGEM_CREDENCIAL = 'E-mail ou senha incorretos';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=35-1523
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=35-1581
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=91-1808
export function Login() {
  const { sessao, entrar } = useAuth();
  const navegar = useNavigate();
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState('');

  if (sessao) return <Navigate to={ROTA_INICIAL[sessao.perfil]} replace />;

  async function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault();
    setErro('');
    try {
      await entrar(email, senha);
    } catch (falha) {
      if (ehErroApi(falha) && falha.status === 401) {
        setErro(MENSAGEM_CREDENCIAL);
        return;
      }
      setErro('Não foi possível entrar');
    }
  }

  return (
    <main className={estilos.pagina}>
      <section className={estilos.painel}>
        <p className={estilos.marca}>
          <Icone nome="caminhao" /> TRANSLOG
        </p>
        <div>
          <h1>Sua operação logística, sem enrolação</h1>
          <p>Pedidos, viagens, frota e prazos de entrega em um só lugar.</p>
        </div>
      </section>
      <section className={estilos.lado}>
        <form className={estilos.cartao} onSubmit={(evento) => void aoEnviar(evento)}>
          <header>
            <h2>Entrar</h2>
            <p>Acesse com seu e-mail corporativo.</p>
          </header>
          {erro === MENSAGEM_CREDENCIAL ? (
            <FaixaAlerta nivel="Crítico" mostrarTitulo={false} mensagem={erro} />
          ) : erro ? (
            <p className={estilos.falha} role="alert">
              {erro}
            </p>
          ) : null}
          <label>
            E-mail
            <input
              type="email"
              value={email}
              placeholder="nome@empresa.com.br"
              autoComplete="username"
              onChange={(evento) => setEmail(evento.target.value)}
            />
          </label>
          <label>
            Senha
            <input
              type="password"
              value={senha}
              placeholder="Digite sua senha"
              autoComplete="current-password"
              onChange={(evento) => setSenha(evento.target.value)}
            />
          </label>
          <Botao acao="login.entrar" type="submit">
            Entrar
          </Botao>
          <Botao
            acao="login.esqueci"
            tipo="Fantasma"
            onClick={() => void navegar('/recuperar-senha')}
          >
            Esqueci minha senha
          </Botao>
        </form>
      </section>
    </main>
  );
}
