import { ConferenciaFiscal } from './ConferenciaFiscal';
import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { URL_API, api, normalizarErro } from '../api/cliente';
import { lerToken } from '../api/sessao';
import { Botao } from '../componentes/Botao';
import { Chip } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { Modal } from '../componentes/Modal';
import { EstadoTabela } from '../componentes/Tabela';
import { formatarData, formatarMoeda } from './comercial';
import { LinhaCargaPartes } from './LinhaCargaPartes';
import {
  fraseFixa,
  frasesDoDetail,
  pendenciasDoAviso,
  temAvisoDeFrete,
  versaoParaExibir,
} from './regrasEspelho';
import type { components } from '../api/schema';
import estilos from './Cadastro.module.css';

type EspelhoView = components['schemas']['EspelhoView'];

const MOTIVO_VIAGEM_CANCELADA = 'Viagem cancelada — espelho fiscal não pode ser gerado';
const MOTIVO_CONCLUIDO = 'Documento concluído, não pode ser substituído';

const ROTULO_OK: Record<'ciot' | 'vale' | 'placa' | 'motorista', string> = {
  ciot: 'CIOT registrado',
  vale: 'Vale-pedágio registrado',
  placa: 'Veículo conferido',
  motorista: 'Motorista conferido',
};

function LinhaFixa({
  linha,
  frases,
}: {
  linha: 'ciot' | 'vale' | 'placa' | 'motorista';
  frases: readonly string[];
}) {
  const falta = fraseFixa(frases, linha);
  return (
    <p>
      <Icone nome={falta ? 'alerta' : 'check'} /> {falta ?? ROTULO_OK[linha]}
    </p>
  );
}

