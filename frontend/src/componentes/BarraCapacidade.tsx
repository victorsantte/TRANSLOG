import { excessoDaBarra } from './excesso-da-barra';
import estilos from './BarraCapacidade.module.css';

type Estado = 'Verde' | 'Amarelo' | 'Vermelho';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2932
export function BarraCapacidade({
  rotulo,
  mostrarRotulo = true,
  estado,
  percentual,
}: {
  rotulo: string;
  mostrarRotulo?: boolean;
  estado: Estado;
  percentual: number;
}) {
  const largura = Math.min(100, Math.max(0, percentual));
  const excesso = excessoDaBarra(percentual);
  return (
    <div className={estilos.bloco}>
      {mostrarRotulo ? <span className={estilos.rotulo}>{rotulo}</span> : null}
      <div className={estilos.trilho} role="meter" aria-valuenow={percentual} aria-label={rotulo}>
        <span
          className={`${estilos.preenchimento} ${estilos[estado]}`}
          data-testid="preenchimento"
          style={{ width: `${largura}%` }}
        />
      </div>
      {excesso ? <span className={estilos.excesso}>{excesso}</span> : null}
    </div>
  );
}
