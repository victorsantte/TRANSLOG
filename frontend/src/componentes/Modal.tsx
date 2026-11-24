import { useEffect, useRef, type ReactNode } from 'react';
import { Botao } from './Botao';
import { Icone } from './icones';
import estilos from './Modal.module.css';

type Tipo = 'Formulário' | 'Confirmação' | 'Bloqueio';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=57-5027
export function Modal({
  tipo,
  titulo,
  aberto,
  aoFechar,
  children,
  galeria = false,
}: {
  tipo: Tipo;
  titulo: string;
  aberto: boolean;
  aoFechar: () => void;
  children: ReactNode;
  galeria?: boolean;
}) {
  const painel = useRef<HTMLDivElement>(null);
  const anterior = useRef<HTMLElement | null>(null);

  useEffect(() => {
    if (!aberto || galeria) return;
    anterior.current =
      document.activeElement instanceof HTMLElement ? document.activeElement : null;
    painel.current?.focus();
    const aoTeclar = (evento: KeyboardEvent) => {
      if (evento.key === 'Escape') aoFechar();
    };
    document.addEventListener('keydown', aoTeclar);
    return () => {
      document.removeEventListener('keydown', aoTeclar);
      anterior.current?.focus();
    };
  }, [aberto, aoFechar, galeria]);

  if (!aberto) return null;

  const corpo = (
    <div
      ref={painel}
      role="dialog"
      aria-modal={galeria ? undefined : true}
      aria-label={titulo}
      tabIndex={-1}
      className={`${estilos.painel} ${tipo === 'Confirmação' ? estilos.estreito : ''}`}
    >
      <header className={estilos.cabeca}>
        <strong>{titulo}</strong>
        <BotaoIconeFechar aoFechar={aoFechar} />
      </header>
      <div className={estilos.miolo}>
        {tipo === 'Bloqueio' ? (
          <div className={estilos.alerta}>
            <Icone nome="alerta" />
            <div>{children}</div>
          </div>
        ) : (
          children
        )}
      </div>
      <footer className={estilos.rodape}>
        {tipo === 'Formulário' ? (
          <>
            <Botao acao="modal-fechar" tipo="Secundário" onClick={aoFechar}>
              Cancelar
            </Botao>
            <Botao acao="modal-confirmar">Criar usuário</Botao>
          </>
        ) : (
          <>
            <Botao acao="modal-fechar" tipo="Secundário" onClick={aoFechar}>
              Cancelar
            </Botao>
            <Botao acao="modal-perigo" tipo="Perigo" onClick={aoFechar}>
              {tipo === 'Bloqueio' ? 'Bloquear veículo' : 'Inativar mesmo'}
            </Botao>
          </>
        )}
      </footer>
    </div>
  );

  if (galeria) return corpo;
  return <div className={estilos.overlay}>{corpo}</div>;
}

function BotaoIconeFechar({ aoFechar }: { aoFechar: () => void }) {
  return (
    <button
      type="button"
      className={estilos.fechar}
      data-acao="modal-fechar"
      aria-label="Fechar"
      onClick={aoFechar}
    >
      <Icone nome="x" />
    </button>
  );
}
