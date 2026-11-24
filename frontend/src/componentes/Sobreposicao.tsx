import type { ReactNode } from 'react';
import { Botao } from './Botao';
import estilos from './Sobreposicao.module.css';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2811
export function DialogoConfirmacao({
  tipo,
  mostrarIcone = true,
  titulo,
  mensagem,
  children,
}: {
  tipo: 'Padrão' | 'Destrutiva';
  mostrarIcone?: boolean;
  titulo: string;
  mensagem: string;
  children?: ReactNode;
}) {
  return (
    <section className={estilos.dialogo} role="alertdialog" aria-label={titulo}>
      {mostrarIcone ? <span aria-hidden="true">!</span> : null}
      <h2>{titulo}</h2>
      <p>{mensagem}</p>
      <div>
        <Botao acao="dialogo-cancelar" tipo="Secundário">
          Cancelar
        </Botao>
        <Botao acao="dialogo-confirmar" tipo={tipo === 'Destrutiva' ? 'Perigo' : 'Primário'}>
          Confirmar
        </Botao>
      </div>
      {children}
    </section>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2842
export function Toast({
  tipo,
  mostrarFechar = true,
  mensagem,
}: {
  tipo: 'Sucesso' | 'Erro' | 'Aviso';
  mostrarFechar?: boolean;
  mensagem: string;
}) {
  return (
    <p className={`${estilos.toast} ${estilos[tipo]}`} role="status">
      {mensagem}
      {mostrarFechar ? (
        <Botao acao="toast-fechar" tipo="Fantasma">
          Fechar
        </Botao>
      ) : null}
    </p>
  );
}
