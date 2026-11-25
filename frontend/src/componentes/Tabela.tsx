import { BotaoIcone } from './Botao';
import { Icone, type NomeIcone } from './icones';
import estilos from './Tabela.module.css';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1302
export function BotaoAcao({ acao }: { acao: 'Ver' | 'Editar' | 'Excluir' }) {
  const icone: Record<typeof acao, NomeIcone> = {
    Ver: 'olho',
    Editar: 'lapis',
    Excluir: 'lixeira',
  };
  return (
    <BotaoIcone acao={`tabela-${acao}`} tipo="Secundário" rotulo={acao}>
      <Icone nome={icone[acao]} />
    </BotaoIcone>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1285
export function BotaoPagina({
  tipo,
  estado = 'Padrão',
  numero,
  onClick,
}: {
  tipo: 'Número' | 'Anterior' | 'Próxima';
  estado?: 'Padrão' | 'Ativa' | 'Desabilitada';
  numero?: string;
  onClick?: () => void;
}) {
  const rotulo = tipo === 'Número' ? (numero ?? '') : tipo;
  return (
    <button
      type="button"
      data-acao={tipo === 'Número' ? `pagina-${numero ?? 'numero'}` : `pagina-${tipo}`}
      className={estado === 'Ativa' ? estilos.ativa : estilos.pagina}
      disabled={estado === 'Desabilitada'}
      aria-current={estado === 'Ativa' ? 'page' : undefined}
      onClick={onClick}
    >
      {rotulo}
    </button>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1970
export function EstadoTabela({
  estado,
  titulo,
  mensagem,
}: {
  estado: 'Vazio' | 'Carregando';
  titulo: string;
  mensagem: string;
}) {
  return (
    <div className={estilos.estado} role="status">
      <strong>{titulo}</strong>
      <p>{mensagem}</p>
      {estado === 'Carregando' ? <span className={estilos.skeleton} /> : null}
    </div>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-1882
export function LinhaTabela({
  codigo,
  cliente,
  valor,
  estado = 'Padrão',
}: {
  codigo: string;
  cliente: string;
  valor: string;
  estado?: 'Padrão' | 'Selecionada' | 'Com ações';
}) {
  return (
    <tr className={estado === 'Selecionada' ? estilos.selecionada : undefined}>
      <td>{codigo}</td>
      <td>{cliente}</td>
      <td>{valor}</td>
      {estado === 'Com ações' ? (
        <td>
          <BotaoAcao acao="Ver" />
        </td>
      ) : null}
    </tr>
  );
}

export function Paginacao({
  pagina,
  total,
  onIr,
}: {
  pagina: number;
  total: number;
  onIr?: (pagina: number) => void;
}) {
  return (
    <nav aria-label="Paginação" className={estilos.paginacao}>
      <BotaoPagina
        tipo="Anterior"
        estado={pagina <= 1 ? 'Desabilitada' : 'Padrão'}
        onClick={onIr ? () => onIr(pagina - 1) : undefined}
      />
      <BotaoPagina tipo="Número" numero={String(pagina)} estado="Ativa" />
      <BotaoPagina
        tipo="Próxima"
        estado={pagina >= total ? 'Desabilitada' : 'Padrão'}
        onClick={onIr ? () => onIr(pagina + 1) : undefined}
      />
    </nav>
  );
}
