import { expect, test } from './fixture';
import type { Page } from 'playwright';

async function entrar(page: Page, email: string) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill(email);
  await page.getByLabel('Senha').fill('Demo@12345');
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}

function local(dias: number, hora: number): string {
  const data = new Date();
  data.setDate(data.getDate() + dias);
  data.setHours(hora, 0, 0, 0);
  const dois = (valor: number) => String(valor).padStart(2, '0');
  return `${data.getFullYear()}-${dois(data.getMonth() + 1)}-${dois(data.getDate())}T${dois(hora)}:00`;
}

async function preencher(page: Page, remetente: string) {
  await page.getByLabel('Cliente').selectOption({ index: 1 });
  await page.getByLabel('Centro').selectOption({ index: 1 });
  await page.getByLabel('Origem Logradouro').fill('Rua do CD');
  await page.getByLabel('Origem Número').fill('100');
  await page.getByLabel('Origem Bairro').fill('Centro');
  await page.getByLabel('Origem Cidade').fill('Recife');
  await page.getByLabel('Origem UF').fill('PE');
  await page.getByLabel('Origem CEP').fill('50010000');
  await page.getByLabel('Origem Latitude').fill('-8.05');
  await page.getByLabel('Origem Longitude').fill('-34.9');
  await page.getByLabel('Origem IBGE').fill('2611606');
  await page.getByLabel('Remetente', { exact: true }).fill(remetente);
  await page.getByLabel('Documento do remetente').fill('12345678000195');
  await page.getByLabel('Destinatário', { exact: true }).fill('Destino E2E');
  await page.getByLabel('Documento do destinatário').fill('12345678000195');
  await page.getByLabel('Destino Logradouro').fill('Rua do Teste');
  await page.getByLabel('Destino Número').fill('20');
  await page.getByLabel('Destino Bairro').fill('Centro');
  await page.getByLabel('Destino Cidade').fill('Recife');
  await page.getByLabel('Destino UF').fill('PE');
  await page.getByLabel('Destino CEP').fill('50010000');
  await page.getByLabel('Destino Latitude').fill('-8.05');
  await page.getByLabel('Destino Longitude').fill('-34.9');
  await page.getByLabel('Destino IBGE').fill('2611606');
  await page.getByLabel('Descrição 1').fill('Volume de teste');
  await page.getByLabel('Peso 1').fill('10');
  await page.getByLabel('Volume 1').fill('1');
  await page.getByLabel('Início').fill(local(2, 8));
  await page.getByLabel('Fim').fill(local(3, 18));
}

test('operacional cria e cancela um pedido', async ({ page }) => {
  await entrar(page, 'operacional@translog.local');
  await page.goto('/pedidos/novo');
  await expect(page.getByRole('heading', { name: 'Novo pedido' })).toBeVisible();
  await preencher(page, 'Remetente E2E');
  await page.getByRole('button', { name: 'Criar pedido' }).click();
  await expect(page.getByRole('heading', { name: 'Pedido' })).toBeVisible();
  await page.locator('[data-acao="pedido.cancelar"]').click();
  await expect(page.getByText('Cancelar este pedido?')).toBeVisible();
  await page.locator('[data-acao="pedido.confirmar-cancelamento"]').click();
  await expect(page.getByRole('heading', { name: 'Pedidos' })).toBeVisible();
});

