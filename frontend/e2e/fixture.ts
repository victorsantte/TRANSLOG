import { test as base, expect } from 'playwright/test';

export const test = base.extend({
  page: async ({ page }, use, info) => {
    const problemas: string[] = [];
    const esperados = new Set(
      info.annotations
        .filter((nota) => nota.type === 'http')
        .map((nota) => Number(nota.description)),
    );
    page.on('console', (msg) => {
      if (msg.type() !== 'error') return;
      const texto = msg.text();
      const statusNaMensagem = texto.match(/\b([45]\d{2})\b/);
      if (statusNaMensagem && esperados.has(Number(statusNaMensagem[1]))) return;
      problemas.push(`console: ${texto}`);
    });
    page.on('pageerror', (erro) => problemas.push(`pageerror: ${erro.message}`));
    page.on('requestfailed', (pedido) => {
      const motivo = pedido.failure()?.errorText ?? '';
      if (motivo.includes('ERR_ABORTED')) return;
      problemas.push(`requestfailed: ${pedido.method()} ${pedido.url()} ${motivo}`);
    });
    page.on('response', (resposta) => {
      if (resposta.url().includes('favicon')) return;
      const status = resposta.status();
      if (status >= 500) problemas.push(`5xx: ${status} ${resposta.url()}`);
      if (status >= 400 && status < 500 && !esperados.has(status)) {
        problemas.push(`4xx: ${status} ${resposta.url()}`);
      }
    });
    await use(page);
    if (problemas.length) {
      const relatorio = await page
        .evaluate(() => {
          const janela = window as unknown as { __diagnostico?: { relatorio: () => string } };
          return janela.__diagnostico?.relatorio() ?? 'sem diagnóstico';
        })
        .catch(() => 'sem diagnóstico');
      await info.attach('diagnostico.md', { body: relatorio, contentType: 'text/markdown' });
      throw new Error(problemas.join('\n'));
    }
  },
});

export { expect };
