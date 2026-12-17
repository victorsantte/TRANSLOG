import { ContatoParte, lerContato } from './ContatoParte';
import { Acao, Campo } from './Acao';
import { executar } from './operacoes';
import { usePode } from '../auth/pode';
import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, normalizarErro } from '../api/cliente';
import { Botao } from '../componentes/Botao';
import { ChipEstado } from '../componentes/ChipEstado';
import { EtiquetaCategoria } from '../componentes/Pecas';
import { FaixaAlerta } from '../componentes/Pecas';
import { ItemLinhaTempo } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { formatarData, formatarDataHora } from './comercial';
import {
  ROTULO_PEDIDO,
  antesDeEmRota,
  enderecoDoView,
  erroDaJanela,
  montarEndereco,
  montarItem,
  montarParte,
  motivoDaAcao,
  paraIso,
  textoCampo,
  passosDaLinha,
  type ItemForm,
} from './operacao';
import { TelaErro } from './Erro';
import estilos from './Cadastro.module.css';

function fundoDaCarga(tipo: string): 'Concreto' | 'Aço' | 'Concreto escuro' {
  if (tipo === 'REFRIGERADA') return 'Aço';
  if (tipo === 'PERIGOSA') return 'Concreto escuro';
  return 'Concreto';
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=70-2556
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=70-2912
export function Pedido() {
  const registrar = usePode('OCORRENCIA_REGISTRAR');
  const { id = '' } = useParams();
  const navegar = useNavigate();
  const cache = useQueryClient();
  const [editando, setEditando] = useState(false);
  const [erro, setErro] = useState('');
  const [confirmar, setConfirmar] = useState(false);
  const pedido = useQuery({
    queryKey: ['pedido', id],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/pedidos/{id}', {
        params: { path: { id } },
      });
      if (!response.ok || !data) throw new Error('pedido');
      return data;
    },
  });
  const trilha = useQuery({
    queryKey: ['pedido', id, 'rastreamento'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/pedidos/{pedidoId}/rastreamento', {
        params: { path: { pedidoId: id } },
      });
      if (!response.ok || !data) return [];
      return data;
    },
  });
  if (pedido.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando o pedido." />;
  }
  if (pedido.isError) return <TelaErro mensagem="Não foi possível abrir o pedido." />;
  const item = pedido.data;
  const numero = item.numeroPedido ?? id;
  const motivoEditar = motivoDaAcao(item.status, numero, 'editado');
  const motivoCancelar = motivoDaAcao(item.status, numero, 'cancelado');
  const bloqueado = !antesDeEmRota(item.status);
  async function salvar(formulario: HTMLFormElement) {
    if (item.tomador && !['REMETENTE', 'DESTINATARIO'].includes(item.tomador)) {
      setErro('Este pedido possui tomador externo. Seus dados foram preservados.');
      return;
    }
    const dados = new FormData(formulario);
    const inicio = textoCampo(dados.get('inicio'));
    const fim = textoCampo(dados.get('fim'));
    const janela = erroDaJanela(inicio, fim);
    if (janela) {
      setErro(janela);
      return;
    }
    const origem = montarEndereco({
      logradouro: textoCampo(dados.get('origem.logradouro')),
      numero: textoCampo(dados.get('origem.numero')),
      complemento: textoCampo(dados.get('origem.complemento')),
      bairro: textoCampo(dados.get('origem.bairro')),
      cidade: textoCampo(dados.get('origem.cidade')),
      uf: textoCampo(dados.get('origem.uf')),
      cep: textoCampo(dados.get('origem.cep')),
      latitude: textoCampo(dados.get('origem.latitude')),
      longitude: textoCampo(dados.get('origem.longitude')),
      codigoIbge: textoCampo(dados.get('origem.codigoIbge')),
    });
    const destino = montarEndereco({
      logradouro: textoCampo(dados.get('destino.logradouro')),
      numero: textoCampo(dados.get('destino.numero')),
      complemento: textoCampo(dados.get('destino.complemento')),
      bairro: textoCampo(dados.get('destino.bairro')),
      cidade: textoCampo(dados.get('destino.cidade')),
      uf: textoCampo(dados.get('destino.uf')),
      cep: textoCampo(dados.get('destino.cep')),
      latitude: textoCampo(dados.get('destino.latitude')),
      longitude: textoCampo(dados.get('destino.longitude')),
      codigoIbge: textoCampo(dados.get('destino.codigoIbge')),
    });
    const cargas: ItemForm[] = dados.getAll('descricao').map((_, i) => ({
      descricao: textoCampo(dados.getAll('descricao')[i]),
      quantidade: textoCampo(dados.getAll('quantidade')[i]),
      pesoKg: textoCampo(dados.getAll('pesoKg')[i]),
      volumeM3: textoCampo(dados.getAll('volumeM3')[i]),
      valorDeclarado: textoCampo(dados.getAll('valorDeclarado')[i]),
    }));
    const { response } = await api.PUT('/api/v1/pedidos/{id}', {
      params: { path: { id } },
      body: {
        tipoCarga: item.tipoCarga ?? 'SECA',
        janelaEntregaInicio: paraIso(inicio),
        janelaEntregaFim: paraIso(fim),
        tomador: item.tomador ?? 'REMETENTE',
        origem,
        destino,
        remetente: {
          ...montarParte(
            item.remetente?.tipoPessoa ?? 'J',
            item.remetente?.documento ?? '',
            item.remetente?.nome ?? '',
            origem,
          ),
          ...lerContato(dados, 'remetente'),
        },
        destinatario: {
          ...montarParte(
            item.destinatario?.tipoPessoa ?? 'J',
            item.destinatario?.documento ?? '',
            item.destinatario?.nome ?? '',
            destino,
          ),
          ...lerContato(dados, 'destinatário'),
        },
        itens: cargas.map(montarItem),
      },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      return;
    }
    setEditando(false);
    setErro('');
    await cache.invalidateQueries({ queryKey: ['pedido', id] });
  }
  async function cancelar() {
    const { response } = await api.POST('/api/v1/pedidos/{id}/cancelar', {
      params: { path: { id } },
    });
    if (!response.ok) {
      setErro((await normalizarErro(response)).message);
      setConfirmar(false);
      return;
    }
    await cache.invalidateQueries({ queryKey: ['pedido', id] });
    await navegar('/pedidos');
  }

  const origemInicial = enderecoDoView(item.origem);
  const destinoInicial = enderecoDoView(item.destino);
  const passos = passosDaLinha(item.status);
  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Pedido</h1>
          <p className={estilos.apoio}>
            {numero}
            {item.remetente?.nome ? ` · ${item.remetente.nome}` : ''}
          </p>
        </div>
        <div className={estilos.acoes}>
          <Botao
            acao="pedido.editar"
            tipo="Secundário"
            disabled={bloqueado || editando}
            title={motivoEditar ?? undefined}
            onClick={() => setEditando(true)}
          >
            Editar
          </Botao>
          <Botao
            acao="pedido.cancelar"
            tipo="Perigo"
            disabled={Boolean(motivoCancelar)}
            title={motivoCancelar ?? undefined}
            onClick={() => setConfirmar(true)}
          >
            Cancelar
          </Botao>
        </div>
      </header>
      <Link to="/pedidos" data-acao="pedido.voltar">
        Pedidos
      </Link>
      {item.status ? <ChipEstado dominio="Pedido" estado={ROTULO_PEDIDO[item.status]} /> : null}
      {bloqueado ? <p>Edição e cancelamento só são permitidos antes de Em rota.</p> : null}
      {item.status === 'EM_ROTA' ? (
        <FaixaAlerta
          nivel="Info"
          mostrarTitulo={false}
          mensagem="Pedido em rota: este campo não pode mais ser alterado"
        />
      ) : null}
      {motivoEditar && item.status !== 'EM_ROTA' ? <p>{motivoEditar}</p> : null}
      <p>
        Remetente: {item.remetente?.nome ?? 'indisponível'}. Destinatário:{' '}
        {item.destinatario?.nome ?? 'indisponível'}.
      </p>
      <form
        className={estilos.pagina}
        onSubmit={(evento) => {
          evento.preventDefault();
          void salvar(evento.currentTarget);
        }}
      >
        <ContatoParte papel="remetente" valor={item.remetente} desabilitado={!editando} />
        <ContatoParte papel="destinatário" valor={item.destinatario} desabilitado={!editando} />
        <CamposNomeados
          prefixo="origem"
          titulo="Origem"
          valor={origemInicial}
          desabilitado={!editando}
        />
        <CamposNomeados
          prefixo="destino"
          titulo="Destino"
          valor={destinoInicial}
          desabilitado={!editando}
        />
        <div className={estilos.grade}>
          {item.itens?.map((primeiro, indice) => (
            <fieldset key={indice}>
              <legend>Item {indice + 1}</legend>
              <label>
                Descrição
                <input
                  name="descricao"
                  aria-label="Item"
                  defaultValue={
                    typeof primeiro === 'object' && 'descricao' in primeiro
                      ? primeiro.descricao
                      : ''
                  }
                  disabled={!editando}
                />
              </label>
              <label>
                Quantidade
                <input
                  name="quantidade"
                  aria-label="Quantidade"
                  defaultValue={
                    typeof primeiro === 'object' && 'quantidade' in primeiro
                      ? primeiro.quantidade
                      : ''
                  }
                  disabled={!editando}
                />
              </label>
              <label>
                Peso (kg)
                <input
                  name="pesoKg"
                  aria-label="Peso"
                  defaultValue={
                    typeof primeiro === 'object' && 'pesoKg' in primeiro ? primeiro.pesoKg : ''
                  }
                  disabled={!editando}
                />
              </label>
              <label>
                Volume (m³)
                <input
                  name="volumeM3"
                  aria-label="Volume"
                  defaultValue={
                    typeof primeiro === 'object' && 'volumeM3' in primeiro ? primeiro.volumeM3 : ''
                  }
                  disabled={!editando}
                />
              </label>
              <label>
                Valor declarado
                <input
                  name="valorDeclarado"
                  aria-label="Valor declarado"
                  defaultValue={
                    typeof primeiro === 'object' && 'valorDeclarado' in primeiro
                      ? primeiro.valorDeclarado
                      : ''
                  }
                  disabled={!editando}
                />
              </label>
            </fieldset>
          ))}
          <label>
            Início
            <input
              type="datetime-local"
              name="inicio"
              aria-label="Início da janela"
              defaultValue={
                item.janelaEntregaInicio
                  ? new Date(
                      new Date(item.janelaEntregaInicio).getTime() -
                        new Date(item.janelaEntregaInicio).getTimezoneOffset() * 60000,
                    )
                      .toISOString()
                      .slice(0, 16)
                  : ''
              }
              disabled={!editando}
            />
          </label>
          <label>
            Fim
            <input
              type="datetime-local"
              name="fim"
              aria-label="Fim da janela"
              defaultValue={
                item.janelaEntregaFim
                  ? new Date(
                      new Date(item.janelaEntregaFim).getTime() -
                        new Date(item.janelaEntregaFim).getTimezoneOffset() * 60000,
                    )
                      .toISOString()
                      .slice(0, 16)
                  : ''
              }
              disabled={!editando}
            />
          </label>
        </div>
        {editando ? (
          <Botao acao="pedido.salvar" type="submit">
            Salvar
          </Botao>
        ) : null}
      </form>
      <p>
        Janela {formatarData(item.janelaEntregaInicio)} – {formatarData(item.janelaEntregaFim)}{' '}
        {item.tipoCarga ? (
          <EtiquetaCategoria texto={item.tipoCarga} fundo={fundoDaCarga(item.tipoCarga)} />
        ) : null}
      </p>
      {registrar && item.status === 'EM_ROTA' && (
        <Acao
          titulo="Registrar ocorrência"
          confirmar="Confirmar o registro para este pedido?"
          salvar={(d) =>
            executar('pedidos/' + id + '/ocorrencias', 'POST', {
              tipo: d.get('tipo'),
              descricao: d.get('descricao'),
            })
          }
        >
          <Campo
            nome="tipo"
            label="Ocorrência"
            opcoes={[
              ['ATRASO', 'Atraso'],
              ['AVARIA', 'Avaria'],
              ['DEVOLUCAO', 'Devolução'],
              ['ENTREGUE', 'Entrega confirmada'],
            ]}
          />
          <Campo nome="descricao" label="Descrição" />
        </Acao>
      )}
      <h2>Linha do tempo</h2>
      {passos.map((passo, indice) => (
        <ItemLinhaTempo
          key={passo.titulo}
          data={indice === 0 ? formatarDataHora(item.dataCriacao) : '—'}
          titulo={passo.titulo}
          descricao=""
          estado={passo.estado}
          mostrarConector={indice < passos.length - 1}
        />
      ))}
      {(trilha.data ?? []).map((evento) => (
        <ItemLinhaTempo
          key={evento.id}
          data={formatarDataHora(evento.dataEvento)}
          titulo={evento.statusNovo ?? evento.tipoEvento ?? 'Evento'}
          descricao={evento.descricao ?? ''}
          estado="Concluído"
          mostrarConector={false}
        />
      ))}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
      {confirmar ? (
        <div className={estilos.acoes}>
          <p>Cancelar este pedido?</p>
          <Botao acao="pedido.confirmar-cancelamento" tipo="Perigo" onClick={() => void cancelar()}>
            Confirmar
          </Botao>
          <Botao acao="pedido.desistir" tipo="Secundário" onClick={() => setConfirmar(false)}>
            Voltar
          </Botao>
        </div>
      ) : null}
    </section>
  );
}

function CamposNomeados({
  prefixo,
  titulo,
  valor,
  desabilitado,
}: {
  prefixo: string;
  titulo: string;
  valor: ReturnType<typeof enderecoDoView>;
  desabilitado: boolean;
}) {
  return (
    <fieldset className={estilos.grade} disabled={desabilitado}>
      <legend>{titulo}</legend>
      {(
        [
          ['logradouro', 'Logradouro'],
          ['numero', 'Número'],
          ['complemento', 'Complemento'],
          ['bairro', 'Bairro'],
          ['cidade', 'Cidade'],
          ['uf', 'UF'],
          ['cep', 'CEP'],
          ['latitude', 'Latitude'],
          ['longitude', 'Longitude'],
          ['codigoIbge', 'IBGE'],
        ] as const
      ).map(([chave, rotulo]) => (
        <label key={chave}>
          {rotulo}
          <input
            name={`${prefixo}.${chave}`}
            aria-label={`${titulo} ${rotulo}`}
            defaultValue={valor[chave]}
            disabled={desabilitado}
          />
        </label>
      ))}
    </fieldset>
  );
}
