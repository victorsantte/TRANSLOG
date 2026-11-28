import { isRouteErrorResponse, useRouteError } from 'react-router';

export function TelaErro({
  mensagem = 'Algo deu errado',
  classeBotao,
}: {
  mensagem?: string;
  classeBotao?: string;
}) {
  return (
    <section role="alert">
      <h1>Erro</h1>
      <p>{mensagem}</p>
      <button
        type="button"
        className={classeBotao}
        data-acao="erro.tentar"
        onClick={() => window.location.reload()}
      >
        Tentar de novo
      </button>
    </section>
  );
}

export function ErroDaRota() {
  const erro = useRouteError();
  const mensagem = isRouteErrorResponse(erro)
    ? erro.statusText
    : erro instanceof Error
      ? erro.message
      : 'Algo deu errado';
  return <TelaErro mensagem={mensagem} />;
}
