import { expect, test } from './fixture';

async function entrar(page: import('playwright').Page, email: string, senha: string) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill(email);
  await page.getByLabel('Senha').fill(senha);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}

test('gestão vê o dashboard sem rentabilidade', async ({ page }) => {
  await entrar(page, 'gestao@translog.local', 'Demo@12345');
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible();
  await expect(page.getByText('Ociosidade da frota')).toBeVisible();
  await expect(page.getByText('Rentabilidade por rota')).toHaveCount(0);
});

test('diretoria vê rentabilidade quando o payload traz', async ({ page }) => {
  await entrar(page, 'diretoria@translog.local', 'Demo@12345');
  await expect(page.getByText('Rentabilidade por rota')).toBeVisible();
});

test(
  'operacional em dashboard recebe 403 e cai no início',
  { annotation: { type: 'http', description: '403' } },
  async ({ page }) => {
    await entrar(page, 'operacional@translog.local', 'Demo@12345');
    const resposta = page.waitForResponse(
      (item) => item.url().includes('/api/v1/dashboard') && item.request().method() === 'GET',
    );
    await page.goto('/dashboard');
    expect((await resposta).status()).toBe(403);
    await expect(page).toHaveURL(/\/inicio$/);
    await expect(page.getByRole('heading', { name: 'Viagens por status' })).toBeVisible();
  },
);

test(
  'recuperação navega e mostra o erro de código inválido',
  { annotation: { type: 'http', description: '422' } },
  async ({ page }) => {
    await page.goto('/login');
    await page.getByRole('button', { name: 'Esqueci minha senha' }).click();
    await expect(page.getByRole('heading', { name: 'Recuperar senha' })).toBeVisible();
    await page.getByLabel('E-mail').fill('operacional@translog.local');
    await page.getByRole('button', { name: 'Enviar código' }).click();
    await expect(page).toHaveURL(/\/recuperar-senha\/confirmar$/);
    await page.getByLabel('E-mail').fill('operacional@translog.local');
    await page.getByLabel('Código').fill('codigo-invalido');
    await page.getByLabel('Nova senha').fill('Demo@12345');
    const resposta = page.waitForResponse(
      (item) =>
        item.url().includes('/api/v1/auth/senha/redefinir') && item.request().method() === 'POST',
    );
    await page.getByRole('button', { name: 'Redefinir' }).click();
    expect((await resposta).status()).toBe(422);
    await expect(page.getByText('Código inválido ou expirado')).toBeVisible();
  },
);

test('marcar como lida reduz o contador', async ({ page }) => {
  let lida = false;
  await page.route('**/api/v1/notificacoes/nao-lidas', (route) =>
    route.fulfill({ json: { naoLidas: lida ? 0 : 1 } }),
  );
  await page.route('**/api/v1/notificacoes?*', (route) =>
    route.fulfill({
      json: {
        content: lida
          ? []
          : [
              {
                id: 7,
                severidade: 'ALERTA',
                titulo: 'Atraso',
                mensagem: 'Pedido parado',
                lida: false,
              },
            ],
        page: { size: 20, number: 0, totalElements: lida ? 0 : 1, totalPages: 1 },
      },
    }),
  );
  await page.route('**/api/v1/notificacoes/7/lida', (route) => {
    lida = true;
    return route.fulfill({
      json: {
        id: 7,
        severidade: 'ALERTA',
        titulo: 'Atraso',
        mensagem: 'Pedido parado',
        lida: true,
      },
    });
  });
  await entrar(page, 'operacional@translog.local', 'Demo@12345');
  await page.getByRole('button', { name: 'Notificações não lidas' }).click();
  await expect(page.getByRole('button', { name: 'Notificações não lidas' })).toContainText('1');
  await page.getByRole('button', { name: 'Marcar como lida' }).click();
  await expect(page.getByRole('button', { name: 'Notificações não lidas' })).toContainText('0');
});
