import { mascarar } from './mascara';

export type EventoHttp = {
  tipo: 'http';
  em: string;
  metodo: string;
  url: string;
  status: number;
  corpo: string;
  correlationId: string | null;
};

export type EventoJs = {
  tipo: 'js';
  em: string;
  mensagem: string;
  stack: string;
};

export type EventoConsole = {
  tipo: 'console';
  em: string;
  mensagem: string;
};

export type EventoNavegacao = {
  tipo: 'navegacao';
  em: string;
  de: string;
  para: string;
};

export type Evento = EventoHttp | EventoJs | EventoConsole | EventoNavegacao;

const LIMITE = 50;
const eventos: Evento[] = [];
let instalado = false;

function agora(): string {
  return new Date().toISOString();
}

export function registrar(evento: Evento): void {
  eventos.push(evento);
  if (eventos.length > LIMITE) eventos.shift();
}

export function listarEventos(): Evento[] {
  return [...eventos];
}

export function relatorio(extra: string): string {
  const linhas = listarEventos().map((evento) => `- ${mascarar(JSON.stringify(evento))}`);
  return ['# Diagnóstico TransLog', '', extra, '', '## Eventos', ...linhas].join('\n');
}

export function registrarHttp(
  entrada: Omit<EventoHttp, 'tipo' | 'em' | 'corpo'> & { corpo: string },
): void {
  registrar({
    tipo: 'http',
    em: agora(),
    metodo: entrada.metodo,
    url: mascarar(entrada.url),
    status: entrada.status,
    corpo: mascarar(entrada.corpo).slice(0, 2000),
    correlationId: entrada.correlationId,
  });
}

export function registrarJs(mensagem: string, stack: string): void {
  registrar({
    tipo: 'js',
    em: agora(),
    mensagem: mascarar(mensagem),
    stack: mascarar(stack).slice(0, 4000),
  });
}

export function registrarConsole(mensagem: string): void {
  registrar({ tipo: 'console', em: agora(), mensagem: mascarar(mensagem).slice(0, 2000) });
}

export function registrarNavegacao(de: string, para: string): void {
  registrar({ tipo: 'navegacao', em: agora(), de, para });
}

export function instalarDiagnostico(): void {
  if (instalado || typeof window === 'undefined') return;
  instalado = true;
  const original = console.error.bind(console);
  console.error = (...args: unknown[]) => {
    registrarConsole(args.map((item) => String(item)).join(' '));
    original(...args);
  };
  window.addEventListener('error', (evento) => {
    registrarJs(evento.message, evento.error instanceof Error ? (evento.error.stack ?? '') : '');
  });
  window.__diagnostico = {
    eventos: listarEventos,
    relatorio: () => relatorio(''),
    marcar: (descricao: string) => relatorio(mascarar(descricao)),
  };
}

export function diagnosticoLigado(): boolean {
  return import.meta.env.DEV || import.meta.env.VITE_DIAGNOSTICO === 'true';
}
