export function avisarSemAcao(origem: string, acao: string | undefined): void {
  if (import.meta.env.DEV && !acao) {
    console.warn(`${origem} sem acao`);
  }
}
