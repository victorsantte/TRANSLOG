interface ImportMetaEnv {
  readonly VITE_API_URL?: string;
  readonly VITE_DIAGNOSTICO?: string;
}

interface DiagnosticoJanela {
  eventos: () => unknown[];
  relatorio: () => string;
  marcar: (descricao: string) => string;
}

interface Window {
  __diagnostico?: DiagnosticoJanela;
}
