import { expect, test } from './fixture';
import type { APIRequestContext, Page } from 'playwright';

const NOME = 'Motorista E2E SLA';

function chaveFiscal(modelo: string) {
  const entropia = `${Date.now()}${Math.floor(Math.random() * 1e9)}`.replace(/\D/g, '');
  const base = Array.from({ length: 43 }, (_, indice) => entropia[indice % entropia.length] ?? '0');
  base[20] = modelo[0] ?? '0';
  base[21] = modelo[1] ?? '0';
  const corpo = base.join('');
  let soma = 0;
  let peso = 2;
  for (let indice = corpo.length - 1; indice >= 0; indice -= 1) {
    soma += Number(corpo[indice]) * peso;
    peso = peso === 9 ? 2 : peso + 1;
  }
  const resto = soma % 11;
  return corpo + String(resto < 2 ? 0 : 11 - resto);
}

async function tokenDe(request: APIRequestContext, email: string) {
  const login = await request.post('http://localhost:8080/api/v1/auth/login', {
    data: { email, senha: 'Demo@12345' },
  });
  expect(login.ok()).toBeTruthy();
  return ((await login.json()) as { accessToken?: string }).accessToken ?? '';
}

async function preparar(request: APIRequestContext, valorDeclarado: number) {
  const op = await tokenDe(request, 'operacional@translog.local');
  const manut = await tokenDe(request, 'manutencao@translog.local');
  const hOp = { Authorization: `Bearer ${op}` };
  const motoristas = await request.get('http://localhost:8080/api/v1/motoristas?page=0&size=100', {
    headers: hOp,
  });
  const motoristaId = (
    (await motoristas.json()) as { content: Array<{ id?: string; nome?: string }> }
  ).content.find((item) => item.nome === NOME)?.id;
  expect(motoristaId).toBeTruthy();
  const presas = await request.get(
    `http://localhost:8080/api/v1/viagens?page=0&size=20&status=PLANEJADA&motoristaId=${motoristaId}`,
    { headers: hOp },
  );
  for (const item of (
    (await presas.json()) as { content: Array<{ id?: string; codigoViagem?: string }> }
  ).content) {
    if (!item.id || item.codigoViagem === 'VG-DEMO-1') continue;
    await request.post(`http://localhost:8080/api/v1/viagens/${item.id}/cancelar`, {
      headers: hOp,
    });
  }
  const criarVeiculo = () => {
    const aleatorio = Math.floor(Math.random() * 1e6);
    return request.post('http://localhost:8080/api/v1/veiculos', {
      headers: { Authorization: `Bearer ${manut}` },
      data: {
        placa: `FSC${String(Math.floor(Math.random() * 10000)).padStart(4, '0')}`,
        renavam: `8${String(aleatorio).padStart(9, '0').slice(-9)}1`,
        chassi: `9BWZZZ377FS${String(aleatorio).padStart(6, '0').slice(-6)}`,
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
  let veiculo = await criarVeiculo();
  for (let tentativa = 0; tentativa < 5 && veiculo.status() === 409; tentativa += 1) {
    veiculo = await criarVeiculo();
  }
  if (!veiculo.ok()) expect(veiculo.ok(), await veiculo.text()).toBeTruthy();
  const veiculoId = ((await veiculo.json()) as { id?: string }).id ?? '';
  const consulta = await request.post(
    `http://localhost:8080/api/v1/veiculos/${veiculoId}/documentos/consultar`,
    { headers: { Authorization: `Bearer ${manut}` } },
  );
  expect(consulta.ok()).toBeTruthy();
  const endereco = {
    logradouro: 'Rua da Entrega',
    numero: '10',
    bairro: 'Centro',
    cidade: 'Recife',
    uf: 'PE',
    cep: '50010000',
    latitude: -8.05,
    longitude: -34.9,
    codigoIbge: '2611606',
  };
  const clientes = await request.get('http://localhost:8080/api/v1/clientes?page=0&size=1', {
    headers: hOp,
  });
  const centros = await request.get(
    'http://localhost:8080/api/v1/centros-distribuicao?page=0&size=1',
    { headers: hOp },
  );
  const idCliente =
    ((await clientes.json()) as { content: Array<{ id?: number }> }).content[0]?.id ?? 0;
  const idCd = ((await centros.json()) as { content: Array<{ id?: number }> }).content[0]?.id ?? 0;
  const pedido = await request.post('http://localhost:8080/api/v1/pedidos', {
    headers: hOp,
    data: {
      idCliente,
      idCd,
      tipoCarga: 'SECA',
      janelaEntregaInicio: '2026-12-20T11:00:00Z',
      janelaEntregaFim: '2026-12-21T18:00:00Z',
      tomador: 'REMETENTE',
      origem: endereco,
      destino: endereco,
      remetente: { tipoPessoa: 'J', documento: '12345678000195', nome: 'Remetente E2E', endereco },
      destinatario: {
        tipoPessoa: 'J',
        documento: '12345678000195',
        nome: 'Destino E2E',
        endereco,
      },
      itens: [{ descricao: 'Volume', quantidade: 1, pesoKg: 10, volumeM3: 1, valorDeclarado }],
    },
  });
  if (!pedido.ok()) expect(pedido.ok(), await pedido.text()).toBeTruthy();
  const pedidoId = ((await pedido.json()) as { id?: string }).id ?? '';
  const criada = await request.post('http://localhost:8080/api/v1/viagens', {
    headers: hOp,
    data: {
      pedidos: [pedidoId],
      veiculoId,
      motoristaId,
      idCd,
      dataSaidaPrevista: '2026-12-22T12:00:00Z',
    },
  });
  if (!criada.ok()) expect(criada.ok(), await criada.text()).toBeTruthy();
  const viagem = (await criada.json()) as { id?: string; codigoViagem?: string };
  expect(viagem.codigoViagem).not.toBe('VG-DEMO-1');
  return { viagemId: viagem.id ?? '', codigo: viagem.codigoViagem ?? '', tokenOp: op, pedidoId };
}

async function entrar(page: Page) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill('financeiro@translog.local');
  await page.getByLabel('Senha').fill('Demo@12345');
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}

async function cancelar(request: APIRequestContext, tokenOp: string, viagemId: string) {
  if (!viagemId) return;
  await request.post(`http://localhost:8080/api/v1/viagens/${viagemId}/cancelar`, {
    headers: { Authorization: `Bearer ${tokenOp}` },
  });
}

test('gera o espelho quando não há bloqueante', async ({ page, request }) => {
  test.setTimeout(120_000);
  const fin = await tokenDe(request, 'financeiro@translog.local');
  const viagem = await preparar(request, 100);
  try {
    const h = { Authorization: `Bearer ${fin}` };
    const ciot = await request.post(
      `http://localhost:8080/api/v1/viagens/${viagem.viagemId}/ciot`,
      {
        headers: h,
        data: { numero: `CIOT-${Date.now()}`, valor: 10 },
      },
    );
    const vale = await request.post(
      `http://localhost:8080/api/v1/viagens/${viagem.viagemId}/vales-pedagio`,
      { headers: h, data: { numero: `VALE-${Date.now()}`, valor: 5 } },
    );
    expect(ciot.ok(), await ciot.text()).toBeTruthy();
    expect(vale.ok(), await vale.text()).toBeTruthy();
    await entrar(page);
    await page.goto(`/fiscal/espelho/${viagem.viagemId}`);
    await expect(page.getByRole('button', { name: 'Gerar espelho fiscal' })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Baixar PDF' })).toHaveCount(0);
    await page.getByRole('button', { name: 'Gerar espelho fiscal' }).click();
    await expect(page.getByRole('button', { name: 'Baixar PDF' })).toBeVisible();
    await expect(page.getByText(/Versão/)).toBeVisible();
  } finally {
    await cancelar(request, viagem.tokenOp, viagem.viagemId);
  }
});

test(
  'espelho bloqueado lista carga e os outros bloqueantes',
  { annotation: { type: 'http', description: '422' } },
  async ({ page, request }) => {
    test.setTimeout(120_000);
    const viagem = await preparar(request, 0);
    try {
      await entrar(page);
      await page.goto(`/fiscal/espelho/${viagem.viagemId}`);
      await page.getByRole('button', { name: 'Gerar espelho fiscal' }).click();
      await expect(page.getByText('CIOT não registrado')).toBeVisible();
      await expect(page.getByText('Vale-pedágio não registrado')).toBeVisible();
      await expect(page.getByText(/valor da mercadoria não informado/)).toBeVisible();
      await expect(page.getByRole('button', { name: 'Gerar espelho fiscal' })).toBeVisible();
    } finally {
      await cancelar(request, viagem.tokenOp, viagem.viagemId);
    }
  },
);

test(
  'documento rejeita chave inválida, recusa duplicada e cancela',
  {
    annotation: [
      { type: 'http', description: '422' },
      { type: 'http', description: '409' },
    ],
  },
  async ({ page, request }) => {
    test.setTimeout(120_000);
    const viagem = await preparar(request, 100);
    const chave = chaveFiscal('57');
    try {
      await entrar(page);
      await page.goto('/fiscal/documentos');
      await page.getByLabel('Viagem').selectOption(viagem.viagemId);
      await expect(
        page.getByLabel('Pedido').locator(`option[value="${viagem.pedidoId}"]`),
      ).toHaveCount(1);
      await page.getByLabel('Pedido').selectOption(viagem.pedidoId);
      await page.getByLabel('Número').fill('41');
      await page.getByLabel('Série').fill('1');
      await page.getByLabel('Protocolo').fill('PROT-E2E');
      await page.getByLabel('Emissão').fill('2026-12-20');
      await page.getByLabel('Valor total').fill('80');
      await page.getByLabel('Chave de acesso').fill('0'.repeat(44));
      await page.getByLabel('XML').setInputFiles({
        name: 'doc.xml',
        mimeType: 'application/xml',
        buffer: Buffer.from('<doc/>'),
      });
      await page.getByRole('button', { name: 'Registrar documento' }).click();
      await expect(page.getByRole('alert')).toContainText(
        'A chave de acesso não é de CT-e (modelo 57)',
      );
      await page.getByLabel('Chave de acesso').fill(chave);
      await page.getByRole('button', { name: 'Registrar documento' }).click();
      await expect(page.getByRole('cell', { name: chave })).toBeVisible();
      await page.getByLabel('Pedido').selectOption(viagem.pedidoId);
      await page.getByLabel('Número').fill('42');
      await page.getByLabel('Série').fill('1');
      await page.getByLabel('Protocolo').fill('PROT-E2E-2');
      await page.getByLabel('Emissão').fill('2026-12-20');
      await page.getByLabel('Valor total').fill('80');
      await page.getByLabel('Chave de acesso').fill(chave);
      await page.getByLabel('XML').setInputFiles({
        name: 'doc.xml',
        mimeType: 'application/xml',
        buffer: Buffer.from('<doc/>'),
      });
      await page.getByRole('button', { name: 'Registrar documento' }).click();
      await expect(page.getByRole('alert')).toContainText('Chave de acesso já cadastrada');
      await page.getByRole('button', { name: 'Cancelar documento' }).click();
      await page.locator('[data-acao="fiscal.documento.confirmar-cancelamento"]').click();
      await expect(page.getByRole('cell', { name: 'CANCELADO' })).toBeVisible();
    } finally {
      await cancelar(request, viagem.tokenOp, viagem.viagemId);
    }
  },
);

test(
  'registra CIOT e vale-pedágio da viagem',
  { annotation: { type: 'http', description: '404' } },
  async ({ page, request }) => {
    test.setTimeout(120_000);
    const viagem = await preparar(request, 100);
    const numeroCiot = `CIOT-${Date.now()}`;
    const numeroVale = `VALE-${Date.now()}`;
    try {
      await entrar(page);
      await page.goto(`/fiscal/ciot/${viagem.viagemId}`);
      await page.getByRole('button', { name: 'Registrar CIOT' }).click();
      await page.getByLabel('Número').fill(numeroCiot);
      await page.getByLabel('Valor').fill('12');
      await page.getByRole('button', { name: 'Registrar', exact: true }).click();
      await expect(page.getByText(numeroCiot)).toBeVisible();
      await page.getByRole('button', { name: 'Registrar vale-pedágio' }).click();
      await page.getByLabel('Número').fill(numeroVale);
      await page.getByLabel('Valor').fill('7');
      await page.getByRole('button', { name: 'Registrar', exact: true }).click();
      await expect(page.getByText(numeroVale)).toBeVisible();
    } finally {
      await cancelar(request, viagem.tokenOp, viagem.viagemId);
    }
  },
);
