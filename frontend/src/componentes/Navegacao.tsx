import type { ReactNode } from 'react';
import { Busca } from './Campos';
import { Avatar, Contador } from './Pecas';
import { Icone, type NomeIcone } from './icones';
import estilos from './Navegacao.module.css';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-416
export function GrupoMenu({ grupo, children }: { grupo: string; children: ReactNode }) {
  return (
    <section className={estilos.grupo}>
      <h2>{grupo}</h2>
      <div>{children}</div>
    </section>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-397
export function ItemMenu({
  icone,
  rotulo,
  contador,
  mostrarContador = false,
  estado = 'Padrão',
}: {
  icone: NomeIcone;
  rotulo: string;
  contador?: string;
  mostrarContador?: boolean;
  estado?: 'Padrão' | 'Ativo';
}) {
  return (
    <a
      className={estado === 'Ativo' ? estilos.ativo : estilos.item}
      href={`#${rotulo}`}
      data-acao={`menu.${rotulo}`}
    >
      <Icone nome={icone} />
      <span>{rotulo}</span>
      {mostrarContador && contador ? <Contador numero={contador} tom="Marca" /> : null}
    </a>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-522
export function Migalhas({ niveis }: { niveis: string[] }) {
  return (
    <nav aria-label="Migalhas" className={estilos.migalhas}>
      {niveis.map((nivel, indice) => (
        <span key={nivel}>
          {indice > 0 ? ' / ' : ''}
          {nivel}
        </span>
      ))}
    </nav>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1392
export function BarraLateral({ children }: { children: ReactNode }) {
  return (
    <aside className={estilos.barra}>
      <div className={estilos.marca}>
        <Icone nome="caminhao" /> TRANSLOG
      </div>
      {children}
    </aside>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1560
export function BarraSuperior({
  busca,
  contador,
  mostrarContador = false,
  iniciais,
}: {
  busca: string;
  contador: string;
  mostrarContador?: boolean;
  iniciais: string;
}) {
  return (
    <header className={estilos.superior}>
      <Busca rotulo="Busca" placeholder={busca} estado="Padrão" />
      {mostrarContador ? <Contador numero={contador} tom="Marca" /> : null}
      <Avatar iniciais={iniciais} tom="Cobalto-claro" tamanho="M" />
    </header>
  );
}
