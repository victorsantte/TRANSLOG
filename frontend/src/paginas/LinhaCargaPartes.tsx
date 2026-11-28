import { Icone } from '../componentes/icones';
import { itensDaLinhaCarga, type ItemDaLinhaCarga } from './regrasEspelho';
import estilos from './LinhaCargaPartes.module.css';

function iconeDo(item: ItemDaLinhaCarga) {
  return item.tipo === 'desconhecida' ? 'alerta' : 'pacote';
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-5270
export function LinhaCargaPartes({ frases }: { frases: readonly string[] }) {
  const itens = itensDaLinhaCarga(frases);
  return (
    <div className={estilos.linha}>
      {itens.length === 0 ? (
        <p className={estilos.conferida}>
          <span className={estilos.icone}>
            <Icone nome="check" />
          </span>
          Carga e partes do pedido conferidas
        </p>
      ) : (
        <ul className={estilos.lista} aria-label="Carga e partes do pedido">
          {itens.map((item) => (
            <li key={item.texto} className={estilos.item} data-tipo={item.tipo}>
              <span className={estilos.icone} data-icone={iconeDo(item)}>
                <Icone nome={iconeDo(item)} />
              </span>
              <span>{item.texto}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
