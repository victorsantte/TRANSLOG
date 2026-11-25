import { useState, type SubmitEvent } from 'react';
import { Navigate } from 'react-router';
import { Botao } from '../componentes/Botao';
import { useAuth } from '../auth/contexto';
import { ehErroApi } from '../auth/pode';
import { ROTA_INICIAL } from '../permissoes/menus';
import estilos from './Login.module.css';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=35-1523
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=35-1581
export function Login() {
  const { sessao, entrar } = useAuth();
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
      setErro(ehErroApi(falha) ? falha.message : 'Não foi possível entrar');
    }
  }

  return (
    <main className={estilos.pagina}>
      <form className={estilos.cartao} onSubmit={(evento) => void aoEnviar(evento)}>
        <h1>TRANSLOG</h1>
        <label>
          E-mail
          <input
            type="email"
            value={email}
            autoComplete="username"
            onChange={(evento) => setEmail(evento.target.value)}
          />
        </label>
        <label>
          Senha
          <input
            type="password"
            value={senha}
            autoComplete="current-password"
            onChange={(evento) => setSenha(evento.target.value)}
          />
        </label>
        {erro ? <p role="alert">{erro}</p> : null}
        <Botao acao="login.entrar" type="submit">
          Entrar
        </Botao>
      </form>
    </main>
  );
}
