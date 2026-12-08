import { useState } from 'react';
import { ChipEstado } from '../componentes/ChipEstado';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoVazio } from '../componentes/EstadoVazio';
import { EstadoTabela } from '../componentes/Tabela';
import { TelaErro } from './Erro';
import { formatarDataHora } from './comercial';
import { rotuloStatus } from './statusViagem';
import estilos from './MinhaViagem.module.css';

const NUMERO_COORDENADA = new Intl.NumberFormat('pt-BR', {
  minimumFractionDigits: 5,
  maximumFractionDigits: 5,
});

function coordenada(valor: number): string {
  return NUMERO_COORDENADA.format(valor);
}

export type TipoProblema = 'AVARIA' | 'ATRASO' | 'DEVOLUCAO';

const TIPOS_PROBLEMA: { valor: TipoProblema; rotulo: string }[] = [
  { valor: 'AVARIA', rotulo: 'Avaria' },
  { valor: 'ATRASO', rotulo: 'Atraso' },
  { valor: 'DEVOLUCAO', rotulo: 'Devolução' },
];

export type EntregaVista = {
  pedidoId: string;
  numero: string;
  destinatario: string;
  endereco: string;
  pendente: boolean;
};

export type PosicaoVista = {
  id: string;
  capturadoEm: string;
  latitude: number;
  longitude: number;
};

export type TrilhaVista =
  { tipo: 'carregando' } | { tipo: 'indisponivel' } | { tipo: 'ok'; posicoes: PosicaoVista[] };

export type ModeloViagem =
  | { tipo: 'carregando' }
  | { tipo: 'rede'; onTentar: () => void }
  | { tipo: 'vazia' }
  | { tipo: 'erro' }
  | {
      tipo: 'viagem';
      codigo: string;
      status: string;
      entregas: EntregaVista[];
      trilha: TrilhaVista;
      onConfirmar: (pedidoId: string) => void;
      onAbrir?: (pedidoId: string) => void;
      onProblema: (pedidoId: string, descricao: string, tipo: TipoProblema) => Promise<number>;
      onFotoProblema: (
        ocorrenciaId: number,
        arquivo: File,
        nome: string,
        documento: string,
      ) => Promise<void>;
    };

const TEXTO_FOTO_PROBLEMA = 'Ocorrência registrada. A foto não foi enviada.';

const MOTIVO_INICIAR =
  'Iniciar a viagem usa POST /viagens/{id}/iniciar, que exige VIAGEM_GERENCIAR. Só o Operacional tem essa permissão.';

function motivoAcao(status: string): string {
  if (status === 'EM_ROTA') return '';
  if (status === 'PLANEJADA') return 'A confirmação e o problema só valem com a viagem em rota.';
  if (status === 'CONCLUIDA') return 'A viagem já foi concluída.';
  if (status === 'CANCELADA') return 'A viagem foi cancelada.';
  return 'Esta ação não vale para o status atual.';
}

export function FormularioProblema({
  pedidoId,
  onProblema,
  onFoto,
  onFechar,
}: {
  pedidoId: string;
  onProblema: (pedidoId: string, descricao: string, tipo: TipoProblema) => Promise<number>;
  onFoto: (ocorrenciaId: number, arquivo: File, nome: string, documento: string) => Promise<void>;
  onFechar: () => void;
}) {
  const [tipoProblema, setTipoProblema] = useState<TipoProblema>('AVARIA');
  const [descricao, setDescricao] = useState('');
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [nome, setNome] = useState('');
  const [documento, setDocumento] = useState('');
  const [ocorrenciaId, setOcorrenciaId] = useState<number | null>(null);
  const [falhaRegistro, setFalhaRegistro] = useState(false);
  const [falhaFoto, setFalhaFoto] = useState(false);

  async function enviar() {
    setFalhaRegistro(false);
    setFalhaFoto(false);
    let id = ocorrenciaId;
    if (id == null) {
      try {
        id = await onProblema(pedidoId, descricao, tipoProblema);
        setOcorrenciaId(id);
      } catch {
        setFalhaRegistro(true);
        return;
      }
    }
    if (arquivo) {
      try {
        await onFoto(id, arquivo, nome, documento);
      } catch {
        setFalhaFoto(true);
        return;
      }
    }
    onFechar();
  }

  return (
    <form
      onSubmit={(evento) => {
        evento.preventDefault();
        void enviar();
      }}
    >
      <fieldset>
        <legend>Tipo</legend>
        {TIPOS_PROBLEMA.map((item) => (
          <label key={item.valor}>
            <input
              type="radio"
              name={`tipo-${pedidoId}`}
              value={item.valor}
              checked={tipoProblema === item.valor}
              onChange={() => setTipoProblema(item.valor)}
            />
            {item.rotulo}
          </label>
        ))}
      </fieldset>
      <label>
        Descrição
        <textarea
          value={descricao}
          onChange={(evento) => setDescricao(evento.target.value)}
          required
        />
      </label>
      <label>
        Adicionar foto
        <input
          type="file"
          accept="image/jpeg,image/png,application/pdf"
          data-acao={`entrega.problema.foto.${pedidoId}`}
          onChange={(evento) => setArquivo(evento.target.files?.[0] ?? null)}
        />
      </label>
      {arquivo ? (
        <>
          <label>
            Nome de quem recebeu
            <input
              value={nome}
              required
              data-acao={`entrega.problema.nome.${pedidoId}`}
              onChange={(evento) => setNome(evento.target.value)}
            />
          </label>
          <label>
            Documento de quem recebeu
            <input
              value={documento}
              required
              data-acao={`entrega.problema.documento.${pedidoId}`}
              onChange={(evento) => setDocumento(evento.target.value)}
            />
          </label>
        </>
      ) : null}
      {falhaRegistro ? (
        <>
          <FaixaAlerta
            nivel="Crítico"
            titulo="Nada foi enviado"
            mensagem="O registro do problema falhou."
          />
          <button
            type="button"
            data-acao={`entrega.problema.tentar.${pedidoId}`}
            onClick={() => void enviar()}
          >
            Tentar de novo
          </button>
        </>
      ) : null}
      {falhaFoto ? (
        <>
          <FaixaAlerta nivel="Atenção" mostrarTitulo={false} mensagem={TEXTO_FOTO_PROBLEMA} />
          <button
            type="button"
            data-acao={`entrega.problema.foto.novamente.${pedidoId}`}
            onClick={() => void enviar()}
          >
            Enviar foto de novo
          </button>
          <button
            type="button"
            data-acao={`entrega.problema.foto.pular.${pedidoId}`}
            onClick={onFechar}
          >
            Continuar sem foto
          </button>
        </>
      ) : null}
      <button type="submit" data-acao={`entrega.problema.enviar.${pedidoId}`}>
        Enviar problema
      </button>
    </form>
  );
}

