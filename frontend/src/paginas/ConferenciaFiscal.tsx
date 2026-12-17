import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { URL_API, api } from '../api/cliente';
import { lerToken } from '../api/sessao';
import type { components } from '../api/schema';
import { formatarMoeda } from './comercial';
import './conferencia.css';

type Linha = Record<string, string | number | null | undefined>;
type Grupos = Record<string, Linha[]>;
type Dados = components['schemas']['EspelhoDados'];

function valor(v: Linha[string], campo: string) {
  if (v == null || v === '') return 'Não informado';
  if (typeof v === 'number')
    return campo.includes('(R$)')
      ? formatarMoeda(v)
      : v.toLocaleString('pt-BR', { useGrouping: false, maximumFractionDigits: 5 });
  if (/^\d{4}-\d\d-\d\dT/.test(v))
    return new Date(v).toLocaleString('pt-BR', { timeZone: 'America/Recife' });
  if (/^\d{4}-\d\d-\d\d$/.test(v)) return v.split('-').reverse().join('/');
  return v;
}
function Bloco({ titulo, linhas = [] }: { titulo: string; linhas?: Linha[] }) {
  const [aviso, setAviso] = useState('');
  async function copiar(campo: string, v: string) {
    try {
      await navigator.clipboard.writeText(v);
      setAviso(campo + ' copiado.');
    } catch {
      setAviso('Selecione o valor e copie manualmente.');
    }
  }
  return (
    <section className="cf-bloco">
      <h3>{titulo}</h3>
      {!linhas.length && <p>Sem registro vinculado.</p>}
      {linhas.map((l, i) => (
        <dl key={i}>
          {Object.entries(l).map(([k, v]) => (
            <div key={k} className={k === 'Chave de acesso' ? 'cf-chave' : ''}>
              <dt>{k}</dt>
              <dd>
                {v == null || v === '' ? (
                  <span>Não informado</span>
                ) : (
                  <button
                    type="button"
                    title={'Copiar ' + k}
                    onClick={() => void copiar(k, String(v))}
                  >
                    {valor(v, k)}
                  </button>
                )}
              </dd>
            </div>
          ))}
        </dl>
      ))}
      <small role="status">{aviso}</small>
    </section>
  );
}
export function ConferenciaFiscal({ id, dados }: { id: string; dados?: Dados }) {
  const consulta = useQuery({
    queryKey: ['conferencia-fiscal', id],
    queryFn: async () => {
      const params = { path: { viagemId: id } };
      const [r, c, v] = await Promise.all([
        fetch(URL_API + '/api/v1/viagens/' + encodeURIComponent(id) + '/conferencia-fiscal', {
          headers: { Authorization: 'Bearer ' + (lerToken() ?? '') },
        }),
        api.GET('/api/v1/viagens/{viagemId}/ciot', { params }),
        api.GET('/api/v1/viagens/{viagemId}/vales-pedagio', { params }),
      ]);
      if (!r.ok || (!c.response.ok && c.response.status !== 404) || !v.response.ok)
        throw new Error('conferencia');
      return { grupos: (await r.json()) as Grupos, ciot: c.data, vales: v.data ?? [] };
    },
    retry: 1,
  });
  const grupos = consulta.data?.grupos;
  const pedidos = dados?.pedidos ?? [];
  const ciot = consulta.data?.ciot ?? dados?.ciot;
  const vales = consulta.data?.vales ?? dados?.valesPedagio ?? [];
  const soma = (k: 'valorFrete' | 'valorMercadoria') =>
    pedidos.length && pedidos.every((p) => p[k] != null)
      ? formatarMoeda(pedidos.reduce((s, p) => s + (p[k] ?? 0), 0))
      : 'A conferir';
  return (
    <div className="cf">
      <div className="cf-acoes">
        <button
          type="button"
          disabled={consulta.isFetching}
          onClick={() => void consulta.refetch()}
        >
          Atualizar cadastros
        </button>
        <button type="button" disabled={!grupos} onClick={() => window.print()}>
          Imprimir conferência completa
        </button>
      </div>
      <p>
        Dados atuais da viagem e valores da versão gerada. Clique em um valor para copiá-lo.
        Horários de Recife.
      </p>
      {consulta.isPending && <p role="status">Consultando os cadastros fiscais…</p>}
      {consulta.isError && (
        <p role="alert">
          Não foi possível atualizar os cadastros. Confira a conexão e tente novamente.
        </p>
      )}
      {grupos && (
        <>
          <div className="cf-totais">
            <div>
              Pedidos<strong>{grupos['Pedidos']?.length}</strong>
            </div>
            <div>
              Mercadorias<strong>{soma('valorMercadoria')}</strong>
            </div>
            <div>
              Frete<strong>{soma('valorFrete')}</strong>
            </div>
            <div>
              Vale-pedágio
              <strong>
                {vales.length
                  ? formatarMoeda(vales.reduce((s, p) => s + (p.valor ?? 0), 0))
                  : 'Sem registro'}
              </strong>
            </div>
          </div>
          {['Viagem', 'Estabelecimento de origem'].map((k) => (
            <Bloco key={k} titulo={k} linhas={grupos[k]} />
          ))}
          <h2>CT-e · Prestação do serviço</h2>
          {grupos['Pedidos']?.map((p, i) => {
            const item = pedidos.find((x) => x.numero === p.Pedido);
            return (
              <section key={i}>
                <Bloco
                  titulo={String(p.Pedido)}
                  linhas={[
                    {
                      ...p,
                      'Frete (R$)': item?.valorFrete,
                      'Mercadorias (R$)': item?.valorMercadoria,
                      'Distância (km)': item?.distanciaKm,
                    },
                  ]}
                />
                {['Partes', 'Mercadorias'].map((k) => (
                  <Bloco
                    key={k}
                    titulo={k}
                    linhas={grupos[k]?.filter((l) => l.Pedido === p.Pedido)}
                  />
                ))}
              </section>
            );
          })}
          <h2>MDF-e · Transporte rodoviário</h2>
          {['Percurso', 'Veículos', 'Seguro do veículo'].map((k) => (
            <Bloco key={k} titulo={k} linhas={grupos[k]} />
          ))}
          <Bloco
            titulo="CIOT e vale-pedágio"
            linhas={[
              {
                CIOT: ciot?.numero,
                'Valor do CIOT (R$)': ciot?.valor,
                Situação: consulta.data?.ciot?.status,
              },
              ...vales.map((v) => ({ 'Vale-pedágio': v.numero, 'Valor (R$)': v.valor })),
            ]}
          />
          <Bloco titulo="Documentos vinculados" linhas={grupos['Documentos vinculados']} />
          <aside>
            <strong>Conferência no emissor</strong>
            <p>
              Valide o emitente, o tomador, as chaves das NF-e e CT-e, a natureza da operação, CFOP,
              regime e tributação, componentes do frete, municípios e UFs de passagem, seguro da
              carga, averbação e dados de pagamento aplicáveis. A apólice do veículo é apresentada
              separadamente do seguro de carga. Este resumo não emite documentos nem transmite dados
              à SEFAZ.
            </p>
          </aside>
        </>
      )}
    </div>
  );
}
