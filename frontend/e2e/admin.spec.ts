import { expect, test } from './fixture';
import type { APIRequestContext, Page } from 'playwright';

const API = 'http://localhost:8080';

async function entrar(page: Page, email: string, senha: string) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill(email);
  await page.getByLabel('Senha').fill(senha);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}

async function tokenDe(request: APIRequestContext, email: string, senha: string) {
  const resposta = await request.post(`${API}/api/v1/auth/login`, { data: { email, senha } });
  expect(resposta.ok()).toBeTruthy();
  const corpo = (await resposta.json()) as { accessToken: string };
  return corpo.accessToken;
}

test(
  'administração cria, edita e inativa um usuário e a auditoria mostra a troca',
  {
    annotation: [
      { type: 'http', description: '400' },
      { type: 'http', description: '409' },
    ],
  },
  async ({ page, request }) => {
    const sufixo = Date.now();
    const nome = `e2e-${sufixo}`;
    const email = `${nome}@translog.local`;
    let id = '';
    const acesso = await tokenDe(request, 'admin@translog.local', 'Admin@12345');
    try {
      await entrar(page, 'admin@translog.local', 'Admin@12345');
      await page.getByRole('button', { name: 'Novo usuário' }).click();
      const dialog = page.getByRole('dialog');
      await dialog.getByLabel('Nome completo').fill(nome);
      await dialog.getByLabel('Telefone').fill('81999990000');
      await dialog.getByLabel('Senha').fill('E2e@12345');
      await dialog.getByLabel('Perfil').selectOption({ label: 'Operacional' });
      await dialog.getByLabel('Setor').selectOption({ label: 'Administração' });
      await dialog.getByLabel('E-mail').fill('invalido');
      await dialog.getByRole('button', { name: 'Salvar usuário' }).click();
      await expect(dialog.locator('label', { hasText: 'E-mail' }).getByRole('alert')).toBeVisible();
      await dialog.getByLabel('E-mail').fill('admin@translog.local');
      await dialog.getByRole('button', { name: 'Salvar usuário' }).click();
      await expect(page.getByText('E-mail já cadastrado')).toBeVisible();
      await dialog.getByLabel('E-mail').fill(email);
      await dialog.getByRole('button', { name: 'Salvar usuário' }).click();
      const linha = page.getByRole('row', { name: new RegExp(email) });
      await expect(linha).toBeVisible();
      id = (await linha.getAttribute('data-registro')) ?? '';
      await page.getByRole('button', { name: `Editar ${nome}` }).click();
      const edicao = page.getByRole('dialog');
      await edicao.getByLabel('Telefone').fill('81988880000');
      const salvo = page.waitForResponse(
        (resposta) =>
          resposta.url().includes(`/api/v1/usuarios/${id}`) &&
          resposta.request().method() === 'PUT' &&
          resposta.ok(),
      );
      await edicao.getByRole('button', { name: 'Salvar usuário' }).click();
      await salvo;
      await page.goto(`/auditoria?entidade=usuario&idRegistro=${id}`);
      await expect(page.getByRole('region', { name: 'Antes × Depois' })).toContainText(
        '81988880000',
      );
      await expect(page.getByText('telefone · alterado')).toBeVisible();
      await page.goto('/usuarios');
      await page.getByRole('button', { name: `Inativar ${nome}` }).click();
      await expect(page.getByText('Esta ação não pode ser desfeita pelo sistema')).toBeVisible();
      await page.getByRole('button', { name: 'Inativar usuário' }).click();
      await expect(linha.getByText('INATIVO')).toBeVisible();
      await expect(page.getByRole('button', { name: `Inativar ${nome}` })).toBeDisabled();
    } finally {
      if (id) {
        await request.post(`${API}/api/v1/usuarios/${id}/inativar`, {
          headers: { Authorization: `Bearer ${acesso}` },
        });
      }
    }
  },
);

