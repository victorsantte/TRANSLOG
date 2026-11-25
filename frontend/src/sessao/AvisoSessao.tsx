import { useEffect, useState } from 'react';
import { lerToken } from '../api/sessao';
import { sessaoPertoDeAcabar, sessaoVencida } from './expiracao';
import estilos from './AvisoSessao.module.css';

export function AvisoSessao({ token, onRelogar }: { token: string; onRelogar: () => void }) {
  const [lido, setLido] = useState(token);
  const [agora, setAgora] = useState(() => Date.now());

  useEffect(() => {
    const id = window.setInterval(() => {
      setLido(lerToken() ?? token);
      setAgora(Date.now());
    }, 15_000);
    return () => window.clearInterval(id);
  }, [token]);

  useEffect(() => {
    if (sessaoVencida(lido, agora)) onRelogar();
  }, [agora, lido, onRelogar]);

  if (!sessaoPertoDeAcabar(lido, agora)) return null;

  return (
    <p className={estilos.aviso} role="status">
      Sua sessão acaba em breve. Entre de novo para continuar. Não há renovação automática.
      <button type="button" data-acao="sessao.relogin" onClick={onRelogar}>
        Entrar de novo
      </button>
    </p>
  );
}
