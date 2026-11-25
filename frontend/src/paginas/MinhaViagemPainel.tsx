import { useState } from 'react';
import { ChipEstado } from '../componentes/ChipEstado';
import { EstadoVazio } from '../componentes/EstadoVazio';
import { EstadoTabela } from '../componentes/Tabela';
import { TelaErro } from './Erro';
import { rotuloStatus } from './statusViagem';
import estilos from './MinhaViagem.module.css';

export type EntregaVista = {
  pedidoId: string;
  numero: string;
  destinatario: string;
  endereco: string;
  pendente: boolean;
};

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
      onConfirmar: (pedidoId: string) => void;
      onProblema: (pedidoId: string, descricao: string) => void;
    };

const MOTIVO_INICIAR =
  'Iniciar a viagem usa POST /viagens/{id}/iniciar, que exige VIAGEM_GERENCIAR. Só o Operacional tem essa permissão.';

function motivoAcao(status: string): string {
  if (status === 'EM_ROTA') return '';
  if (status === 'PLANEJADA') return 'A confirmação e o problema só valem com a viagem em rota.';
  if (status === 'CONCLUIDA') return 'A viagem já foi concluída.';
  if (status === 'CANCELADA') return 'A viagem foi cancelada.';
  return 'Esta ação não vale para o status atual.';
}

export function MinhaViagemPainel({ modelo }: { modelo: ModeloViagem }) {
  const [problemaDe, setProblemaDe] = useState<string | null>(null);
  const [descricao, setDescricao] = useState('');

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
  if (modelo.tipo === 'erro') return <TelaErro mensagem="Não foi possível abrir a sua viagem." />;

  const emRota = modelo.status === 'EM_ROTA';
  const motivo = motivoAcao(modelo.status);
  const rotulo = rotuloStatus(modelo.status);

  return (
    <section className={estilos.pagina}>
      <header>
        <h1>Minha viagem</h1>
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
              onClick={() => {
                setProblemaDe(entrega.pedidoId);
                setDescricao('');
              }}
            >
              Registrar problema
            </button>
            {problemaDe === entrega.pedidoId ? (
              <form
                onSubmit={(evento) => {
                  evento.preventDefault();
                  modelo.onProblema(entrega.pedidoId, descricao);
                  setProblemaDe(null);
                }}
              >
                <label>
                  Descrição
                  <textarea
                    value={descricao}
                    onChange={(evento) => setDescricao(evento.target.value)}
                    required
                  />
                </label>
                <button type="submit" data-acao={`entrega.problema.enviar.${entrega.pedidoId}`}>
                  Enviar problema
                </button>
              </form>
            ) : null}
          </li>
        ))}
      </ul>
    </section>
  );
}