test(
  'financeiro cria cliente com contrato e tabela; gestão não cria nem edita contrato',
  {
    annotation: [
      { type: 'http', description: '400' },
      { type: 'http', description: '403' },
    ],
  },
  async ({ page, request }) => {
    const sufixo = Date.now();
    const cnpj = `E2E${String(sufixo).slice(-9)}01`;
    await entrar(page, 'financeiro@translog.local', 'Demo@12345');
    await page.goto('/clientes');
    await page.getByRole('button', { name: 'Novo cliente' }).click();
    await page.getByLabel('Razão social').fill('');
    await page.getByLabel('Nome fantasia').fill(`e2e fantasia ${sufixo}`);
    await page.getByLabel('CNPJ').fill(cnpj);
    await page.getByLabel('E-mail', { exact: true }).fill(`e2e-${sufixo}@translog.local`);
    await page.getByLabel('Telefone', { exact: true }).fill('8133330000');
    await page.getByLabel('Número do contrato').fill(`e2e-${sufixo}`);
    await page.getByLabel('Início do contrato').fill('2026-01-01');
    await page.getByLabel('SLA em horas').fill('48');
    await page.getByLabel('Multa por atraso (%)').fill('1');
    await page.getByLabel('Tabela de frete').fill(`e2e tabela ${sufixo}`);
    await page.getByLabel('Vigência da tabela').fill('2026-01-01');
    await page.getByLabel('UF origem').fill('PE');
    await page.getByLabel('UF destino').fill('CE');
    await page.getByRole('button', { name: 'Salvar cliente' }).click();
    await expect(
      page.locator('label', { hasText: 'Razão social' }).getByRole('alert'),
    ).toBeVisible();
    await page.getByLabel('Razão social').fill(`e2e ${sufixo}`);
    await page.getByRole('button', { name: 'Salvar cliente' }).click();
    await expect(page).toHaveURL(/\/clientes\/\d+$/);
    await page.getByRole('link', { name: 'Tabelas de frete' }).click();
    await page.getByRole('link', { name: `e2e tabela ${sufixo}` }).click();
    await expect(page.getByRole('button', { name: 'Salvar tabela' })).toBeVisible();
    await page.getByLabel('UF origem').fill('PE');
    await page.getByLabel('UF destino').fill('CE');
    await page.getByLabel('Peso (kg)').fill('10');
    await page.getByLabel('Distância (km)').fill('10');
    await page.getByRole('button', { name: 'Calcular' }).click();
    await expect(page.getByText(/Total/)).toBeVisible();
    const urlFrete = page.url();

    await page.getByRole('button', { name: 'Conta' }).click();
    await page.getByRole('button', { name: 'Sair' }).click();
    await entrar(page, 'gestao@translog.local', 'Demo@12345');
    await page.goto('/clientes');
    await expect(page.getByRole('button', { name: 'Novo cliente' })).toHaveCount(0);
    const acessoGestao = await page.evaluate(() => sessionStorage.getItem('translog.token'));
    const lista = await request.get(`${API}/api/v1/clientes?page=0&size=1&sort=id,desc`, {
      headers: { Authorization: `Bearer ${acessoGestao ?? ''}` },
    });
    const criado = (await lista.json()) as { content: { id: number }[] };
    const id = criado.content[0]?.id;
    const detalhe = await request.get(`${API}/api/v1/clientes/${id ?? 0}`, {
      headers: { Authorization: `Bearer ${acessoGestao ?? ''}` },
    });
    const corpo = (await detalhe.json()) as { contratos?: { id: number }[] };
    const idContrato = corpo.contratos?.[0]?.id ?? 0;
    await page.goto(`/clientes/${id}/contratos`);
    await expect(
      page.getByText('Somente leitura: contratos e frete são alterados pelo Financeiro'),
    ).toBeVisible();
    await expect(page.getByRole('button', { name: 'Salvar contrato' })).toHaveCount(0);
    await page.goto(urlFrete);
    await expect(page.getByRole('button', { name: 'Salvar tabela' })).toHaveCount(0);
    await expect(
      page.getByText('Somente leitura: contratos e frete são alterados pelo Financeiro'),
    ).toBeVisible();
    const status = await page.evaluate(
      async ({ url, token, contrato }) => {
        const resposta = await fetch(url, {
          method: 'PUT',
          headers: { Authorization: `Bearer ${token}`, 'content-type': 'application/json' },
          body: JSON.stringify({
            numeroContrato: contrato,
            dataInicio: '2026-01-01',
            prazoSlaHoras: 48,
            percentualMultaAtraso: 1,
          }),
        });
        return resposta.status;
      },
      {
        url: `${API}/api/v1/clientes/${id}/contratos/${idContrato}`,
        token: acessoGestao,
        contrato: `e2e-forcado-${sufixo}`,
      },
    );
    expect(status).toBe(403);
  },
);