export function MinhaViagemPainel({ modelo }: { modelo: ModeloViagem }) {
  const [problemaDe, setProblemaDe] = useState<string | null>(null);

  function abrirProblema(pedidoId: string) {
    setProblemaDe(pedidoId);
  }

  if (modelo.tipo === 'carregando') {
    return (
      <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando a sua viagem." />
    );
  }
  if (modelo.tipo === 'rede') {
    return (
      <section className={estilos.pagina}>
        <h1>Sem conexão</h1>
        <p>Não foi possível falar com a API. Tente de novo quando a rede voltar.</p>
        <button type="button" data-acao="viagem.tentar" onClick={modelo.onTentar}>
          Tentar de novo
        </button>
      </section>
    );
  }
  if (modelo.tipo === 'vazia') {
    return (
      <EstadoVazio
        icone="caminhao"
        titulo="Nenhuma viagem"
        descricao="Não há viagem em andamento para você."
      />
    );
  }
  if (modelo.tipo === 'erro') {
    return <TelaErro mensagem="Não foi possível abrir a sua viagem." classeBotao={estilos.toque} />;
  }

  const emRota = modelo.status === 'EM_ROTA';
  const motivo = motivoAcao(modelo.status);
  const rotulo = rotuloStatus(modelo.status);

  return (
    <section className={estilos.pagina}>
      <header>
        <h1>{problemaDe ? 'Registrar problema' : 'Minha viagem'}</h1>
        <p>{modelo.codigo}</p>
        <ChipEstado dominio="Viagem" estado={rotulo} />
      </header>
      <p>{MOTIVO_INICIAR}</p>
      <button type="button" data-acao="viagem.iniciar" disabled title={MOTIVO_INICIAR}>
        Iniciar viagem
      </button>
      {motivo ? <p>{motivo}</p> : null}
      <ul className={estilos.lista}>
        {modelo.entregas.map((entrega) => (
          <li key={entrega.pedidoId}>
            <h2>{entrega.numero}</h2>
            <p>{entrega.destinatario}</p>
            <p>{entrega.endereco}</p>
            {modelo.onAbrir ? (
              <button
                type="button"
                data-acao={`entrega.abrir.${entrega.pedidoId}`}
                onClick={() => modelo.onAbrir?.(entrega.pedidoId)}
              >
                Ver entrega
              </button>
            ) : null}
            <button
              type="button"
              data-acao={`entrega.confirmar.${entrega.pedidoId}`}
              disabled={!emRota || !entrega.pendente}
              title={motivo || undefined}
              onClick={() => modelo.onConfirmar(entrega.pedidoId)}
            >
              Confirmar entrega
            </button>
            <button
              type="button"
              data-acao={`entrega.problema.${entrega.pedidoId}`}
              disabled={!emRota || !entrega.pendente}
              title={motivo || undefined}
              onClick={() => abrirProblema(entrega.pedidoId)}
            >
              Registrar problema
            </button>
            {problemaDe === entrega.pedidoId ? (
              <FormularioProblema
                pedidoId={entrega.pedidoId}
                onProblema={modelo.onProblema}
                onFoto={modelo.onFotoProblema}
                onFechar={() => setProblemaDe(null)}
              />
            ) : null}
          </li>
        ))}
      </ul>
      <section aria-labelledby="trilha-titulo">
        <h2 id="trilha-titulo">Últimas posições</h2>
        {modelo.trilha.tipo === 'carregando' ? <p>Carregando as posições.</p> : null}
        {modelo.trilha.tipo === 'indisponivel' ? (
          <p>Não foi possível carregar as posições.</p>
        ) : null}
        {modelo.trilha.tipo === 'ok' && modelo.trilha.posicoes.length === 0 ? (
          <p>Nenhuma posição registrada nesta viagem ainda.</p>
        ) : null}
        {modelo.trilha.tipo === 'ok' && modelo.trilha.posicoes.length > 0 ? (
          <ul className={estilos.lista}>
            {modelo.trilha.posicoes.map((posicao) => (
              <li key={posicao.id} data-trilha="posicao">
                <p>{formatarDataHora(posicao.capturadoEm)}</p>
                <p>{`${coordenada(posicao.latitude)}, ${coordenada(posicao.longitude)}`}</p>
              </li>
            ))}
          </ul>
        ) : null}
      </section>
    </section>
  );
}
