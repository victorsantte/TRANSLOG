import { useState, type SubmitEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { api, normalizarErro } from '../api/cliente';
import { Botao } from '../componentes/Botao';
import { FaixaAlerta } from '../componentes/Pecas';
import estilos from './Login.module.css';

const AJUDA = 'A senha tem de 8 a 72 caracteres.';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=35-1640
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=35-1679
export function RecuperarSenha() {
  const navegar = useNavigate();
  const [email, setEmail] = useState('');
  const [erro, setErro] = useState('');

  async function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault();
    setErro('');
    const { response } = await api.POST('/api/v1/auth/senha/solicitar-redefinicao', {
      body: { email },
    });
    if (response.status === 202) {
      void navegar('/recuperar-senha/confirmar', { state: { email } });
      return;
    }
    setErro(await mensagem(response, 'Não foi possível enviar o código.'));
  }

  return (
    <main className={estilos.pagina}>
      <section className={estilos.lado}>
        <form className={estilos.cartao} onSubmit={(evento) => void aoEnviar(evento)}>
          <header>
            <h2>Recuperar senha</h2>
            <p>
              Informe o e-mail corporativo. O código segue só para o log do servidor nesta versão.
            </p>
          </header>
          {erro ? <FaixaAlerta nivel="Crítico" mostrarTitulo={false} mensagem={erro} /> : null}
          <label>
            E-mail
            <input
              type="email"
              value={email}
              required
              onChange={(evento) => setEmail(evento.target.value)}
            />
          </label>
          <Botao acao="senha.solicitar" type="submit">
            Enviar código
          </Botao>
          <Link to="/login" data-acao="senha.voltar">
            Voltar ao login
          </Link>
        </form>
      </section>
    </main>
  );
}

export function ConfirmarSenha() {
  const navegar = useNavigate();
  const [email, setEmail] = useState('');
  const [codigo, setCodigo] = useState('');
  const [novaSenha, setNovaSenha] = useState('');
  const [erro, setErro] = useState('');

  async function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault();
    setErro('');
    const { response } = await api.POST('/api/v1/auth/senha/redefinir', {
      body: { email, codigo, novaSenha },
    });
    if (response.ok) {
      void navegar('/login');
      return;
    }
    setErro(await mensagem(response, 'Não foi possível redefinir a senha.'));
  }

  return (
    <main className={estilos.pagina}>
      <section className={estilos.lado}>
        <form className={estilos.cartao} onSubmit={(evento) => void aoEnviar(evento)}>
          <header>
            <h2>Nova senha</h2>
            <p>{AJUDA}</p>
          </header>
          {erro ? <FaixaAlerta nivel="Crítico" mostrarTitulo={false} mensagem={erro} /> : null}
          <label>
            E-mail
            <input
              type="email"
              value={email}
              required
              onChange={(evento) => setEmail(evento.target.value)}
            />
          </label>
          <label>
            Código
            <input value={codigo} required onChange={(evento) => setCodigo(evento.target.value)} />
          </label>
          <label>
            Nova senha
            <input
              type="password"
              value={novaSenha}
              required
              minLength={8}
              maxLength={72}
              onChange={(evento) => setNovaSenha(evento.target.value)}
            />
          </label>
          <Botao acao="senha.redefinir" type="submit">
            Redefinir
          </Botao>
        </form>
      </section>
    </main>
  );
}

async function mensagem(response: Response, fallback: string): Promise<string> {
  try {
    return (await normalizarErro(response)).message || fallback;
  } catch {
    return fallback;
  }
}
