/**
 * O token fica em sessionStorage, não em localStorage.
 * Um XSS na aba ainda lê o valor, mas ele some ao fechar a aba.
 * localStorage sobreviveria ao reinício e alargaria a janela num computador compartilhado.
 * Memória pura perderia a sessão a cada atualização da página.
 */
const CHAVE = 'translog.token';

export function lerToken(): string | null {
  return sessionStorage.getItem(CHAVE);
}

export function guardarToken(token: string): void {
  sessionStorage.setItem(CHAVE, token);
}

export function limparToken(): void {
  sessionStorage.removeItem(CHAVE);
}