function Gerado({ espelho, aoBaixar }: { espelho: EspelhoView; aoBaixar: () => void }) {
  const dados = espelho.dados;
  const pendencias = pendenciasDoAviso(espelho);
  return (
    <div>
      <p>
        Versão {espelho.versao ?? '—'} · {espelho.status ?? '—'} · gerado em{' '}
        {formatarData(espelho.dataGeracao)}
      </p>
      {espelho.status === 'CANCELADO' ? (
        <Chip texto="Cancelado" tom="neutro" icone={<Icone nome="x" />} />
      ) : null}
      <p>
        {dados?.viagem ?? '—'} · {dados?.placaVeiculo ?? '—'} · {dados?.motorista ?? '—'}
      </p>
      <p>Distância prevista {dados?.distanciaPrevistaKm ?? '—'} km</p>
      {dados?.ciot ? (
        <p>
          CIOT {dados.ciot.numero ?? '—'} · {formatarMoeda(dados.ciot.valor)}
        </p>
      ) : null}
      {(dados?.valesPedagio ?? []).map((vale) => (
        <p key={`${vale.numero}-${vale.valor}`}>
          Vale {vale.numero ?? '—'} · {formatarMoeda(vale.valor)}
        </p>
      ))}
      {(dados?.pedidos ?? []).map((pedido) => (
        <p key={pedido.numero}>
          Pedido {pedido.numero ?? '—'} · frete {formatarMoeda(pedido.valorFrete)}
        </p>
      ))}
      {temAvisoDeFrete(pendencias) ? <p>Falta conferir o valor do frete</p> : null}
      {espelho.id ? (
        <Botao acao="fiscal.espelho.baixar" onClick={aoBaixar}>
          Baixar checklist em PDF
        </Botao>
      ) : null}
    </div>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-5270
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=82-5568
export function EspelhoFiscal() {
  const { viagemId = '' } = useParams();
  const [gerando, setGerando] = useState(false);
  const [confirmar, setConfirmar] = useState(false);
  const [sessao, setSessao] = useState<EspelhoView | null | undefined>(undefined);
  const [bloqueio, setBloqueio] = useState<string[] | null>(null);
  const [erro, setErro] = useState('');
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
  const carregados = useQuery({
    queryKey: ['espelho-fiscal', viagemId],
    enabled: Boolean(viagemId),
    queryFn: async () => {
      const lista = await api.GET('/api/v1/viagens/{viagemId}/espelhos-fiscais', {
        params: { path: { viagemId } },
      });
      if (!lista.response.ok || !lista.data) throw new Error('espelhos');
      const escolhido = versaoParaExibir(lista.data);
      if (!escolhido?.id) return null;
      const detalhe = await api.GET('/api/v1/espelhos-fiscais/{id}', {
        params: { path: { id: escolhido.id } },
      });
      if (!detalhe.response.ok || !detalhe.data) throw new Error('espelho');
      return detalhe.data;
    },
  });
  const espelho = sessao !== undefined ? sessao : (carregados.data ?? null);

  async function gerar(substituindo: boolean) {
    setConfirmar(false);
    setErro('');
    setGerando(true);
    const { data, response } = await api.POST('/api/v1/viagens/{viagemId}/espelho-fiscal', {
      params: { path: { viagemId } },
    });
    setGerando(false);
    if (response.status === 201 && data) {
      setSessao(data);
      setBloqueio(null);
      return;
    }
    const falha = await normalizarErro(response);
    if (substituindo) {
      setErro(falha.message);
      return;
    }
    const frases = response.status === 422 ? frasesDoDetail(falha.message) : null;
    if (frases) {
      setSessao(null);
      setBloqueio(frases);
      return;
    }
    setErro(falha.message);
  }

  async function baixar() {
    if (!espelho?.id) return;
    setErro('');
    const resposta = await fetch(`${URL_API}/api/v1/espelhos-fiscais/${espelho.id}/pdf`, {
      headers: { Authorization: `Bearer ${lerToken() ?? ''}` },
    });
    if (!resposta.ok) {
      setErro((await normalizarErro(resposta)).message);
      return;
    }
    const url = URL.createObjectURL(await resposta.blob());
    const link = document.createElement('a');
    link.href = url;
    link.download = `espelho-${espelho.versao ?? 'fiscal'}.pdf`;
    link.click();
    URL.revokeObjectURL(url);
  }

  if (viagem.isPending || carregados.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando a viagem." />;
  }
  if (viagem.isError) return <p role="alert">Não foi possível abrir a viagem.</p>;
  if (carregados.isError) return <p role="alert">Não foi possível abrir o espelho fiscal.</p>;

  const viagemCancelada = viagem.data.status === 'CANCELADA';
  const motivoNovaVersao = viagemCancelada
    ? MOTIVO_VIAGEM_CANCELADA
    : viagem.data.status !== 'PLANEJADA'
      ? 'Novas versões exigem uma viagem planejada.'
      : espelho?.status === 'CONCLUIDO'
        ? MOTIVO_CONCLUIDO
        : null;

  return (
    <section className={estilos.pagina}>
      <header className={estilos.cabeca}>
        <div>
          <h1>Espelho fiscal</h1>
          <p className={estilos.apoio}>
            {viagem.data.codigoViagem ?? '—'} · {viagem.data.veiculo?.placa ?? '—'}
          </p>
        </div>
      </header>
      <Link to={`/viagens/${viagemId}`}>Ver viagem</Link>
      {espelho ? <Gerado espelho={espelho} aoBaixar={() => void baixar()} /> : null}
      {!espelho && !bloqueio ? <p>Nenhum espelho fiscal disponível para esta viagem</p> : null}
      {bloqueio ? (
        <div>
          <LinhaFixa linha="ciot" frases={bloqueio} />
          <LinhaFixa linha="vale" frases={bloqueio} />
          <LinhaFixa linha="placa" frases={bloqueio} />
          <LinhaFixa linha="motorista" frases={bloqueio} />
          <LinhaCargaPartes frases={bloqueio} />
        </div>
      ) : null}
      {erro ? (
        <p className={estilos.erro} role="alert">
          {erro}
        </p>
      ) : null}
      {espelho ? (
        <div>
          <Botao
            acao="fiscal.espelho.nova"
            disabled={gerando || motivoNovaVersao !== null}
            onClick={() => setConfirmar(true)}
          >
            Gerar nova versão
          </Botao>
          {motivoNovaVersao ? <p>{motivoNovaVersao}</p> : null}
        </div>
      ) : (
        <div>
          <Botao
            acao="fiscal.espelho.gerar"
            disabled={gerando || viagem.data.status !== 'PLANEJADA'}
            onClick={() => void gerar(false)}
          >
            Gerar espelho fiscal
          </Botao>
          {viagemCancelada ? <p>{MOTIVO_VIAGEM_CANCELADA}</p> : null}
        </div>
      )}
      <ConferenciaFiscal id={viagemId} dados={espelho?.dados} />
      {gerando ? <p>Gerando o espelho.</p> : null}
      <Modal
        tipo="Confirmação"
        titulo="Gerar nova versão"
        aberto={confirmar}
        aoFechar={() => setConfirmar(false)}
      >
        <p>Isso vai gerar uma nova versão e substituir a atual. Confirmar?</p>
        <Botao acao="fiscal.espelho.confirmar-nova" onClick={() => void gerar(true)}>
          Confirmar
        </Botao>
        <Botao
          acao="fiscal.espelho.cancelar-nova"
          tipo="Secundário"
          onClick={() => setConfirmar(false)}
        >
          Cancelar
        </Botao>
      </Modal>
    </section>
  );
}