test('edição fica bloqueada no pedido em rota', async ({ page }) => {
  await entrar(page, 'operacional@translog.local');
  await page.goto('/pedidos');
  await page.getByLabel('Status').selectOption('EM_ROTA');
  await page.getByRole('link', { name: 'Abrir' }).first().click();
  await expect(page.getByRole('heading', { name: 'Pedido' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Editar' })).toBeDisabled();
  await expect(page.getByRole('button', { name: 'Cancelar' })).toBeDisabled();
  await expect(
    page.getByText('Pedido em rota: este campo não pode mais ser alterado'),
  ).toBeVisible();
  await expect(page.getByLabel('Origem Logradouro')).toBeDisabled();
  await expect(page.getByLabel('Item')).toBeDisabled();
});

test('operacional registra, justifica e encerra uma avaria', async ({ page }) => {
  await entrar(page, 'operacional@translog.local');
  await page.goto('/pedidos/novo');
  await preencher(page, 'Remetente Avaria');
  await page.getByRole('button', { name: 'Criar pedido' }).click();
  await expect(page.getByRole('heading', { name: 'Pedido' })).toBeVisible();
  const apoio = (await page.locator('p').filter({ hasText: /PT-/ }).first().textContent()) ?? '';
  const numero = apoio.match(/PT-\S+/)?.[0];
  expect(numero).toBeTruthy();
  const pedido = page.url();
  await page.goto('/armazem/lotes');
  await page.getByLabel('Pedido do lote').selectOption({ label: numero ?? '' });
  await page.getByRole('button', { name: 'Receber lote' }).click();
  const linhaLote = page.getByRole('row', { name: numero ?? '' });
  await expect(linhaLote.getByRole('cell', { name: numero ?? '' })).toBeVisible();
  const codigoLote = ((await linhaLote.getByRole('cell').nth(0).textContent()) ?? '').trim();
  const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
  const sufixo = String(Date.now()).slice(-6);
  const doca = await page.request.post(
    'http://localhost:8080/api/v1/centros-distribuicao/1/docas',
    {
      headers: { Authorization: `Bearer ${token ?? ''}` },
      data: { codigo: `D${sufixo}`, tipo: 'MISTA' },
    },
  );
  expect(doca.ok()).toBeTruthy();
  const posicao = await page.request.post(
    'http://localhost:8080/api/v1/centros-distribuicao/1/posicoes',
    {
      headers: { Authorization: `Bearer ${token ?? ''}` },
      data: {
        codigo: `P${sufixo}`,
        corredor: 'A',
        prateleira: '1',
        nivel: 1,
        capacidadeMaxKg: 1000,
      },
    },
  );
  expect(posicao.ok()).toBeTruthy();
  await page.reload();
  await page
    .getByRole('row', { name: numero ?? '' })
    .getByRole('button', { name: 'Movimentar lote' })
    .click();
  await page.getByLabel('Doca').selectOption({ label: `D${sufixo}` });
  await page.getByLabel('Posição de destino').selectOption({ label: `P${sufixo}` });
  await page.getByRole('button', { name: 'Registrar movimentação' }).click();
  await expect(page.getByRole('alert')).toHaveCount(0);
  await page.goto('/armazem/avarias');
  await page.getByLabel('Pedido da avaria').selectOption({ label: numero ?? '' });
  await page.getByLabel('Lote da avaria').selectOption({ label: codigoLote });
  const descricao = `Embalagem ${Date.now()}`;
  await page.getByLabel('Descrição da avaria').fill(descricao);
  await page.getByRole('button', { name: 'Registrar avaria' }).click();
  const linha = page.getByRole('row', { name: descricao });
  await linha.getByRole('button', { name: 'Justificar' }).click();
  await page.getByLabel('Justificativa').fill('Registro conferido');
  await page.getByRole('button', { name: 'Confirmar' }).click();
  await linha.getByRole('button', { name: 'Encerrar avaria' }).click();
  await page.getByLabel('Justificativa').fill('Tratamento concluído');
  await page.getByRole('button', { name: 'Confirmar' }).click();
  await expect(linha.getByText('Encerrada')).toBeVisible();
  await expect(linha.getByRole('button', { name: 'Encerrar avaria' })).toHaveCount(0);
  await page.goto(pedido);
  await page.locator('[data-acao="pedido.cancelar"]').click();
  await page.locator('[data-acao="pedido.confirmar-cancelamento"]').click();
  await expect(page.getByRole('heading', { name: 'Pedidos' })).toBeVisible();
});

test('gestão vê o armazém sem botão de escrita', async ({ page }) => {
  await entrar(page, 'gestao@translog.local');
  await page.goto('/armazem/lotes');
  await expect(
    page.getByText('Somente leitura: o Armazém é operado pelo perfil Operacional'),
  ).toBeVisible();
  await expect(page.getByRole('button', { name: 'Movimentar lote' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Receber lote' })).toHaveCount(0);
  await expect(
    page.getByText(
      'O peso é o do pedido associado, não do lote. Se o pedido tiver mais de um lote, o mesmo número se repete em cada linha.',
    ),
  ).toBeVisible();
  await page.goto('/armazem/avarias');
  await expect(
    page.getByText('Mostrando avarias dos pedidos carregados nesta página.'),
  ).toBeVisible();
  await expect(page.getByRole('button', { name: 'Justificar' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Encerrar avaria' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Registrar avaria' })).toHaveCount(0);
});
