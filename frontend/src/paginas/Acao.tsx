import { useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import './operacoes.css';
export function Acao({
  titulo,
  children,
  salvar,
  botao = 'Salvar',
  confirmar,
}: {
  titulo: string;
  children?: ReactNode;
  salvar: (dados: FormData) => Promise<unknown>;
  botao?: string;
  confirmar?: string;
}) {
  const cache = useQueryClient();
  const [erro, E] = useState('');
  const [ocupado, B] = useState(false);
  const [ok, O] = useState(false);
  return (
    <details className="tl-acao">
      <summary>
        {titulo}
        {ok ? ' ✓' : ''}
      </summary>
      <form
        onChange={() => O(false)}
        onSubmit={async (e) => {
          e.preventDefault();
          const form = e.currentTarget;
          if (ocupado || (confirmar && !window.confirm(confirmar))) return;
          E('');
          B(true);
          O(false);
          try {
            await salvar(new FormData(form));
            O(true);
            form.reset();
            await cache.invalidateQueries();
          } catch (err) {
            E(err instanceof Error ? err.message : 'Não foi possível salvar.');
          } finally {
            B(false);
          }
        }}
      >
        {children}
        <button disabled={ocupado}>{ocupado ? 'Salvando…' : botao}</button>
      </form>
      {erro && <p role="alert">{erro}</p>}
      {ok && <p role="status">Operação concluída.</p>}
    </details>
  );
}
export function Campo({
  nome,
  label,
  tipo = 'text',
  valor,
  opcoes,
  opcional = false,
}: {
  nome: string;
  label: string;
  tipo?: string;
  valor?: number | string;
  opcoes?: Array<[string | number, string]>;
  opcional?: boolean;
}) {
  return (
    <label>
      {label}
      {opcoes ? (
        <select name={nome} required={!opcional} defaultValue={valor ?? ''}>
          <option value="">Selecione</option>
          {opcoes.map(([k, v]) => (
            <option key={k} value={k}>
              {v}
            </option>
          ))}
        </select>
      ) : (
        <input
          type={tipo}
          name={nome}
          required={!opcional}
          defaultValue={valor}
          min={tipo === 'number' ? 0 : undefined}
          step={tipo === 'number' ? 'any' : undefined}
        />
      )}
    </label>
  );
}
