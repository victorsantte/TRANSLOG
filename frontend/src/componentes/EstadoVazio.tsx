import { Icone, type NomeIcone } from './icones';
import estilos from './EstadoVazio.module.css';

// divergência: sem fonte no Figma, ver DIVERGENCIAS_FIGMA.md
export function EstadoVazio({
  icone,
  titulo,
  descricao,
}: {
  icone: NomeIcone;
  titulo: string;
  descricao: string;
}) {
  if (titulo.trim() === '') {
    throw new Error('Estado vazio exige título');
  }
  return (
    <div className={estilos.vazio} role="status">
      <Icone nome={icone} />
      <h3>{titulo}</h3>
      <p>{descricao}</p>
    </div>
  );
}
