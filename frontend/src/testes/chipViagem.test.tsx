import { render } from '@testing-library/react';
import { ChipEstado } from '../componentes/ChipEstado';
import estilos from '../componentes/ChipEstado.module.css';
import { rotuloStatus, type StatusViagem } from '../paginas/statusViagem';

const QUATRO: {
  codigo: StatusViagem;
  rotulo: string;
  tom: keyof typeof estilos;
  variavel: string;
}[] = [
  { codigo: 'PLANEJADA', rotulo: 'Planejada', tom: 'aco', variavel: '--estado-marca-chip' },
  { codigo: 'EM_ROTA', rotulo: 'Em rota', tom: 'info', variavel: '--estado-info-chip' },
  { codigo: 'CONCLUIDA', rotulo: 'Concluída', tom: 'sucesso', variavel: '--estado-sucesso-chip' },
  { codigo: 'CANCELADA', rotulo: 'Cancelada', tom: 'neutro', variavel: '--estado-neutro-chip' },
];

test('chip de viagem cobre rótulo e cor dos quatro estados', () => {
  for (const item of QUATRO) {
    expect(rotuloStatus(item.codigo)).toBe(item.rotulo);
    const { unmount, container } = render(<ChipEstado dominio="Viagem" estado={item.rotulo} />);
    const chip = container.firstElementChild as HTMLElement;
    expect(chip.textContent).toBe(item.rotulo);
    expect(chip.className).toContain(estilos[item.tom]);
    const sonda = document.createElement('div');
    sonda.style.backgroundColor = `var(${item.variavel})`;
    document.body.append(sonda);
    expect(getComputedStyle(chip).backgroundColor).toBe(getComputedStyle(sonda).backgroundColor);
    sonda.remove();
    unmount();
  }
});
