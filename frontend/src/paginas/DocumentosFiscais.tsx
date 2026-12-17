import { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { lerToken } from '../api/sessao';
import { URL_API } from '../api/cliente';
import { usePode } from '../auth/pode';
import { Botao } from '../componentes/Botao';
import { Modal } from '../componentes/Modal';
import { paginas, type Dados } from './operacoes';
import { formatarData, formatarMoeda } from './comercial';
import { chaveCom44Digitos } from './regrasEspelho';
import type { components } from '../api/schema';
import estilos from './Cadastro.module.css';

type Documento = components['schemas']['DocumentoFiscalView'];
type TipoDocumento = 'NFE' | 'CTE' | 'MDFE';

const TIPOS: TipoDocumento[] = ['NFE', 'CTE', 'MDFE'];

function formularioVazio() {
  return {
    tipo: 'CTE' as TipoDocumento,
    numero: '',
    serie: '1',
    chave: '',
    protocolo: '',
    emissao: '',
    valor: '',
    pedidoId: '',
    xml: null as File | null,
  };
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-5853
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-6155
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-6361
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=85-4943
export function DocumentosFiscais() {
  const edita = usePode('FISCAL_GERENCIAR');
  const cache = useQueryClient();
  const [viagemId, setViagemId] = useState('');
  const [busca, setBusca] = useState('');
  const [form, setForm] = useState(formularioVazio);
  const [erro, setErro] = useState('');
  const [chaveLocal, setChaveLocal] = useState('');
  const [cancelarId, setCancelarId] = useState<string | null>(null);
  const viagens = useQuery({
    queryKey: ['fiscal', 'viagens'],
    queryFn: async () => {
      return paginas<Dados<'ViagemResumo'>>('viagens');
    },
  });
  const viagem = useQuery({
    queryKey: ['viagem', viagemId],
    enabled: Boolean(viagemId),
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/viagens/{id}', {
        params: { path: { id: viagemId } },
      });
      if (!response.ok || !data) throw new Error('viagem');
      return data;
    },
  });
  const documentos = useQuery({
    queryKey: ['fiscal', 'documentos', viagemId],
    enabled: Boolean(viagemId),
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/viagens/{viagemId}/documentos-fiscais', {
        params: { path: { viagemId } },
      });
      if (!response.ok || !data) throw new Error('documentos');
      return data;
    },
  });

  function motivoDoRegistro(): string {
    if (!edita) return 'Somente consulta';
    if (!viagemId) return 'Escolha a viagem';
    if (!form.numero || !form.serie || !form.protocolo || !form.emissao || !form.valor) {
      return 'Preencha número, série, protocolo, emissão e valor';
    }
    if (!chaveCom44Digitos(form.chave)) return 'A chave precisa ter 44 dígitos numéricos';
    if ((form.tipo === 'CTE' || form.tipo === 'MDFE') && !form.xml) {
      return 'O XML é obrigatório para CT-e e MDF-e';
    }
    return '';
  }

  async function registrar() {
    const motivo = motivoDoRegistro();
    if (motivo) {
      setChaveLocal(motivo);
      return;
    }
    setErro('');
    setChaveLocal('');
    const dados = {
      tipo: form.tipo,
      serie: form.serie,
      numero: Number(form.numero),
      chaveAcesso: form.chave.trim(),
      protocolo: form.protocolo,
      dataEmissao: `${form.emissao}T12:00:00Z`,
      valorTotal: Number(form.valor.replace(',', '.')),
      pedidoId: form.pedidoId || undefined,
    };
    const corpo = new FormData();
    corpo.append(
      'dados',
      new Blob([JSON.stringify(dados)], { type: 'application/json' }),
      'dados.json',
    );
    if (form.xml) corpo.append('xml', form.xml);
    const resposta = await fetch(`${URL_API}/api/v1/viagens/${viagemId}/documentos-fiscais`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${lerToken() ?? ''}` },
      body: corpo,
    });
    if (!resposta.ok) {
      setErro((await normalizarErro(resposta)).message);
      return;
    }
    await cache.invalidateQueries({ queryKey: ['anexos-fiscais', viagemId] });
    setForm(formularioVazio());
    await cache.invalidateQueries({ queryKey: ['fiscal', 'documentos', viagemId] });
  }

  async function confirmarCancelamento() {
    if (!cancelarId) return;
    setErro('');
    const { response } = await api.POST('/api/v1/documentos-fiscais/{id}/cancelar', {
      params: { path: { id: cancelarId } },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setCancelarId(null);
    await cache.invalidateQueries({ queryKey: ['fiscal', 'documentos', viagemId] });
  }

  const termo = busca.trim().toLocaleLowerCase('pt-BR');
  const lista = (documentos.data ?? []).filter((item) => {
    if (!termo) return true;
    const texto = `${item.tipo ?? ''} ${item.numero ?? ''} ${item.serie ?? ''} ${item.chaveAcesso ?? ''}`;
    return texto.toLocaleLowerCase('pt-BR').includes(termo);
  });
  const motivo = motivoDoRegistro();

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Documentos fiscais</h1>
          <p className={estilos.apoio}>Registro do retorno da SEFAZ. O sistema não emite.</p>
        </div>
      </header>
      {viagens.isPending ? <p>Carregando as viagens.</p> : null}
      <label>
        Viagem
        <select
          value={viagemId}
          data-acao="fiscal.documento.viagem"
          onChange={(evento) => setViagemId(evento.target.value)}
        >
          <option value="">Escolha a viagem</option>
          {(viagens.data ?? []).map((item) => (
            <option key={item.id} value={item.id}>
              {item.codigoViagem}
            </option>
          ))}
        </select>
      </label>
      {viagemId && edita ? <Anexos key={viagemId} viagemId={viagemId} /> : null}
      <label>
        Buscar documento
        <input
          value={busca}
          placeholder="Buscar documento"
          data-acao="fiscal.documento.busca"
          onChange={(evento) => setBusca(evento.target.value)}
        />
      </label>
      {documentos.isPending && viagemId ? <p>Carregando os documentos.</p> : null}
      <table className={estilos.tabela}>
        <thead>
          <tr>
            <th>Tipo</th>
            <th>Número</th>
            <th>Série</th>
            <th>Chave de acesso</th>
            <th>Status</th>
            <th>Vínculo</th>
            <th>Emissão</th>
            <th>Valor</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {lista.map((item) => (
            <DocumentoLinha
              key={item.id}
              item={item}
              edita={edita}
              aoCancelar={() => item.id && setCancelarId(item.id)}
            />
          ))}
        </tbody>
      </table>
      <div className={estilos.grade}>
        <label>
          Tipo
          <select
            value={form.tipo}
            disabled={!edita}
            data-acao="fiscal.documento.tipo"
            onChange={(evento) => setForm({ ...form, tipo: evento.target.value as TipoDocumento })}
          >
            {TIPOS.map((tipo) => (
              <option key={tipo} value={tipo}>
                {tipo}
              </option>
            ))}
          </select>
        </label>
        <label>
          Número
          <input
            value={form.numero}
            disabled={!edita}
            data-acao="fiscal.documento.numero"
            onChange={(evento) => setForm({ ...form, numero: evento.target.value })}
          />
        </label>
        <label>
          Série
          <input
            value={form.serie}
            disabled={!edita}
            data-acao="fiscal.documento.serie"
            onChange={(evento) => setForm({ ...form, serie: evento.target.value })}
          />
        </label>
        <label>
          Chave de acesso
          <input
            value={form.chave}
            disabled={!edita}
            inputMode="numeric"
            data-acao="fiscal.documento.chave"
            onChange={(evento) => setForm({ ...form, chave: evento.target.value })}
          />
        </label>
        <label>
          Protocolo
          <input
            value={form.protocolo}
            disabled={!edita}
            data-acao="fiscal.documento.protocolo"
            onChange={(evento) => setForm({ ...form, protocolo: evento.target.value })}
          />
        </label>
        <label>
          Emissão
          <input
            type="date"
            value={form.emissao}
            disabled={!edita}
            data-acao="fiscal.documento.emissao"
            onChange={(evento) => setForm({ ...form, emissao: evento.target.value })}
          />
        </label>
        <label>
          Valor total
          <input
            value={form.valor}
            disabled={!edita}
            inputMode="decimal"
            data-acao="fiscal.documento.valor"
            onChange={(evento) => setForm({ ...form, valor: evento.target.value })}
          />
        </label>
        <label>
          Pedido
          <select
            value={form.pedidoId}
            disabled={!edita}
            data-acao="fiscal.documento.pedido"
            onChange={(evento) => setForm({ ...form, pedidoId: evento.target.value })}
          >
            <option value="">Sem pedido</option>
            {(viagem.data?.pedidos ?? []).map((pedido) => (
              <option key={pedido.id} value={pedido.id}>
                {pedido.numero}
              </option>
            ))}
          </select>
        </label>
        <label>
          XML
          <input
            type="file"
            disabled={!edita}
            data-acao="fiscal.documento.xml"
            onChange={(evento) => setForm({ ...form, xml: evento.target.files?.[0] ?? null })}
          />
        </label>
      </div>
      <p>XML obrigatório para CT-e e MDF-e. NF-e não exige XML.</p>
      <Botao
        acao="fiscal.documento.registrar"
        disabled={Boolean(motivo)}
        onClick={() => void registrar()}
      >
        Registrar documento
      </Botao>
      {motivo ? <p>{motivo}</p> : null}

      {chaveLocal && !erro ? (
        <p className={estilos.erro} role="alert">
          {chaveLocal}
        </p>
      ) : null}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
      <Modal
        tipo="Confirmação"
        titulo="Cancelar documento"
        aberto={Boolean(cancelarId)}
        aoFechar={() => setCancelarId(null)}
      >
        <p>Cancelar este documento? O vínculo deixa de valer.</p>
        <Botao
          acao="fiscal.documento.confirmar-cancelamento"
          onClick={() => void confirmarCancelamento()}
        >
          Cancelar documento
        </Botao>
      </Modal>
    </section>
  );
}

function DocumentoLinha({
  item,
  edita,
  aoCancelar,
}: {
  item: Documento;
  edita: boolean;
  aoCancelar: () => void;
}) {
  const vinculo = (item.vinculados ?? []).join(', ') || '—';
  return (
    <tr>
      <td>{item.tipo ?? '—'}</td>
      <td>{item.numero ?? '—'}</td>
      <td>{item.serie ?? '—'}</td>
      <td>{item.chaveAcesso ?? '—'}</td>
      <td>{item.status ?? '—'}</td>
      <td>{vinculo}</td>
      <td>{formatarData(item.dataEmissao)}</td>
      <td>{formatarMoeda(item.valorTotal)}</td>
      <td>
        {item.status === 'CANCELADO' ? null : (
          <>
            <Botao
              acao="fiscal.documento.cancelar"
              tipo="Perigo"
              disabled={!edita || !item.id}
              onClick={aoCancelar}
            >
              Cancelar documento
            </Botao>
            {edita ? null : <p>Somente consulta</p>}
          </>
        )}
      </td>
    </tr>
  );
}

type Anexo = {
  id: string;
  nome: string;
  tipo: 'PDF' | 'XML';
  tamanho: number;
  documento?: string;
  legado: boolean;
};

function Anexos({ viagemId }: { viagemId: string }) {
  const base = URL_API + '/api/v1/viagens/' + viagemId + '/anexos-fiscais';
  const [pdf, setPdf] = useState<File | null>(null);
  const [ocupado, setOcupado] = useState(false);
  const [mensagem, setMensagem] = useState('');
  const [versao, setVersao] = useState(0);
  const headers = () => ({ Authorization: 'Bearer ' + (lerToken() ?? '') });
  const lista = useQuery<Anexo[]>({
    queryKey: ['anexos-fiscais', viagemId],
    queryFn: async () => {
      const r = await fetch(base, { headers: headers() });
      if (!r.ok) throw new Error('Não foi possível consultar os anexos.');
      return r.json();
    },
  });
  async function enviar() {
    if (!pdf || ocupado) return;
    setMensagem('');
    if (!pdf.size || pdf.size > 10485760 || !pdf.name.toLowerCase().endsWith('.pdf')) {
      setMensagem('Escolha um PDF não vazio de até 10 MB.');
      return;
    }
    const body = new FormData();
    body.append('pdf', pdf);
    setOcupado(true);
    try {
      const r = await fetch(base, { method: 'POST', headers: headers(), body });
      if (!r.ok) {
        setMensagem((await normalizarErro(r)).message);
        return;
      }
      setPdf(null);
      setVersao((v) => v + 1);
      setMensagem('PDF anexado à viagem.');
      await lista.refetch();
    } catch {
      setMensagem('Não foi possível confirmar o envio. Confira a lista antes de reenviar.');
    } finally {
      setOcupado(false);
    }
  }
  const [reposicao, setReposicao] = useState<{ id: string; xml: File } | null>(null);
  async function repor(item: Anexo) {
    if (!reposicao || reposicao.id !== item.id || ocupado) return;
    setOcupado(true);
    setMensagem('');
    try {
      const body = new FormData();
      body.append('xml', reposicao.xml);
      const r = await fetch(base + '/' + item.id + '/reposicao', {
        method: 'POST',
        headers: headers(),
        body,
      });
      if (!r.ok) {
        setMensagem((await normalizarErro(r)).message);
        return;
      }
      setReposicao(null);
      setMensagem('XML reanexado.');
      await lista.refetch();
    } catch {
      setMensagem('Confira a lista antes de reenviar o XML.');
    } finally {
      setOcupado(false);
    }
  }
  async function baixar(item: Anexo) {
    setMensagem('');
    try {
      const r = await fetch(base + '/' + item.id, { headers: headers() });
      if (!r.ok) {
        setMensagem(
          r.status === 404
            ? 'O arquivo original não está disponível nesta viagem.'
            : 'Não foi possível baixar o anexo.',
        );
        return;
      }
      const a = document.createElement('a');
      a.href = URL.createObjectURL(await r.blob());
      a.download = item.tipo === 'PDF' ? item.nome : 'documento-' + item.id + '.xml';
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(a.href), 60000);
    } catch {
      setMensagem('Não foi possível baixar o anexo.');
    }
  }
  return (
    <section className={estilos.pagina} aria-label="Anexos da viagem">
      <h2>Anexos da viagem</h2>
      <div className={estilos.ferramentas}>
        <label>
          PDF da viagem (até 10 MB)
          <input
            key={versao}
            type="file"
            accept=".pdf,application/pdf"
            disabled={ocupado}
            onChange={(e) => {
              setPdf(e.target.files?.[0] ?? null);
              setMensagem('');
            }}
          />
        </label>
        <Botao acao="fiscal.documento.pdf" disabled={!pdf || ocupado} onClick={() => void enviar()}>
          {ocupado ? 'Enviando…' : 'Anexar PDF'}
        </Botao>
      </div>
      <p>O PDF é complementar. Para CT-e e MDF-e, registre também o XML.</p>
      {mensagem ? <p role="status">{mensagem}</p> : null}
      {lista.isPending ? (
        <p>Consultando anexos…</p>
      ) : lista.isError ? (
        <p role="alert">Não foi possível carregar os anexos.</p>
      ) : lista.data.length === 0 ? (
        <p>Nenhum anexo nesta viagem.</p>
      ) : (
        <ul>
          {lista.data.map((item) => (
            <li
              key={item.id}
              className={estilos.ferramentas}
              style={{ marginBottom: 12, alignItems: 'center' }}
            >
              <Botao acao="fiscal.anexo.baixar" onClick={() => void baixar(item)}>
                Baixar {item.tipo}
              </Botao>
              <span style={{ overflowWrap: 'anywhere' }}>
                {item.documento ?? 'Viagem'} · {item.nome} · {Math.ceil(item.tamanho / 1024)} KB
              </span>
              {item.legado ? (
                <>
                  <label>
                    Repor XML antigo
                    <input
                      type="file"
                      accept=".xml"
                      disabled={ocupado}
                      onChange={(e) => {
                        const xml = e.target.files?.[0];
                        setReposicao(xml ? { id: item.id, xml } : null);
                      }}
                    />
                  </label>
                  <Botao
                    acao="fiscal.anexo.repor"
                    disabled={ocupado || reposicao?.id !== item.id}
                    onClick={() => void repor(item)}
                  >
                    Reanexar XML
                  </Botao>
                </>
              ) : null}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
