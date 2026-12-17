import { ContatoParte, preenchidos, type Contato } from './ContatoParte';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { paginas, type Dados, executar } from './operacoes';
import { Botao } from '../componentes/Botao';
import { ChipEstado } from '../componentes/ChipEstado';
import { EtiquetaCategoria } from '../componentes/Pecas';
import { EstadoTabela, Paginacao } from '../componentes/Tabela';
import { ErroApi } from '../api/erros';
import { formatarData } from './comercial';
import {
  ROTULO_PEDIDO,
  TIPOS_CARGA,
  type StatusPedido,
  enderecoVazio,
  erroDaJanela,
  itemVazio,
  montarEndereco,
  montarItem,
  montarParte,
  paraIso,
  type EnderecoForm,
  type ItemForm,
} from './operacao';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

const TAMANHO = 20;

function fundoDaCarga(tipo: string): 'Concreto' | 'Aço' | 'Concreto escuro' {
  if (tipo === 'REFRIGERADA') return 'Aço';
  if (tipo === 'PERIGOSA') return 'Concreto escuro';
  return 'Concreto';
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=70-1790
export function Pedidos() {
  const [pagina, setPagina] = useState(0);
  const [status, setStatus] = useState<StatusPedido | ''>('');
  const [idCliente, setIdCliente] = useState('');
  const [de, setDe] = useState(''),
    [ate, setAte] = useState('');
  const pedidos = useQuery({
    queryKey: ['pedidos', status, idCliente, 'lista'],
    queryFn: () => {
      const params = new URLSearchParams({ sort: 'dataCriacao,desc' });
      if (status) params.set('status', status);
      if (idCliente) params.set('idCliente', idCliente);
      return paginas<Dados<'PedidoResumo'>>('pedidos?' + params);
    },
  });
  const clientes = useQuery({
    queryKey: ['clientes-filtro'],
    queryFn: () => paginas<Dados<'ClienteResumo'>>('clientes'),
  });
  if (pedidos.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando os pedidos." />;
  }
  if (pedidos.isError) return <TelaErro mensagem="Não foi possível listar os pedidos." />;
  const nomes = new Map((clientes.data ?? []).map((item) => [item.id, item.razaoSocial]));
  const filtrados = pedidos.data.filter((i) => {
    const dia = i.janelaEntregaInicio
      ? new Date(i.janelaEntregaInicio).toLocaleDateString('sv-SE')
      : '';
    return (!de || dia >= de) && (!ate || dia <= ate);
  });
  const linhas = filtrados.slice(pagina * TAMANHO, (pagina + 1) * TAMANHO);
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Pedidos</h1>
          <p className={estilos.apoio}>
            Filtre por status e cliente. O período não vem na consulta.
          </p>
        </div>
        <Link to="/pedidos/novo" data-acao="pedido.novo">
          Novo pedido
        </Link>
      </header>
      <div className={estilos.ferramentas}>
        <label>
          Status
          <select
            value={status}
            data-acao="pedido.filtrar-status"
            onChange={(evento) => {
              setPagina(0);
              setStatus(evento.target.value as StatusPedido | '');
            }}
          >
            <option value="">Todos os status</option>
            {Object.entries(ROTULO_PEDIDO).map(([valor, rotulo]) => (
              <option key={valor} value={valor}>
                {rotulo}
              </option>
            ))}
          </select>
        </label>
        <label>
          Cliente
          <select
            value={idCliente}
            data-acao="pedido.filtrar-cliente"
            onChange={(evento) => {
              setPagina(0);
              setIdCliente(evento.target.value);
            }}
          >
            <option value="">Todos os clientes</option>
            {(clientes.data ?? []).map((item) => (
              <option key={item.id} value={item.id}>
                {item.razaoSocial}
              </option>
            ))}
          </select>
        </label>
        <label>
          Entrega a partir de
          <input
            type="date"
            value={de}
            onChange={(e) => {
              setDe(e.target.value);
              setPagina(0);
            }}
          />
        </label>
        <label>
          Até
          <input
            type="date"
            value={ate}
            onChange={(e) => {
              setAte(e.target.value);
              setPagina(0);
            }}
          />
        </label>
      </div>
      {linhas.length === 0 ? (
        <EstadoTabela
          estado="Vazio"
          titulo="Nenhum pedido"
          mensagem="A consulta não trouxe linhas."
        />
      ) : (
        <table className={estilos.tabela}>
          <thead>
            <tr>
              <th>Código</th>
              <th>Cliente</th>
              <th>Origem → destino</th>
              <th>Peso</th>
              <th>Janela</th>
              <th>Status</th>
              <th>Ações</th>
            </tr>
          </thead>
          <tbody>
            {linhas.map((item) => (
              <tr key={item.id}>
                <td>{item.numeroPedido}</td>
                <td>{nomes.get(item.idCliente) ?? 'indisponível'}</td>
                <td>{item.id && <Trecho id={item.id} />}</td>
                <td>{item.pesoTotalKg == null ? 'indisponível' : `${item.pesoTotalKg} kg`}</td>
                <td>
                  {formatarData(item.janelaEntregaInicio)} – {formatarData(item.janelaEntregaFim)}
                </td>
                <td>
                  {item.status ? (
                    <ChipEstado dominio="Pedido" estado={ROTULO_PEDIDO[item.status]} />
                  ) : null}
                </td>
                <td>
                  <Link to={`/pedidos/${item.id}`} data-acao="pedido.abrir">
                    Abrir
                  </Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <Paginacao
        pagina={pagina + 1}
        total={Math.max(1, Math.ceil(filtrados.length / TAMANHO))}
        onIr={(n) => setPagina(n - 1)}
      />
    </section>
  );
}

export function CamposEndereco({
  titulo,
  valor,
  aoMudar,
  desabilitado,
}: {
  titulo: string;
  valor: EnderecoForm;
  aoMudar: (valor: EnderecoForm) => void;
  desabilitado: boolean;
}) {
  function campo(chave: keyof EnderecoForm, rotulo: string) {
    return (
      <label>
        {rotulo}
        <input
          value={valor[chave]}
          disabled={desabilitado}
          aria-label={`${titulo} ${rotulo}`}
          onChange={(evento) => aoMudar({ ...valor, [chave]: evento.target.value })}
        />
      </label>
    );
  }
  return (
    <fieldset className={estilos.grade} disabled={desabilitado}>
      <legend>{titulo}</legend>
      {campo('logradouro', 'Logradouro')}
      {campo('numero', 'Número')}
      {campo('bairro', 'Bairro')}
      {campo('cidade', 'Cidade')}
      {campo('uf', 'UF')}
      {campo('cep', 'CEP')}
      {campo('latitude', 'Latitude')}
      {campo('longitude', 'Longitude')}
      {campo('codigoIbge', 'IBGE')}
    </fieldset>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=70-2188
export function NovoPedido() {
  const navegar = useNavigate();
  const [idCliente, setIdCliente] = useState('');
  const [idCd, setIdCd] = useState('');
  const [rem, setRem] = useState<Contato>({});
  const [dest, setDest] = useState<Contato>({});
  const [remetente, setRemetente] = useState('');
  const [documentoRemetente, setDocumentoRemetente] = useState('');
  const [tipoRemetente, setTipoRemetente] = useState('J');
  const [destinatario, setDestinatario] = useState('');
  const [documentoDestinatario, setDocumentoDestinatario] = useState('');
  const [tipoDestinatario, setTipoDestinatario] = useState('J');
  const [origem, setOrigem] = useState(enderecoVazio);
  const [destino, setDestino] = useState(enderecoVazio);
  const [tomador, setTomador] = useState<'DESTINATARIO' | 'REMETENTE'>('REMETENTE');
  const [itens, setItens] = useState<ItemForm[]>([itemVazio()]);
  const [inicio, setInicio] = useState('');
  const [fim, setFim] = useState('');
  const [tipoCarga, setTipoCarga] = useState<(typeof TIPOS_CARGA)[number]>('SECA');
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);
  const apoio = useQuery({
    queryKey: ['pedido', 'apoio'],
    queryFn: async () => {
      const [clientes, centros] = await Promise.all([
        paginas<Dados<'ClienteResumo'>>('clientes'),
        paginas<Dados<'CentroView'>>('centros-distribuicao'),
      ]);
      return { clientes, centros };
    },
  });
  async function criar() {
    const janela = erroDaJanela(inicio, fim);
    if (janela) {
      setErro(janela);
      return;
    }
    if (!idCliente || !idCd || !remetente || !destinatario) {
      setErro('Informe cliente, centro, remetente e destinatário.');
      return;
    }
    setEnviando(true);
    setErro('');
    const enderecoOrigem = montarEndereco(origem);
    const enderecoDestino = montarEndereco(destino);
    const { data, response } = await api.POST('/api/v1/pedidos', {
      body: {
        idCliente: Number(idCliente),
        idCd: Number(idCd),
        tipoCarga,
        janelaEntregaInicio: paraIso(inicio),
        janelaEntregaFim: paraIso(fim),
        tomador,
        origem: enderecoOrigem,
        destino: enderecoDestino,
        remetente: {
          ...montarParte(tipoRemetente, documentoRemetente, remetente, enderecoOrigem),
          ...preenchidos(rem),
        },
        destinatario: {
          ...montarParte(tipoDestinatario, documentoDestinatario, destinatario, enderecoDestino),
          ...preenchidos(dest),
        },
        itens: itens.map(montarItem),
      },
    });
    setEnviando(false);
    if (!response.ok || !data?.id) {
      const falha = await normalizarErro(response);
      setErro(falha instanceof ErroApi ? falha.message : 'Não foi possível criar o pedido.');
      return;
    }
    await navegar(`/pedidos/${data.id}`);
  }
  if (apoio.isError) return <TelaErro mensagem="Não foi possível abrir o formulário." />;
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Novo pedido</h1>
          <p className={estilos.apoio}>Partes, endereços, carga e janela</p>
        </div>
      </header>
      <div className={estilos.grade}>
        <label>
          Cliente
          <select
            value={idCliente}
            aria-label="Cliente"
            onChange={(evento) => setIdCliente(evento.target.value)}
          >
            <option value="">Selecione</option>
            {(apoio.data?.clientes ?? []).map((item) => (
              <option key={item.id} value={item.id}>
                {item.razaoSocial}
              </option>
            ))}
          </select>
        </label>
        <label>
          Centro
          <select
            value={idCd}
            aria-label="Centro"
            onChange={(evento) => {
              const id = evento.target.value;
              setIdCd(id);
              const centro = apoio.data?.centros.find((item) => String(item.id) === id);
              if (centro?.endereco) {
                setOrigem({
                  logradouro: centro.endereco.logradouro ?? '',
                  numero: centro.endereco.numero ?? '',
                  complemento: centro.endereco.complemento ?? '',
                  bairro: centro.endereco.bairro ?? '',
                  cidade: centro.endereco.cidade ?? '',
                  uf: centro.endereco.uf ?? '',
                  cep: centro.endereco.cep ?? '',
                  latitude:
                    centro.endereco.latitude == null ? '' : String(centro.endereco.latitude),
                  longitude:
                    centro.endereco.longitude == null ? '' : String(centro.endereco.longitude),
                  codigoIbge: centro.endereco.codigoIbge ?? '',
                });
              }
            }}
          >
            <option value="">Selecione</option>
            {(apoio.data?.centros ?? []).map((item) => (
              <option key={item.id} value={item.id}>
                {item.nome}
              </option>
            ))}
          </select>
        </label>
        <label>
          Remetente
          <input
            aria-label="Remetente"
            value={remetente}
            onChange={(evento) => setRemetente(evento.target.value)}
          />
        </label>
        <label>
          Documento do remetente
          <input
            aria-label="Documento do remetente"
            value={documentoRemetente}
            onChange={(evento) => setDocumentoRemetente(evento.target.value)}
          />
        </label>
        <label>
          Tipo do remetente
          <select
            aria-label="Tipo do remetente"
            value={tipoRemetente}
            onChange={(evento) => setTipoRemetente(evento.target.value)}
          >
            <option value="J">J</option>
            <option value="F">F</option>
          </select>
        </label>
        <label>
          Destinatário
          <input
            aria-label="Destinatário"
            value={destinatario}
            onChange={(evento) => setDestinatario(evento.target.value)}
          />
        </label>
        <label>
          Documento do destinatário
          <input
            aria-label="Documento do destinatário"
            value={documentoDestinatario}
            onChange={(evento) => setDocumentoDestinatario(evento.target.value)}
          />
        </label>
        <label>
          Tipo do destinatário
          <select
            aria-label="Tipo do destinatário"
            value={tipoDestinatario}
            onChange={(evento) => setTipoDestinatario(evento.target.value)}
          >
            <option value="J">J</option>
            <option value="F">F</option>
          </select>
        </label>
      </div>
      <ContatoParte papel="remetente" valor={rem} alterar={setRem} />
      <ContatoParte papel="destinatário" valor={dest} alterar={setDest} />
      <CamposEndereco titulo="Origem" valor={origem} aoMudar={setOrigem} desabilitado={false} />
      <CamposEndereco titulo="Destino" valor={destino} aoMudar={setDestino} desabilitado={false} />
      <label>
        Responsável pelo frete
        <select
          value={tomador}
          onChange={(e) =>
            setTomador(e.target.value === 'DESTINATARIO' ? 'DESTINATARIO' : 'REMETENTE')
          }
        >
          <option value="REMETENTE">Remetente</option>
          <option value="DESTINATARIO">Destinatário</option>
        </select>
      </label>
      <h2>Itens da carga</h2>
      {itens.map((item, indice) => (
        <div key={indice} className={estilos.grade}>
          <label>
            Descrição
            <input
              aria-label={`Descrição ${indice + 1}`}
              value={item.descricao}
              onChange={(evento) => {
                const copia = [...itens];
                copia[indice] = { ...item, descricao: evento.target.value };
                setItens(copia);
              }}
            />
          </label>
          <label>
            Quantidade
            <input
              aria-label={`Quantidade ${indice + 1}`}
              value={item.quantidade}
              onChange={(evento) => {
                const copia = [...itens];
                copia[indice] = { ...item, quantidade: evento.target.value };
                setItens(copia);
              }}
            />
          </label>
          <label>
            Peso (kg)
            <input
              aria-label={`Peso ${indice + 1}`}
              value={item.pesoKg}
              onChange={(evento) => {
                const copia = [...itens];
                copia[indice] = { ...item, pesoKg: evento.target.value };
                setItens(copia);
              }}
            />
          </label>
          <label>
            Volume (m³)
            <input
              aria-label={`Volume ${indice + 1}`}
              value={item.volumeM3}
              onChange={(evento) => {
                const copia = [...itens];
                copia[indice] = { ...item, volumeM3: evento.target.value };
                setItens(copia);
              }}
            />
          </label>
          <label>
            Valor declarado
            <input
              aria-label={`Valor ${indice + 1}`}
              value={item.valorDeclarado}
              onChange={(evento) => {
                const copia = [...itens];
                copia[indice] = { ...item, valorDeclarado: evento.target.value };
                setItens(copia);
              }}
            />
          </label>
          {itens.length > 1 && (
            <button type="button" onClick={() => setItens(itens.filter((_, i) => i !== indice))}>
              Remover item {indice + 1}
            </button>
          )}
        </div>
      ))}
      <button type="button" onClick={() => setItens([...itens, itemVazio()])}>
        Adicionar item
      </button>
      <p>
        Total dos itens:{' '}
        {itens.reduce((t, i) => t + (Number(i.pesoKg) || 0), 0).toLocaleString('pt-BR')} kg ·{' '}
        {itens.reduce((t, i) => t + (Number(i.volumeM3) || 0), 0).toLocaleString('pt-BR')} m³ ·{' '}
        {itens
          .reduce((t, i) => t + (Number(i.valorDeclarado) || 0), 0)
          .toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}
      </p>
      <div className={estilos.grade}>
        <label>
          Início
          <input
            type="datetime-local"
            aria-label="Início"
            value={inicio}
            onChange={(evento) => setInicio(evento.target.value)}
          />
        </label>
        <label>
          Fim
          <input
            type="datetime-local"
            aria-label="Fim"
            aria-invalid={erro === 'A data final é anterior à inicial.'}
            value={fim}
            onChange={(evento) => setFim(evento.target.value)}
          />
        </label>
      </div>
      <div className={estilos.tipos} role="group" aria-label="Tipo de carga">
        {TIPOS_CARGA.map((tipo) => (
          <button
            key={tipo}
            type="button"
            data-acao={`pedido.tipo.${tipo}`}
            aria-pressed={tipoCarga === tipo}
            onClick={() => setTipoCarga(tipo)}
          >
            <EtiquetaCategoria texto={tipo} fundo={fundoDaCarga(tipo)} />
          </button>
        ))}
      </div>
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
      <div className={estilos.acoes}>
        <Botao acao="pedido.criar" disabled={enviando} onClick={() => void criar()}>
          Criar pedido
        </Botao>
        <Botao
          acao="pedido.cancelar-form"
          tipo="Secundário"
          onClick={() => void navegar('/pedidos')}
        >
          Cancelar
        </Botao>
      </div>
    </section>
  );
}

function Trecho({ id }: { id: string }) {
  const q = useQuery({
    queryKey: ['pedido', id],
    queryFn: () => executar<Dados<'PedidoView'>>('pedidos/' + id),
    staleTime: 30000,
    retry: false,
  });
  return q.data ? (
    <>
      {q.data.origem?.cidade} → {q.data.destino?.cidade}
    </>
  ) : q.isError ? (
    'Ver detalhes'
  ) : (
    '…'
  );
}
