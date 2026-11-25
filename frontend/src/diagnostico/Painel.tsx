import { useState } from 'react';
import { useLocation } from 'react-router';
import { useAuth } from '../auth/contexto';
import { diagnosticoLigado, listarEventos, relatorio } from './eventos';
import { mascarar } from './mascara';
import estilos from './Painel.module.css';

const FIGMA: Record<string, string> = {
  '/login': 'https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=35-1523',
  '/sem-permissao': 'https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-7727',
  '/inicio': 'https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=36-3031',
};

export function PainelDiagnostico() {
  const [aberto, setAberto] = useState(false);
  const [nota, setNota] = useState('');
  const [marcado, setMarcado] = useState('');
  const { sessao } = useAuth();
  const local = useLocation();
  if (!diagnosticoLigado()) return null;

  const quadro = [
    `perfil: ${sessao?.perfil ?? 'sem sessão'}`,
    `rota: ${local.pathname}`,
    `figma: ${FIGMA[local.pathname] ?? 'n/a'}`,
    `build: ${import.meta.env.MODE}`,
    `viewport: ${window.innerWidth}x${window.innerHeight}`,
  ].join('\n');

  async function copiar() {
    const texto = relatorio(quadro);
    await navigator.clipboard.writeText(texto);
  }

  function marcar() {
    setMarcado(relatorio(`${quadro}\n\n${mascarar(nota)}`));
  }

  return (
    <aside className={estilos.canto}>
      <button type="button" data-acao="diagnostico.abrir" onClick={() => setAberto((v) => !v)}>
        Diagnóstico
      </button>
      {aberto ? (
        <div className={estilos.painel}>
          <pre>{quadro}</pre>
          <p>{listarEventos().length} eventos</p>
          <button type="button" data-acao="diagnostico.copiar" onClick={() => void copiar()}>
            Copiar relatório
          </button>
          <label>
            Descrição
            <textarea value={nota} onChange={(evento) => setNota(evento.target.value)} />
          </label>
          <button type="button" data-acao="diagnostico.marcar" onClick={marcar}>
            Marcar problema aqui
          </button>
          {marcado ? <pre>{marcado}</pre> : null}
        </div>
      ) : null}
    </aside>
  );
}
