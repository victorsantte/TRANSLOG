import { useState } from 'react';
import { api, normalizarErro, URL_API } from '../api/cliente';
import { lerToken } from '../api/sessao';
import { usePode } from '../auth/pode';
import { Botao } from '../componentes/Botao';
import { erroDoPeriodo } from './financeiro';
import estilos from './Cadastro.module.css';

type Tipo = 'OPERACIONAL' | 'FINANCEIRO' | 'FROTA' | 'SLA';
type Formato = 'PDF' | 'XLSX';

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-6850
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-7152
export function Relatorios() {
  const financeiro = usePode('RELATORIO_FINANCEIRO');
  const operacional = usePode('RELATORIO_OPERACIONAL');
  const tipos = (
    [
      operacional ? 'OPERACIONAL' : null,
      financeiro ? 'FINANCEIRO' : null,
      operacional ? 'FROTA' : null,
      operacional ? 'SLA' : null,
    ] as Array<Tipo | null>
  ).filter((item): item is Tipo => item != null);
  const [tipo, setTipo] = useState<Tipo>(tipos[0] ?? 'OPERACIONAL');
  const [formato, setFormato] = useState<Formato>('PDF');
  const [de, setDe] = useState('');
  const [ate, setAte] = useState('');
  const [erro, setErro] = useState('');
  const [gerado, setGerado] = useState<{
    id: number;
    tipo: Tipo;
    formato: Formato;
    de: string;
    ate: string;
  } | null>(null);
  async function gerar() {
    const falha = erroDoPeriodo(de, ate);
    if (falha) {
      setErro(falha);
      return;
    }
    const { data, response } = await api.POST('/api/v1/relatorios', {
      body: { tipo, formato, de, ate: ate || undefined },
    });
    if (!response.ok || data?.id == null) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setErro('');
    setGerado({ id: data.id, tipo, formato, de, ate });
  }
  async function baixar() {
    if (!gerado) return;
    const resposta = await fetch(`${URL_API}/api/v1/relatorios/${gerado.id}/arquivo`, {
      headers: { Authorization: `Bearer ${lerToken() ?? ''}` },
    });
    if (!resposta.ok) {
      setErro('Não foi possível baixar o arquivo.');
      return;
    }
    const blob = await resposta.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `relatorio-${gerado.id}`;
    link.click();
    URL.revokeObjectURL(url);
  }
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Relatórios</h1>
          <p className={estilos.apoio}>
            {financeiro ? 'Operacional, financeiro, frota ou SLA' : 'Operacional, frota ou SLA'}
          </p>
        </div>
      </header>
      <p>
        A lista anterior não existe na API. Só o relatório gerado nesta sessão pode ser baixado.
      </p>
      <div className={estilos.ferramentas}>
        <label>
          Tipo
          <select
            aria-label="Tipo"
            value={tipo}
            onChange={(evento) => setTipo(evento.target.value as Tipo)}
          >
            {tipos.map((item) => (
              <option key={item} value={item}>
                {item}
              </option>
            ))}
          </select>
        </label>
        <label>
          De
          <input
            type="date"
            aria-label="De"
            value={de}
            onChange={(evento) => setDe(evento.target.value)}
          />
        </label>
        <label>
          Até
          <input
            type="date"
            aria-label="Até"
            value={ate}
            onChange={(evento) => setAte(evento.target.value)}
          />
        </label>
        <label>
          Formato
          <select
            aria-label="Formato"
            value={formato}
            onChange={(evento) => setFormato(evento.target.value as Formato)}
          >
            <option value="PDF">PDF</option>
            <option value="XLSX">XLSX</option>
          </select>
        </label>
      </div>
      <Botao acao="relatorio.gerar" onClick={() => void gerar()}>
        Gerar
      </Botao>
      {gerado ? (
        <table className={estilos.tabela}>
          <thead>
            <tr>
              <th>Tipo</th>
              <th>Período</th>
              <th>Formato</th>
              <th>Arquivo</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>{gerado.tipo}</td>
              <td>
                {gerado.de}
                {gerado.ate ? ` – ${gerado.ate}` : ''}
              </td>
              <td>{gerado.formato}</td>
              <td>
                <Botao acao="relatorio.baixar" tipo="Secundário" onClick={() => void baixar()}>
                  Baixar
                </Botao>
              </td>
            </tr>
          </tbody>
        </table>
      ) : null}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
    </section>
  );
}
