import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api, URL_API } from '../api/cliente';
import { lerToken } from '../api/sessao';
import { Botao } from '../componentes/Botao';
import { FaixaAlerta } from '../componentes/Pecas';
import { EstadoTabela } from '../componentes/Tabela';
import { formatarDataHora } from './comercial';
import { FormularioProblema } from './MinhaViagemPainel';
import { useAcoesProblema } from './problemaMotorista';
import { outrasPendentes } from './regrasEntrega';
import { TelaErro } from './Erro';
import estilos from './MinhaViagem.module.css';

const TEXTO_FOTO = 'Entrega registrada. A foto não foi enviada.';

type Entrega = {
  pedidoId?: string;
  numero?: string;
  pendente?: boolean;
  destinatario?: string;
  latitude?: number;
  longitude?: number;
  endereco?: {
    logradouro?: string;
    numero?: string;
    cidade?: string;
    uf?: string;
    cep?: string;
  };
  janelaEntrega?: { inicio?: string; fim?: string };
};

function cepDe(cep: string | undefined): string {
  if (!cep) return 'CEP não informado';
  const digitos = cep.replace(/\D/g, '');
  if (digitos.length !== 8) return `CEP ${cep}`;
  return `CEP ${digitos.slice(0, 5)}-${digitos.slice(5)}`;
}

function janelaDe(entrega: Entrega): string {
  const inicio = entrega.janelaEntrega?.inicio;
  const fim = entrega.janelaEntrega?.fim;
  if (!inicio && !fim) return 'Janela não informada';
  return `Janela ${formatarDataHora(inicio)} às ${formatarDataHora(fim)}`;
}

function enderecoDe(entrega: Entrega): string {
  const endereco = entrega.endereco;
  if (!endereco) return 'Endereço não informado';
  return [endereco.logradouro, endereco.numero, endereco.cidade, endereco.uf]
    .filter(Boolean)
    .join(', ');
}

function useViagem() {
  return useQuery({
    queryKey: ['minha-viagem'],
    queryFn: async () => {
      const { data, response } = await api.GET('/api/v1/motorista/minha-viagem');
      if (!response.ok || !data) throw new Error('viagem');
      return data;
    },
  });
}

async function registrarEntrega(pedidoId: string): Promise<number> {
  const token = lerToken();
  if (!token) throw new Error('sessão');
  const resposta = await fetch(
    `${URL_API}/api/v1/motorista/minha-viagem/pedidos/${pedidoId}/entregar?descricao=Entrega%20confirmada`,
    { method: 'POST', headers: { authorization: `Bearer ${token}` }, body: new FormData() },
  );
  if (!resposta.ok) throw new Error('entrega');
  const corpo = (await resposta.json()) as { id?: number };
  if (corpo.id == null) throw new Error('entrega');
  return corpo.id;
}

