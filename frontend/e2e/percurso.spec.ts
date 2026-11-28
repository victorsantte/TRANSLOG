import { expect, test, type Page } from './fixture';
import { USUARIOS } from './usuarios';
import { itensDoPerfil, ROTA_INICIAL, type Perfil } from '../src/permissoes/menus';

async function entrar(pagina: Page, email: string, senha: string) {
  await pagina.goto('/login');
  await pagina.getByLabel('E-mail').fill(email);
  await pagina.getByLabel('Senha').fill(senha);
  await pagina.getByRole('button', { name: 'Entrar' }).click();
  await expect(pagina).not.toHaveURL(/\/login$/);
}

async function sair(pagina: Page) {
  await pagina.getByRole('button', { name: 'Conta' }).click();
  await pagina.getByRole('button', { name: 'Sair' }).click();
  await expect(pagina).toHaveURL(/\/login$/);
}

test('login, menu, rota inicial e saída dos sete perfis', async ({ page }) => {
  test.setTimeout(120_000);
  for (const usuario of USUARIOS) {
    await entrar(page, usuario.email, usuario.senha);
    const perfil = usuario.perfil as Perfil;
    await expect(page).toHaveURL(new RegExp(`${ROTA_INICIAL[perfil]}$`));
    const rotulos = itensDoPerfil(perfil).map((item) => item.rotulo);
    const visiveis = await page.locator('aside a').allTextContents();
    expect(visiveis.map((texto) => texto.replace(/\s+/g, ' ').trim()).sort()).toEqual(
      [...rotulos].sort(),
    );
    await sair(page);
  }
});

test(
  'administração em viagens vê sem permissão depois do 403',
  { annotation: { type: 'http', description: '403' } },
  async ({ page }) => {
    await entrar(page, 'admin@translog.local', 'Admin@12345');
    const resposta = page.waitForResponse(
      (item) => item.url().includes('/api/v1/viagens') && item.request().method() === 'GET',
    );
    await page.goto('/viagens');
    expect((await resposta).status()).toBe(403);
    await expect(page.getByRole('heading', { name: 'Sem permissão' })).toBeVisible();
  },
);

test(
  'token inválido volta ao login',
  { annotation: { type: 'http', description: '401' } },
  async ({ page }) => {
    await page.goto('/login');
    await page.evaluate(() => sessionStorage.setItem('translog.token', 'token-invalido'));
    await page.goto('/');
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('heading', { name: 'Entrar' })).toBeVisible();
  },
);

test(
  'motorista não abre a lista de viagens',
  { annotation: { type: 'http', description: '404' } },
  async ({ page }) => {
    await entrar(page, 'motorista2@translog.local', 'Demo@12345');
    await page.goto('/viagens');
    await expect(page.getByRole('heading', { name: 'Sem permissão' })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Nenhuma viagem' })).toHaveCount(0);
  },
);
