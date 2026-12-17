import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { URL_API, normalizarErro } from '../api/cliente';
import { lerToken } from '../api/sessao';
import type { components } from '../api/schema';
import s from './Cadastro.module.css';
const rodados = [
  '01 · Truck',
  '02 · Toco',
  '03 · Cavalo mecânico',
  '04 · Van',
  '05 · Utilitário',
  '06 · Outros',
];
const carrocerias = [
  '00 · Não aplicável',
  '01 · Aberta',
  '02 · Fechada / baú',
  '03 · Graneleira',
  '04 · Porta-contêiner',
  '05 · Sider',
];
export function FiscalVeiculo({ v }: { v: components['schemas']['VeiculoView'] }) {
  const cache = useQueryClient();
  const [aberto, abrir] = useState(false);
  const salvar = useMutation({
    mutationFn: async (f: FormData) => {
      const r = await fetch(URL_API + '/api/v1/veiculos/' + v.id + '/dados-fiscais', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + lerToken() },
        body: JSON.stringify({
          version: v.version,
          taraKg: f.get('tara') ? Number(f.get('tara')) : null,
          tipoRodado: f.get('rodado') || null,
          tipoCarroceria: f.get('carroceria') || null,
          rntrc: v.proprietario ? String(f.get('rntrc') ?? '').trim() : undefined,
        }),
      });
      if (!r.ok) throw await normalizarErro(r);
    },
    onSuccess: async () => {
      await Promise.all(
        [['veiculo', v.id], ['veiculos'], ['conferencia-fiscal']].map((queryKey) =>
          cache.invalidateQueries({ queryKey }),
        ),
      );
      abrir(false);
    },
  });
  return (
    <section className={s.pagina}>
      <h2>Dados fiscais do veículo</h2>
      {!aberto ? (
        <>
          <p>
            Tara {v.taraKg != null ? v.taraKg + ' kg' : 'não informada'} · Rodado{' '}
            {v.tipoRodado ?? '—'} · Carroceria {v.tipoCarroceria ?? '—'} · RNTRC do proprietário{' '}
            {v.proprietario?.rntrc || '—'}
          </p>
          <button
            type="button"
            onClick={() => {
              salvar.reset();
              abrir(true);
            }}
          >
            Editar dados fiscais
          </button>
          {salvar.isSuccess && <p role="status">Dados fiscais salvos.</p>}
        </>
      ) : (
        <form
          className={s.grade}
          onSubmit={(e) => {
            e.preventDefault();
            salvar.mutate(new FormData(e.currentTarget));
          }}
        >
          <label>
            Tara (kg)
            <input name="tara" type="number" min={1} step={1} defaultValue={v.taraKg ?? ''} />
          </label>
          <label>
            Tipo de rodado
            <select name="rodado" defaultValue={v.tipoRodado ?? ''}>
              <option value="">Não informado</option>
              {rodados.map((x) => (
                <option key={x} value={x.slice(0, 2)}>
                  {x}
                </option>
              ))}
            </select>
          </label>
          <label>
            Tipo de carroceria
            <select name="carroceria" defaultValue={v.tipoCarroceria ?? ''}>
              <option value="">Não informada</option>
              {carrocerias.map((x) => (
                <option key={x} value={x.slice(0, 2)}>
                  {x}
                </option>
              ))}
            </select>
          </label>
          {v.proprietario ? (
            <label>
              RNTRC do proprietário
              <input name="rntrc" maxLength={8} defaultValue={v.proprietario.rntrc ?? ''} />
              <small>Compartilhado pelos veículos de {v.proprietario.nome}.</small>
            </label>
          ) : (
            <p>Sem proprietário vinculado para informar RNTRC.</p>
          )}
          <button type="submit" disabled={salvar.isPending}>
            Salvar dados fiscais
          </button>
          <button type="button" disabled={salvar.isPending} onClick={() => abrir(false)}>
            Cancelar
          </button>
          {salvar.isError && <p role="alert">{salvar.error.message}</p>}
        </form>
      )}
    </section>
  );
}
