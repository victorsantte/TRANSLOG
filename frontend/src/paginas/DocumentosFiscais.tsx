import { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { lerToken } from '../api/sessao';
import { URL_API } from '../api/cliente';
import { useAuth } from '../auth/contexto';
import { Botao } from '../componentes/Botao';
import { Modal } from '../componentes/Modal';
import { serializarConsulta } from '../api/pagina';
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
  const { sessao } = useAuth();
  const edita = sessao?.perfil === 'Financeiro';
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
      const { data, response } = await api.GET('/api/v1/viagens', {
        params: { query: { pageable: { page: 0, size: 20 } } },
        querySerializer: serializarConsulta,
      });
      if (!response.ok || !data) throw new Error('viagens');
      return data.content;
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
      <Botao acao="fiscal.documento.pdf" disabled>
        Anexar PDF
      </Botao>
      <p>Anexo de PDF ainda não disponível</p>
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
