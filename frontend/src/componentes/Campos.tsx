import type { ReactNode } from 'react';
import estilos from './Campos.module.css';

type Estado = 'Padrão' | 'Foco' | 'Erro' | 'Desabilitado';

function Casca({
  rotulo,
  ajuda,
  estado,
  children,
}: {
  rotulo: string;
  ajuda?: string;
  estado: Estado;
  children: ReactNode;
}) {
  return (
    <label className={`${estilos.casca} ${estilos[estado]}`}>
      <span className={estilos.rotulo}>{rotulo}</span>
      {children}
      {ajuda ? <span className={estilos.ajuda}>{ajuda}</span> : null}
    </label>
  );
}

const comum = (estado: Estado) => ({
  disabled: estado === 'Desabilitado',
  'aria-invalid': estado === 'Erro' || undefined,
});

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2277
export function CampoTexto({
  rotulo,
  placeholder,
  ajuda,
  estado = 'Padrão',
  valor,
  aoMudar,
}: {
  rotulo: string;
  placeholder?: string;
  ajuda?: string;
  estado?: Estado;
  valor?: string;
  aoMudar?: (valor: string) => void;
}) {
  return (
    <Casca rotulo={rotulo} ajuda={ajuda} estado={estado}>
      <input
        className={estilos.controle}
        placeholder={placeholder}
        {...(valor !== undefined ? { value: valor } : {})}
        onChange={aoMudar ? (evento) => aoMudar(evento.target.value) : undefined}
        {...comum(estado)}
      />
    </Casca>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2381
export function Busca(props: {
  rotulo: string;
  placeholder?: string;
  ajuda?: string;
  estado?: Estado;
  valor?: string;
  aoMudar?: (valor: string) => void;
}) {
  return <CampoTexto {...props} />;
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2425
export function CampoData(props: {
  rotulo: string;
  placeholder?: string;
  ajuda?: string;
  estado?: Estado;
}) {
  return <CampoTexto {...props} />;
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2341
export function Selecao({
  rotulo,
  placeholder,
  ajuda,
  estado = 'Padrão',
  opcoes,
}: {
  rotulo: string;
  placeholder?: string;
  ajuda?: string;
  estado?: Estado;
  opcoes: string[];
}) {
  return (
    <Casca rotulo={rotulo} ajuda={ajuda} estado={estado}>
      <select className={estilos.controle} {...comum(estado)}>
        <option value="">{placeholder}</option>
        {opcoes.map((opcao) => (
          <option key={opcao}>{opcao}</option>
        ))}
      </select>
    </Casca>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2309
export function AreaTexto({
  rotulo,
  placeholder,
  ajuda,
  estado = 'Padrão',
}: {
  rotulo: string;
  placeholder?: string;
  ajuda?: string;
  estado?: Estado;
}) {
  return (
    <Casca rotulo={rotulo} ajuda={ajuda} estado={estado}>
      <textarea className={estilos.area} placeholder={placeholder} {...comum(estado)} />
    </Casca>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2477
export function EnvioArquivo(props: {
  rotulo: string;
  placeholder?: string;
  ajuda?: string;
  estado?: Estado;
}) {
  return <CampoTexto {...props} />;
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2592
export function CaixaSelecao({
  rotulo,
  ajuda,
  estado = 'Padrão',
  marcado = false,
}: {
  rotulo: string;
  ajuda?: string;
  estado?: Estado;
  marcado?: boolean;
}) {
  return (
    <Casca rotulo={rotulo} ajuda={ajuda} estado={estado}>
      <input type="checkbox" defaultChecked={marcado} {...comum(estado)} />
    </Casca>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2660
export function Opcao(props: {
  rotulo: string;
  ajuda?: string;
  estado?: Estado;
  marcado?: boolean;
}) {
  return (
    <Casca rotulo={props.rotulo} ajuda={props.ajuda} estado={props.estado ?? 'Padrão'}>
      <input type="radio" defaultChecked={props.marcado} {...comum(props.estado ?? 'Padrão')} />
    </Casca>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=4-2724
export function Interruptor({
  rotulo,
  ajuda,
  estado = 'Padrão',
  ligado = false,
}: {
  rotulo: string;
  ajuda?: string;
  estado?: Estado;
  ligado?: boolean;
}) {
  return (
    <Casca rotulo={rotulo} ajuda={ajuda} estado={estado}>
      <input type="checkbox" role="switch" defaultChecked={ligado} {...comum(estado)} />
    </Casca>
  );
}
