import { expect, test } from './fixture';
import type { APIRequestContext, Page } from 'playwright';

async function entrar(page: Page, email: string) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill(email);
  await page.getByLabel('Senha').fill('Demo@12345');
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}

async function veiculoDaFrota(request: APIRequestContext) {
  const login = await request.post('http://localhost:8080/api/v1/auth/login', {
    data: { email: 'manutencao@translog.local', senha: 'Demo@12345' },
  });
  expect(login.ok()).toBeTruthy();
  const token = ((await login.json()) as { accessToken?: string }).accessToken ?? '';
  const cabecalho = { Authorization: `Bearer ${token}` };
  const criarVeiculo = () => {
    const aleatorio = Math.floor(Math.random() * 1e6);
    return request.post('http://localhost:8080/api/v1/veiculos', {
      headers: cabecalho,
      data: {
        placa: `FRT${String(Math.floor(Math.random() * 10000)).padStart(4, '0')}`,
        renavam: `3${String(aleatorio).padStart(9, '0').slice(-9)}0`,
        chassi: `9BWZZZ377FR${String(aleatorio).padStart(6, '0').slice(-6)}`,
        marca: 'Volvo',
        modelo: 'FH',
        anoFabricacao: 2022,
        tipo: 'CAVALO_TRATOR',
        origemFrota: 'PROPRIA',
        capacidadeMaxKg: 1000,
        capacidadeMaxM3: 10,
        kmAtual: 1000,
        taraKg: 900,
        ufLicenciamento: 'PE',
      },
    });
  };
  let criado = await criarVeiculo();
  for (let tentativa = 0; tentativa < 5 && criado.status() === 409; tentativa += 1) {
    criado = await criarVeiculo();
  }
  if (!criado.ok()) expect(criado.ok(), await criado.text()).toBeTruthy();
  const id = ((await criado.json()) as { id?: string }).id ?? '';
  const consulta = await request.post(
    `http://localhost:8080/api/v1/veiculos/${id}/documentos/consultar`,
    { headers: cabecalho },
  );
  if (!consulta.ok()) expect(consulta.ok(), await consulta.text()).toBeTruthy();
  return id;
}

test('manutenção bloqueia e libera; gestão vê o bloqueio e não abre ordem', async ({
  page,
  request,
}) => {
  const veiculoId = await veiculoDaFrota(request);
  await entrar(page, 'manutencao@translog.local');
  await page.goto(`/veiculos/${veiculoId}`);
  await expect(page.getByRole('heading', { name: 'Veículo' })).toBeVisible();
  const liberar = page.getByRole('button', { name: 'Liberar veículo' });
  if (await liberar.count()) {
    await liberar.click();
    await page.getByRole('button', { name: 'Confirmar' }).click();
  }
  await page.getByRole('button', { name: 'Bloquear' }).click();
  await page.getByRole('button', { name: 'Bloquear' }).last().click();
  await expect(page.getByRole('alert')).toContainText('Informe o motivo.');
  await page.getByLabel('Motivo').fill('e2e-bloqueio');
  await page.getByRole('button', { name: 'Bloquear' }).last().click();
  await expect(page.getByText('BLOQUEADO', { exact: true })).toBeVisible();
  const url = page.url();
  await page.getByRole('button', { name: 'Conta' }).click();
  await page.getByRole('button', { name: 'Sair' }).click();
  await entrar(page, 'gestao@translog.local');
  await page.goto(url);
  await expect(page.getByText('BLOQUEADO', { exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Nova ordem' })).toHaveCount(0);
  await page.getByRole('button', { name: 'Conta' }).click();
  await page.getByRole('button', { name: 'Sair' }).click();
  await entrar(page, 'manutencao@translog.local');
  await page.goto(url);
  await page.getByRole('button', { name: 'Liberar veículo' }).click();
  await page.getByRole('button', { name: 'Confirmar' }).click();
  await expect(page.getByText('BLOQUEADO', { exact: true })).toHaveCount(0);
});

test('operacional registra descanso e a barra de descanso muda', async ({ page, request }) => {
  let escala = 0;
  let motoristaId = '';
  let token = '';
  try {
    await entrar(page, 'operacional@translog.local');
    await page.goto('/motoristas');
    await expect(page.getByRole('button', { name: 'Abrir' }).first()).toBeVisible();
    const total = await page.getByRole('button', { name: 'Abrir' }).count();
    let registrou = false;
    for (let indice = 0; indice < total; indice += 1) {
      await page.goto('/motoristas');
      await page.getByRole('button', { name: 'Abrir' }).nth(indice).click();
      await page.getByRole('link', { name: 'Jornada' }).click();
      await page.getByRole('heading', { name: 'Jornada' }).waitFor();
      await page.getByRole('meter').first().waitFor();
      if (await page.getByText('Em descanso', { exact: true }).count()) continue;
      const barra = page.getByRole('meter', { name: /descanso/ });
      const antes = await barra.getAttribute('aria-valuenow');
      const espera = page.waitForResponse(
        (resposta) =>
          resposta.url().includes('/descansos') && resposta.request().method() === 'POST',
      );
      await page.getByRole('button', { name: 'Registrar descanso' }).click();
      const resposta = await espera;
      expect(resposta.status()).toBe(201);
      escala = ((await resposta.json()) as { id?: number }).id ?? 0;
      motoristaId = page.url().match(/motoristas\/([^/]+)/)?.[1] ?? '';
      token = (await page.evaluate(() => sessionStorage.getItem('translog.token'))) ?? '';
      await expect(page.getByText('Em descanso', { exact: true })).toBeVisible();
      await expect.poll(async () => barra.getAttribute('aria-valuenow')).not.toBe(antes);
      registrou = true;
      break;
    }
    expect(registrou).toBe(true);
  } finally {
    if (escala && motoristaId && token) {
      await request.post(
        `http://localhost:8080/api/v1/motoristas/${motoristaId}/descansos/${escala}/encerrar`,
        {
          headers: { Authorization: `Bearer ${token}`, 'content-type': 'application/json' },
          data: { dataFim: new Date().toISOString() },
        },
      );
    }
  }
});

test('motorista abre os próprios dados sem a lista de motivos', async ({ page }) => {
  await entrar(page, 'motorista@translog.local');
  await page.goto('/meus-dados');
  await expect(page.getByRole('heading', { name: 'Meus dados' })).toBeVisible();
  await expect(page.getByText('Motivos')).toHaveCount(0);
  await expect(page.getByText(/Apto|Inapto/)).toBeVisible();
});
