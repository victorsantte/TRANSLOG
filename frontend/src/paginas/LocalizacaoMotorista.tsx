import { useAuth } from '../auth/contexto';
import { useState, useEffect, useRef, useCallback } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { api } from '../api/cliente';
import { lerToken } from '../api/sessao';
import { executar } from './operacoes';
import { useViagemAtual } from './useViagemAtual';
import { agendarGps, HORA } from './gpsHorario';
import estilos from './MinhaViagem.module.css';

export function LocalizacaoMotorista({ naViagem }: { naViagem: boolean }) {
  const { data } = useViagemAtual(true);
  useEffect(() => {
    if (data?.tipo === 'vazia' || (data?.tipo === 'viagem' && data.dados.status !== 'EM_ROTA'))
      sessionStorage.removeItem('translog.gps');
  }, [data]);
  if (data?.tipo !== 'viagem' || data.dados.status !== 'EM_ROTA' || !data.dados.viagemId)
    return null;
  return <Compartilhar key={data.dados.viagemId} id={data.dados.viagemId} naViagem={naViagem} />;
}

function Compartilhar({ id, naViagem }: { id: string; naViagem: boolean }) {
  const cache = useQueryClient();
  const [msg, mensagem] = useState('');
  const { sessao } = useAuth();
  const prefixo = JSON.stringify([id, sessao?.email]) + ':';
  const [inicio, definir] = useState<number | null>(() => {
    const salvo = sessionStorage.getItem('translog.gps');
    if (!salvo?.startsWith(prefixo)) return null;
    const hora = Number(salvo.slice(prefixo.length));
    return Number.isFinite(hora) && hora > 0 && hora <= Date.now() ? hora : null;
  });
  const ativar = useCallback(
    (valor: number | null) => {
      if (valor === null) sessionStorage.removeItem('translog.gps');
      else sessionStorage.setItem('translog.gps', prefixo + valor);
      definir(valor);
    },
    [prefixo],
  );
  const [ocupado, bloquear] = useState(false);
  const controle = useRef(0);
  const enviando = useRef(false);
  useEffect(
    () => () => {
      controle.current++;
    },
    [],
  );
  const enviar = useCallback(async () => {
    if (enviando.current) return;
    const token = lerToken();
    if (!token) return;
    if (!navigator.geolocation) {
      ativar(null);
      mensagem('Localização indisponível neste navegador.');
      return;
    }
    const numero = ++controle.current;
    const vigente = () => controle.current === numero && lerToken() === token;
    enviando.current = true;
    bloquear(true);
    mensagem('Obtendo localização…');
    try {
      const { data, response } = await api.GET('/api/v1/motorista/minha-viagem');
      if (!vigente()) return;
      if (!response.ok && response.status !== 404) {
        mensagem('Confira sua conexão e sua sessão para continuar.');
        return;
      }
      if (data?.viagemId !== id || data.status !== 'EM_ROTA') {
        ativar(null);
        mensagem('Envio interrompido. Confira se a viagem está em rota.');
        void cache.invalidateQueries({ queryKey: ['minha-viagem'] });
        return;
      }
      const ponto = await new Promise<GeolocationPosition>((ok, erro) =>
        navigator.geolocation.getCurrentPosition(ok, erro, {
          enableHighAccuracy: true,
          timeout: 15000,
          maximumAge: 0,
        }),
      );
      if (!vigente()) return;
      await executar('motorista/viagens/' + id + '/posicoes', 'POST', {
        latitude: ponto.coords.latitude,
        longitude: ponto.coords.longitude,
        capturadoEm: new Date(ponto.timestamp).toISOString(),
      });
      if (!vigente()) return;
      mensagem('Último envio às ' + new Date().toLocaleTimeString('pt-BR'));
      void cache.invalidateQueries({ queryKey: ['minha-viagem-posicoes', id] });
    } catch (e) {
      if (!vigente()) return;
      if (typeof e === 'object' && e && 'code' in e && e.code === 1) {
        ativar(null);
        mensagem('Permita o acesso à localização nas configurações do navegador.');
      } else mensagem('Não foi possível enviar a posição. Confira o sinal e tente novamente.');
    } finally {
      if (controle.current === numero) {
        enviando.current = false;
        bloquear(false);
      }
    }
  }, [id, cache, ativar]);
  useEffect(() => {
    if (inicio === null) return;
    return agendarGps(inicio + HORA, () => {
      if (!enviando.current) {
        sessionStorage.setItem('translog.gps', prefixo + Date.now());
        void enviar();
      }
    });
  }, [inicio, enviar, prefixo]);
  function alternar() {
    if (inicio === null) {
      ativar(Date.now());
      void enviar();
    } else {
      controle.current++;
      enviando.current = false;
      bloquear(false);
      ativar(null);
      mensagem('Envio automático desligado.');
    }
  }
  if (!naViagem && inicio === null) return null;
  return (
    <section className="tl-box" aria-label="Localização da viagem">
      <strong>
        {inicio === null ? 'Localização da viagem' : 'GPS automático ativo · a cada hora'}
      </strong>
      <p>
        O GPS envia sua localização agora e a cada hora com a aba visível. Se a sessão vencer, entre
        novamente nesta aba para retomar. Ao sair pelo menu, o envio é desligado.
      </p>
      <div className={estilos.gps}>
        <button type="button" onClick={alternar} disabled={inicio === null && ocupado}>
          {inicio === null ? 'Ativar GPS automático' : 'Parar envio automático'}
        </button>
        <button type="button" disabled={ocupado} onClick={() => void enviar()}>
          Compartilhar localização
        </button>
      </div>
      <span role="status">{msg}</span>
    </section>
  );
}
