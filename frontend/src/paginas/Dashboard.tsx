import { useState, type ReactNode } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Navigate, Link } from 'react-router';
import { URL_API } from '../api/cliente';
import { limparToken, lerToken } from '../api/sessao';
import { useAuth } from '../auth/contexto';
import { Icone, type NomeIcone } from '../componentes/icones';
import { TelaErro } from './Erro';
import { fuso, historico, numero, percentual, variacao, type Painel } from './seriesPainel';
import s from './Painel.module.css';

const periodos = { SEMANA: 7, MES: 30, TRIMESTRE: 90, SEMESTRE: 180 };
const status = [
  ['PLANEJADA', 'Planejada'],
  ['EM_ROTA', 'Em rota'],
  ['CONCLUIDA', 'Concluída'],
  ['CANCELADA', 'Cancelada'],
];
const cores = ['#2a4fe8', '#66758b', '#168055', '#b64837', '#873ca2', '#946300'];
const dataHora = (data: string) =>
  new Date(data).toLocaleString('pt-BR', {
    dateStyle: 'short',
    timeStyle: 'short',
    timeZone: fuso,
  });

async function consultar(periodo: string, signal: AbortSignal): Promise<Painel | null> {
  const resposta = await fetch(URL_API + '/api/v1/dashboard/resumo?periodo=' + periodo, {
    signal,
    headers: { Authorization: 'Bearer ' + (lerToken() ?? '') },
  });
  if (resposta.status === 403) return null;
  if (resposta.status === 401) {
    limparToken();
    window.dispatchEvent(new Event('translog:sair'));
  }
  if (!resposta.ok) throw new Error('Painel indisponível');
  return resposta.json() as Promise<Painel>;
}
function Kpi({
  nome,
  icone,
  valor,
  children,
}: {
  nome: string;
  icone: NomeIcone;
  valor: string | number;
  children?: ReactNode;
}) {
  return (
    <article className={s.kpi}>
      <div>
        <h2>{nome}</h2>
        <i>
          <Icone nome={icone} />
        </i>
      </div>
      <strong>{valor}</strong>
      <footer>{children}</footer>
    </article>
  );
}
function Barras({ painel, dias }: { painel: Painel; dias: number }) {
  const totais = status.map(([k]) => painel.viagens.find((v) => v.status === k)?.total ?? 0);
  const max = Math.max(1, ...totais);
  return (
    <article>
      <h2>Viagens por status</h2>
      <p>
        Total de {totais.reduce((a, b) => a + b, 0)} nos últimos {dias} dias · por criação
      </p>
      <div className={s.barras}>
        {status.map(([k, n], i) => (
          <div key={k}>
            <b>{totais[i]}</b>
            <span style={{ height: String((totais[i] * 70) / max) + '%' }} />
            <small>{n}</small>
          </div>
        ))}
      </div>
    </article>
  );
}
function Serie({ painel }: { painel: Painel }) {
  const [pos, setPos] = useState<number | null>(null);
  const { rotulos, linhas } = historico(painel);
  const valores = linhas.flatMap((l) => l.valores);
  const min = Math.min(0, ...valores),
    max = Math.max(1, ...valores);
  const x = (i: number) => (i * 400) / (rotulos.length - 1);
  const y = (n: number) => 116 - (110 * (n - min)) / (max - min);
  const moeda = painel.financeiro;
  const formatar = (n: number) =>
    moeda ? n.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' }) : String(n);
  return (
    <article className={s.serie}>
      <h2>{moeda ? 'Rentabilidade por rota' : 'Pedidos por semana'}</h2>
      <p>
        {moeda ? 'Margem em R$ · últimos 6 meses' : 'Recebidos e entregues · últimas 8 semanas'}
      </p>
      <div className={s.plot}>
        <svg viewBox="0 0 400 120" preserveAspectRatio="none" aria-hidden="true">
          {[6, 33.5, 61, 88.5, 116].map((n) => (
            <path key={n} d={'M0 ' + String(n) + ' H400'} stroke="#b5b0a6" strokeDasharray="2 4" />
          ))}
          <path d={'M0 ' + String(y(0)) + ' H400'} stroke="currentColor" />
          {linhas.map(({ nome, valores }, i) => {
            const pontos = valores.map((n, j) => [x(j), y(n)].join(',')).join(' ');
            return (
              <g key={nome} fill={cores[i % cores.length]}>
                <polygon
                  points={'0,' + String(y(0)) + ' ' + pontos + ' 400,' + String(y(0))}
                  fillOpacity={i === 0 ? 0.37 : 0.54}
                />
                <polyline
                  stroke={cores[i % cores.length]}
                  strokeWidth="2.5"
                  fill="none"
                  points={pontos}
                />
                {valores.map((v, j) => (
                  <circle key={j} cx={x(j)} cy={y(v)} r={pos === j ? 5 : 2.8} />
                ))}
              </g>
            );
          })}
        </svg>
        {!valores.some(Boolean) && <span>Sem movimento no intervalo</span>}
      </div>
      <div className={s.eixo}>
        {rotulos.map((r, i) => (
          <button
            type="button"
            aria-pressed={pos === i}
            key={i}
            onMouseEnter={() => setPos(i)}
            onFocus={() => setPos(i)}
            onClick={() => setPos(i)}
          >
            {r}
          </button>
        ))}
      </div>
      <div className={s.legenda}>
        {linhas.map(({ nome, valores }, i) => (
          <div key={nome}>
            <i style={{ background: cores[i % cores.length] }} />
            {nome} <b>{formatar(valores[pos ?? rotulos.length - 1])}</b>
          </div>
        ))}
      </div>
    </article>
  );
}
function Atencao({ p }: { p: Painel }) {
  return (
    <div className={s.rodape}>
      <article>
        <h2>SLA em risco</h2>
        <p>Prazos vencidos ou abaixo do limite contratual · agora</p>
        {p.riscos.length === 0 ? (
          <div className={s.vazio}>
            <Icone nome="checkDuplo" />
            Nenhum pedido em risco
          </div>
        ) : (
          p.riscos.map((r) => {
            const minutos = Math.ceil(Math.abs(r.segundos) / 60);
            return (
              <div className={s.risco} key={r.pedido}>
                <div>
                  <b>{r.pedido}</b>
                  <p>{r.cliente}</p>
                </div>
                <div>
                  {Math.floor(minutos / 60)}h {minutos % 60}min{' '}
                  {r.segundos < 0 ? 'de atraso' : 'restantes'}
                  <progress value={Math.max(0, r.segundos)} max={r.horas * 3600} />
                </div>
                <small className={r.segundos < 0 ? s.vermelho : s.amarelo}>
                  {r.segundos < 0 ? 'Crítico' : 'Em risco'}
                </small>
              </div>
            );
          })
        )}
      </article>
      <article>
        <h2>Últimos alertas</h2>
        <p>Atualização automática a cada minuto</p>
        {p.alertas.length === 0 ? (
          <div className={s.vazio}>
            <Icone nome="check" />
            Sem alertas para você
          </div>
        ) : (
          p.alertas.map((a, i) => (
            <div className={s.aviso} key={i}>
              <i
                className={
                  a.severidade === 'CRITICO'
                    ? s.vermelho
                    : a.severidade === 'ALERTA'
                      ? s.amarelo
                      : s.azul
                }
              >
                <Icone nome="alerta" />
              </i>
              <div>
                <b>{a.titulo}</b>
                <p>{a.mensagem}</p>
                <button
                  className="tl-botao"
                  disabled={q.isFetching}
                  onClick={() => void q.refetch()}
                >
                  Atualizar painel
                </button>
                <time>{dataHora(a.data)}</time>
              </div>
            </div>
          ))
        )}
        {p.alertas.length > 0 && <Link to="/notificacoes">Ver notificações</Link>}
      </article>
    </div>
  );
}
// Figma 36:1628 e 42:3218
export function Dashboard() {
  const { sessao } = useAuth();
  const [periodo, setPeriodo] = useState<keyof typeof periodos>('MES');
  const q = useQuery({
    queryKey: ['dashboard', sessao?.email, sessao?.perfil, periodo],
    queryFn: ({ signal }) => consultar(periodo, signal),
    refetchInterval: 60000,
    refetchOnMount: 'always',
    refetchOnWindowFocus: 'always',
    retry: 1,
  });
  if (q.isPending) return <p role="status">Carregando o dashboard…</p>;
  if (q.isError && !q.data) return <TelaErro mensagem="Não foi possível abrir o dashboard." />;
  const p = q.data;
  if (!p) return <Navigate to="/inicio" replace />;
  const delta = variacao(p.entregas),
    criticos = p.riscos[0]?.criticos ?? 0,
    total = p.riscos[0]?.total ?? 0;
  return (
    <section className={s.painel}>
      <header>
        <h1>Dashboard</h1>
        <mark>
          {p.financeiro
            ? 'Visão executiva da operação e das finanças'
            : 'Visão geral da operação de hoje'}
        </mark>
      </header>
      <div className={s.filtro}>
        <label>
          Período
          <select
            value={periodo}
            onChange={(e) => setPeriodo(e.target.value as keyof typeof periodos)}
          >
            {Object.entries(periodos).map(([k, n]) => (
              <option key={k} value={k}>
                Últimos {n} dias
              </option>
            ))}
          </select>
        </label>
        <button className="tl-botao" disabled={q.isFetching} onClick={() => void q.refetch()}>
          Atualizar painel
        </button>
        <time>
          {q.isError ? 'Falha ao atualizar · ' : ''}Atualizado em {dataHora(p.atualizado)}
        </time>
      </div>
      <div className={s.cards}>
        <Kpi nome="Viagens em rota" icone="caminhao" valor={p.frota.rodando}>
          Agora
        </Kpi>
        <Kpi
          nome="Entregas no prazo (OTIF)"
          icone="check"
          valor={percentual(p.entregas.pontuais, p.entregas.total)}
        >
          {delta === null ? (
            'Sem base anterior'
          ) : (
            <>
              <small className={delta < 0 ? s.vermelho : s.verde}>
                {delta > 0 ? '+' : ''}
                {numero(delta)} p.p.
              </small>{' '}
              vs. período anterior
            </>
          )}
        </Kpi>
        <Kpi
          nome="Ociosidade da frota"
          icone="relogio"
          valor={percentual(p.frota.livres, p.frota.total)}
        >
          {p.frota.livres} de {p.frota.total} disponíveis agora
        </Kpi>
        <Kpi nome="Alertas de SLA" icone="alerta" valor={total}>
          <small className={s.vermelho}>{criticos} críticos</small>
          <small className={s.amarelo}>{total - criticos} em risco</small>
        </Kpi>
      </div>
      <div className={s.graficos}>
        <Barras painel={p} dias={periodos[periodo]} />
        <Serie painel={p} />
      </div>
      <Atencao p={p} />
    </section>
  );
}
