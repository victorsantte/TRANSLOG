import { useState, type SubmitEvent } from 'react';
import { useQuery } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { Botao } from '../componentes/Botao';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { TelaErro } from './Erro';
import estilos from './Login.module.css';

const AJUDA = 'A senha tem de 8 a 72 caracteres.';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=37-2651
export function MinhaConta() {
  const consulta = useQuery({
    queryKey: ['me'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/me');
      if (!response.ok || !data?.usuario) throw new Error('me');
      return data.usuario;
    },
  });
  const [email, setEmail] = useState('');
  const [telefone, setTelefone] = useState('');
  const [senhaAtual, setSenhaAtual] = useState('');
  const [novaSenha, setNovaSenha] = useState('');
  const [aviso, setAviso] = useState('');
  const [erro, setErro] = useState('');

  if (consulta.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Abrindo a sua conta." />;
  }
  if (consulta.isError) return <TelaErro mensagem="Não foi possível abrir a conta." />;

  const usuario = consulta.data;

  async function salvarContato(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault();
    setErro('');
    setAviso('');
    const { response } = await api.PUT('/api/v1/me/contato', {
      body: { email: email || usuario.email || '', telefone: telefone || usuario.telefone || '' },
    });
    if (!response.ok) {
      setErro(await texto(response, 'Não foi possível salvar o contato.'));
      return;
    }
    setAviso('Contato atualizado.');
  }

  async function salvarSenha(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault();
    setErro('');
    setAviso('');
    const { response } = await api.PUT('/api/v1/me/senha', { body: { senhaAtual, novaSenha } });
    if (!response.ok) {
      setErro(await texto(response, 'Não foi possível alterar a senha.'));
      return;
    }
    setAviso('Senha alterada.');
    setSenhaAtual('');
    setNovaSenha('');
  }

  return (
    <section className={estilos.cartao}>
      <h1>Minha conta</h1>
      <p>Nome: {usuario.nome}</p>
      <p>Perfil: {usuario.perfil?.nome}</p>
      {erro ? <FaixaAlerta nivel="Crítico" mostrarTitulo={false} mensagem={erro} /> : null}
      {aviso ? <p role="status">{aviso}</p> : null}
      <form onSubmit={(evento) => void salvarContato(evento)}>
        <label>
          E-mail
          <input
            type="email"
            defaultValue={usuario.email ?? ''}
            onChange={(evento) => setEmail(evento.target.value)}
          />
        </label>
        <label>
          Telefone
          <input
            defaultValue={usuario.telefone ?? ''}
            onChange={(evento) => setTelefone(evento.target.value)}
          />
        </label>
        <Botao acao="conta.contato" type="submit">
          Salvar contato
        </Botao>
      </form>
      <form onSubmit={(evento) => void salvarSenha(evento)}>
        <p>{AJUDA}</p>
        <label>
          Senha atual
          <input
            type="password"
            value={senhaAtual}
            onChange={(evento) => setSenhaAtual(evento.target.value)}
          />
        </label>
        <label>
          Nova senha
          <input
            type="password"
            value={novaSenha}
            minLength={8}
            maxLength={72}
            onChange={(evento) => setNovaSenha(evento.target.value)}
          />
        </label>
        <Botao acao="conta.senha" type="submit">
          Alterar senha
        </Botao>
      </form>
    </section>
  );
}

async function texto(response: Response, fallback: string): Promise<string> {
  try {
    return (await normalizarErro(response)).message || fallback;
  } catch {
    return fallback;
  }
}