async function enviarFoto(ocorrenciaId: number, arquivo: File, nome: string, documento: string) {
  const token = lerToken();
  if (!token) throw new Error('sessão');
  const params = new URLSearchParams({
    tipo: 'FOTO',
    nomeRecebedor: nome,
    documentoRecebedor: documento,
  });
  const corpo = new FormData();
  corpo.append('arquivo', arquivo);
  const resposta = await fetch(
    `${URL_API}/api/v1/ocorrencias/${ocorrenciaId}/comprovantes?${params.toString()}`,
    { method: 'POST', headers: { authorization: `Bearer ${token}` }, body: corpo },
  );
  if (!resposta.ok) throw new Error('foto');
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=91-1928
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=92-2015
export function EntregaDetalhe() {
  const { id = '' } = useParams();
  const viagem = useViagem();
  const { registrar, foto } = useAcoesProblema();
  const [problemaAberto, setProblemaAberto] = useState(false);
  if (viagem.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando a entrega." />;
  }
  if (viagem.isError) return <TelaErro mensagem="Não foi possível abrir a entrega." />;
  const entrega = (viagem.data.entregas ?? []).find((item) => item.pedidoId === id);
  if (!entrega) return <TelaErro mensagem="Esta entrega não está na viagem." />;
  const mapa =
    entrega.latitude != null && entrega.longitude != null
      ? `https://www.openstreetmap.org/?mlat=${entrega.latitude}&mlon=${entrega.longitude}`
      : '';
  const emRota = viagem.data.status === 'EM_ROTA';
  return (
    <section className={estilos.pagina}>
      <h1>{problemaAberto ? 'Registrar problema' : 'Entrega'}</h1>
      <p>{entrega.numero}</p>
      <p>{entrega.pendente ? 'Pendente' : 'Concluída'}</p>
      <p>{enderecoDe(entrega)}</p>
      <p>{cepDe(entrega.endereco?.cep)}</p>
      <p>{janelaDe(entrega)}</p>
      <p>{entrega.destinatario}</p>
      {mapa ? (
        <a className={estilos.toque} href={mapa} data-acao="entrega.mapa">
          Abrir no mapa
        </a>
      ) : (
        <p>Mapa indisponível. A entrega não trouxe coordenadas.</p>
      )}
      <Link
        className={estilos.toque}
        to={`/motorista/entrega/${id}/confirmar`}
        data-acao="entrega.marcar"
      >
        Marcar como entregue
      </Link>
      <Link className={estilos.toque} to="/motorista/viagem" data-acao="entrega.voltar">
        Voltar para minha viagem
      </Link>
      <button
        type="button"
        data-acao={`entrega.problema.${id}`}
        disabled={!emRota || !entrega.pendente}
        onClick={() => setProblemaAberto(true)}
      >
        Registrar problema
      </button>
      {problemaAberto ? (
        <FormularioProblema
          pedidoId={id}
          onProblema={registrar}
          onFoto={foto}
          onFechar={() => setProblemaAberto(false)}
        />
      ) : null}
    </section>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=92-1966
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=98-2174
export function EntregaConfirmar() {
  const { id = '' } = useParams();
  const navegar = useNavigate();
  const cache = useQueryClient();
  const [nome, setNome] = useState('');
  const [documento, setDocumento] = useState('');
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [ocorrenciaId, setOcorrenciaId] = useState<number | null>(null);
  const [falhaRegistro, setFalhaRegistro] = useState(false);
  const [falhaFoto, setFalhaFoto] = useState(false);
  const viagem = useViagem();

  async function confirmar() {
    setFalhaRegistro(false);
    setFalhaFoto(false);
    let idOcorrencia = ocorrenciaId;
    if (idOcorrencia == null) {
      try {
        idOcorrencia = await registrarEntrega(id);
        setOcorrenciaId(idOcorrencia);
      } catch {
        setFalhaRegistro(true);
        return;
      }
    }
    if (arquivo) {
      try {
        await enviarFoto(idOcorrencia, arquivo, nome, documento);
      } catch {
        setFalhaFoto(true);
        return;
      }
    }
    await cache.invalidateQueries({ queryKey: ['minha-viagem'] });
    await navegar(`/motorista/entrega/${id}/concluida`);
  }

  if (viagem.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando a entrega." />;
  }
  if (viagem.isError) return <TelaErro mensagem="Não foi possível abrir a confirmação." />;
  const entrega = (viagem.data.entregas ?? []).find((item) => item.pedidoId === id);

  if (falhaRegistro) {
    return (
      <section className={estilos.pagina}>
        <FaixaAlerta
          nivel="Crítico"
          titulo="Nada foi enviado"
          mensagem="O registro da entrega falhou."
        />
        <Botao acao="entrega.tentar" onClick={() => void confirmar()}>
          Tentar de novo
        </Botao>
      </section>
    );
  }

  return (
    <section className={estilos.pagina}>
      <h1>Confirmar entrega</h1>
      <p>{entrega?.numero ?? id}</p>
      <p>{entrega?.destinatario ?? 'Destinatário não informado'}</p>
      <p>{entrega ? enderecoDe(entrega) : 'Endereço não informado'}</p>
      <p>
        Os dados de quem recebeu acompanham o comprovante. Para informá-los, anexe uma foto ou PDF.
      </p>
      {arquivo && (
        <>
          <label>
            Nome de quem recebeu
            <input
              value={nome}
              data-acao="entrega.nome"
              onChange={(evento) => setNome(evento.target.value)}
            />
          </label>
          <label>
            Documento de quem recebeu
            <input
              value={documento}
              data-acao="entrega.documento"
              onChange={(evento) => setDocumento(evento.target.value)}
            />
          </label>
        </>
      )}
      <label className={estilos.foto}>
        Adicionar foto
        <input
          type="file"
          accept="image/jpeg,image/png,application/pdf"
          data-acao="entrega.foto"
          onChange={(evento) => setArquivo(evento.target.files?.[0] ?? null)}
        />
      </label>
      {falhaFoto ? (
        <>
          <FaixaAlerta nivel="Atenção" mostrarTitulo={false} mensagem={TEXTO_FOTO} />
          <Botao acao="entrega.foto.novamente" onClick={() => void confirmar()}>
            Enviar foto de novo
          </Botao>
          <Botao
            acao="entrega.foto.pular"
            tipo="Secundário"
            onClick={async () => {
              await cache.invalidateQueries({ queryKey: ['minha-viagem'] });
              await navegar(`/motorista/entrega/${id}/concluida`);
            }}
          >
            Continuar sem foto
          </Botao>
        </>
      ) : null}
      <Botao acao="entrega.confirmar" onClick={() => void confirmar()}>
        Confirmar entrega
      </Botao>
    </section>
  );
}

// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=92-1997
// @figma https://www.figma.com/design/xtsdFi9X7hE5jM62bzRoMz?node-id=98-2139
export function EntregaConcluida() {
  const { id = '' } = useParams();
  const viagem = useViagem();
  if (viagem.isPending) {
    return <EstadoTabela estado="Carregando" titulo="Carregando" mensagem="Buscando a viagem." />;
  }
  if (viagem.isError) return <TelaErro mensagem="Não foi possível abrir a confirmação." />;
  const entregas = viagem.data.entregas ?? [];
  const ultima = outrasPendentes(entregas, id) === 0;
  const atual = entregas.find((item) => item.pedidoId === id);
  const proxima = entregas.find((item) => item.pendente && item.pedidoId && item.pedidoId !== id);
  const numero = atual?.numero ?? id;
  return (
    <section className={estilos.pagina}>
      <h1>Entrega concluída</h1>
      <p>{ultima ? 'Esta era a última entrega.' : `${numero} foi marcado como entregue.`}</p>
      {ultima ? (
        <Link className={estilos.toque} to="/motorista/viagem" data-acao="entrega.voltar">
          Voltar para minha viagem
        </Link>
      ) : (
        <Link
          className={estilos.toque}
          to={`/motorista/entrega/${proxima?.pedidoId}`}
          data-acao="entrega.proxima"
        >
          Próxima entrega
        </Link>
      )}
    </section>
  );
}
