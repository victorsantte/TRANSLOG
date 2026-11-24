import type { ReactNode } from 'react';
import { ChipEstado } from './ChipEstado';
import { Icone, type NomeIcone } from './icones';
import estilos from './Pecas.module.css';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1318
export function Abas({ abas, ativa }: { abas: string[]; ativa: string }) {
  return (
    <div role="tablist" className={estilos.abas}>
      {abas.map((aba) => (
        <button
          key={aba}
          type="button"
          role="tab"
          data-acao={`aba-${aba}`}
          aria-selected={aba === ativa}
          className={aba === ativa ? estilos.abaAtiva : estilos.aba}
        >
          {aba}
        </button>
      ))}
    </div>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-3003
export function Avatar({
  iniciais,
  tom,
  tamanho = 'M',
}: {
  iniciais: string;
  tom: 'Concreto' | 'Aço' | 'Cobalto-claro';
  tamanho?: 'P' | 'M' | 'G';
}) {
  return (
    <span className={`${estilos.avatar} ${estilos[tom]} ${estilos[tamanho]}`}>{iniciais}</span>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2522
export function Card({
  titulo,
  descricao,
  mostrarDescricao = true,
  fundo,
  children,
}: {
  titulo: string;
  descricao?: string;
  mostrarDescricao?: boolean;
  fundo: 'Papel' | 'Concreto' | 'Aço' | 'Cobalto-claro';
  children?: ReactNode;
}) {
  return (
    <article className={`${estilos.card} ${estilos[fundo]}`}>
      <h3>{titulo}</h3>
      {mostrarDescricao && descricao ? <p>{descricao}</p> : null}
      {children}
    </article>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2535
export function CardKpi({
  rotulo,
  icone,
  valor,
  variacao,
  mostrarVariacao = false,
  tendencia,
}: {
  rotulo: string;
  icone: NomeIcone;
  valor: string;
  variacao?: string;
  mostrarVariacao?: boolean;
  tendencia?: 'Positiva' | 'Negativa';
}) {
  return (
    <article className={estilos.kpi}>
      <span className={estilos.rotulo}>
        <Icone nome={icone} /> {rotulo}
      </span>
      <strong className={estilos.valor}>{valor}</strong>
      {mostrarVariacao && variacao ? (
        <span className={tendencia === 'Negativa' ? estilos.negativa : estilos.positiva}>
          {variacao}
        </span>
      ) : null}
    </article>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-717
export function Contador({ numero, tom }: { numero: string; tom: 'Neutro' | 'Marca' | 'Crítico' }) {
  return <span className={`${estilos.contador} ${estilos[tom]}`}>{numero}</span>;
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=46-1988
export function EtiquetaCategoria({
  texto,
  fundo,
}: {
  texto: string;
  fundo: 'Concreto' | 'Concreto escuro' | 'Aço' | 'Cobalto-claro';
}) {
  const classe =
    fundo === 'Concreto escuro'
      ? estilos['Concreto-escuro']
      : estilos[fundo === 'Concreto' ? 'Concreto' : fundo];
  return <span className={`${estilos.etiqueta} ${classe}`}>{texto}</span>;
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-3050
export function FaixaAlerta({
  titulo,
  mostrarTitulo = true,
  mensagem,
  nivel,
}: {
  titulo?: string;
  mostrarTitulo?: boolean;
  mensagem: string;
  nivel: 'Info' | 'Atenção' | 'Crítico';
}) {
  return (
    <p className={`${estilos.faixa} ${estilos[nivel]}`} role="status">
      {mostrarTitulo && titulo ? <strong>{titulo}</strong> : null} {mensagem}
    </p>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-3022
export function ItemChecklist({
  titulo,
  detalhe,
  mostrarDetalhe = false,
  nivel,
}: {
  titulo: string;
  detalhe?: string;
  mostrarDetalhe?: boolean;
  nivel: 'OK' | 'Aviso' | 'Bloqueante';
}) {
  return (
    <div className={estilos.linha}>
      <ChipEstado dominio="Checklist fiscal" estado={nivel} />
      <div>
        <strong>{titulo}</strong>
        {mostrarDetalhe && detalhe ? <p>{detalhe}</p> : null}
      </div>
    </div>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2976
export function ItemLinhaTempo({
  mostrarConector = true,
  data,
  titulo,
  descricao,
  estado,
}: {
  mostrarConector?: boolean;
  data: string;
  titulo: string;
  descricao: string;
  estado: 'Concluído' | 'Atual' | 'Pendente';
}) {
  const marco = {
    Concluído: estilos.marcoConcluido,
    Atual: estilos.marcoAtual,
    Pendente: estilos.marcoPendente,
  } satisfies Record<typeof estado, string>;
  return (
    <div className={estilos.tempo}>
      <div className={estilos.trilho}>
        <span className={`${estilos.marco} ${marco[estado]}`}>{estado}</span>
        {mostrarConector ? <span className={estilos.conector} data-testid="conector" /> : null}
      </div>
      <div>
        <span className={estilos.rotulo}>{data}</span>
        <strong>{titulo}</strong>
        <p>{descricao}</p>
      </div>
    </div>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2945
export function ItemNotificacao({
  titulo,
  descricao,
  horario,
  mostrarHorario = true,
  tipo,
}: {
  titulo: string;
  descricao: string;
  horario?: string;
  mostrarHorario?: boolean;
  tipo: 'Info' | 'Alerta' | 'Crítico';
}) {
  return (
    <article className={estilos.card}>
      <ChipEstado dominio="Notificação" estado={tipo} />
      <strong>{titulo}</strong>
      <p>{descricao}</p>
      {mostrarHorario && horario ? <span className={estilos.rotulo}>{horario}</span> : null}
    </article>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2879
export function ItemLista({
  rotulo,
  estado = 'Padrão',
}: {
  rotulo: string;
  estado?: 'Padrão' | 'Selecionado' | 'Desabilitado';
}) {
  return (
    <div
      className={estado === 'Selecionado' ? estilos.selecionado : estilos.item}
      aria-disabled={estado === 'Desabilitado'}
    >
      {rotulo}
    </div>
  );
}
