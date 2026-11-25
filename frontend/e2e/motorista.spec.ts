import { expect, test } from './fixture';

test.use({ viewport: { width: 390, height: 844 } });

async function entrar(email: string, senha: string, page: import('playwright').Page) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill(email);
  await page.getByLabel('Senha').fill(senha);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).toHaveURL(/\/motorista\/viagem$/);
}

test('motorista vê a viagem, a ação disponível e sai', async ({ page }) => {
  await entrar('motorista@translog.local', 'Demo@12345', page);
  await expect(page.getByRole('heading', { name: 'Minha viagem' })).toBeVisible();
  await expect(page.getByText('VG-DEMO-1')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Confirmar entrega' })).toBeEnabled();
  await expect(page.getByRole('button', { name: 'Iniciar viagem' })).toBeDisabled();
  await page.getByRole('button', { name: 'Conta' }).click();
  await page.getByRole('button', { name: 'Sair' }).click();
  await expect(page).toHaveURL(/\/login$/);
});

test(
  'motorista sem viagem vê o estado vazio',
  { annotation: { type: 'http', description: '404' } },
  async ({ page }) => {
    await entrar('motorista2@translog.local', 'Demo@12345', page);
    await expect(page.getByRole('heading', { name: 'Nenhuma viagem' })).toBeVisible();
  },
);

test('sessão perto de expirar pede novo login', async ({ page }) => {
  await page.clock.install();
  await entrar('motorista@translog.local', 'Demo@12345', page);
  await page.evaluate(() => {
    const exp = Math.floor(Date.now() / 1000) + 4 * 60;
    const payload = btoa(JSON.stringify({ exp }))
      .replace(/\+/g, '-')
      .replace(/\//g, '_')
      .replace(/=+$/g, '');
    sessionStorage.setItem('translog.token', `eyJhbGciOiJub25lIn0.${payload}.assinatura`);
  });
  await page.clock.fastForward(15_000);
  await expect(page.getByText('Sua sessão acaba em breve')).toBeVisible();
  await page.getByRole('button', { name: 'Entrar de novo' }).click();
  await expect(page).toHaveURL(/\/login$/);
});
