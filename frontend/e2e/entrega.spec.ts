import { expect, test } from './fixture';
import type { APIRequestContext, Page } from 'playwright';

const EMAIL = 'e2e.entrega@translog.local';
const NOME = 'Motorista E2E Entrega';
const CPF = '71234567857';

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

async function tokenDe(request: APIRequestContext, email: string, senha: string) {
  const login = await request.post('http://localhost:8080/api/v1/auth/login', {
    data: { email, senha },
  });
  expect(login.ok()).toBeTruthy();
  return ((await login.json()) as { accessToken?: string }).accessToken ?? '';
}

async function motoristaEntrega(request: APIRequestContext) {
  const admin = await tokenDe(request, 'admin@translog.local', 'Admin@12345');
  const op = await tokenDe(request, 'operacional@translog.local', 'Demo@12345');
  const hAdmin = { Authorization: `Bearer ${admin}` };
  const hOp = { Authorization: `Bearer ${op}` };
  const usuarios = await request.get('http://localhost:8080/api/v1/usuarios?page=0&size=100', {
    headers: hAdmin,
  });
  expect(usuarios.ok()).toBeTruthy();
  let idUsuario = (
    (await usuarios.json()) as { content: Array<{ id?: number; email?: string }> }
  ).content.find((item) => item.email === EMAIL)?.id;
  if (!idUsuario) {
    const perfis = await request.get('http://localhost:8080/api/v1/perfis', { headers: hAdmin });
    const setores = await request.get('http://localhost:8080/api/v1/setores', { headers: hAdmin });
    expect(perfis.ok() && setores.ok()).toBeTruthy();
    const idPerfil = ((await perfis.json()) as Array<{ id?: number; nome?: string }>).find(
      (item) => item.nome === 'Motorista',
    )?.id;
    const idSetor = ((await setores.json()) as Array<{ id?: number }>)[0]?.id;
    const criado = await request.post('http://localhost:8080/api/v1/usuarios', {
      headers: hAdmin,
      data: {
        nome: NOME,
        email: EMAIL,
        telefone: '81999990000',
        senha: 'Demo@12345',
        idPerfil,
        idSetor,
        estabelecimentoIds: [1],
      },
    });
    expect(criado.ok()).toBeTruthy();
    idUsuario = ((await criado.json()) as { id?: number }).id;
  }
  const lista = await request.get('http://localhost:8080/api/v1/motoristas?page=0&size=100', {
    headers: hOp,
  });
  const existente = (
    (await lista.json()) as { content: Array<{ id?: string; nome?: string }> }
  ).content.find((item) => item.nome === NOME)?.id;
  if (existente) return existente;
  const regras = await request.get('http://localhost:8080/api/v1/regras-jornada', { headers: hOp });
  const idRegra = ((await regras.json()) as Array<{ id?: number }>)[0]?.id;
  const motorista = await request.post('http://localhost:8080/api/v1/motoristas', {
    headers: hOp,
    data: {
      idUsuario,
      nome: NOME,
      cpf: CPF,
      telefone: '81999990000',
      email: EMAIL,
      tipoVinculo: 'TERCEIRIZADO',
      empresaTerceirizada: 'E2E',
      idRegraJornada: idRegra,
    },
  });
  if (!motorista.ok()) expect(motorista.ok(), await motorista.text()).toBeTruthy();
  const id = ((await motorista.json()) as { id?: string }).id ?? '';
  for (const documento of [
    {
      tipo: 'CNH',
      numero: 'E2EENTREGA1',
      categoria: 'E',
      dataEmissao: '2026-01-01',
      dataValidade: '2028-01-01',
    },
    {
      tipo: 'EXAME_TOXICOLOGICO',
      numero: 'E2EENTREGA2',
      dataEmissao: '2026-01-01',
      dataValidade: '2028-01-01',
    },
  ]) {
    const gravado = await request.post(`http://localhost:8080/api/v1/motoristas/${id}/documentos`, {
      headers: hOp,
      data: documento,
    });
    expect(gravado.ok()).toBeTruthy();
  }
  return id;
}

async function preparar(request: APIRequestContext) {
  const op = await tokenDe(request, 'operacional@translog.local', 'Demo@12345');
  const fin = await tokenDe(request, 'financeiro@translog.local', 'Demo@12345');
  const manut = await tokenDe(request, 'manutencao@translog.local', 'Demo@12345');
  const hOp = { Authorization: `Bearer ${op}` };
  const motoristaId = await motoristaEntrega(request);
  const presas = await request.get(
    `http://localhost:8080/api/v1/viagens?page=0&size=20&status=EM_ROTA&motoristaId=${motoristaId}`,
    { headers: hOp },
  );
  for (const item of (
    (await presas.json()) as { content: Array<{ id?: string; codigoViagem?: string }> }
  ).content) {
    if (!item.id || item.codigoViagem === 'VG-DEMO-1') continue;
    const detalhe = await request.get(`http://localhost:8080/api/v1/viagens/${item.id}`, {
      headers: hOp,
    });
    const pedidos = ((await detalhe.json()) as { pedidos?: Array<{ id?: string }> }).pedidos ?? [];
    for (const pedido of pedidos) {
      if (!pedido.id) continue;
      const avarias = await request.get(
        `http://localhost:8080/api/v1/pedidos/${pedido.id}/avarias`,
        {
          headers: hOp,
        },
      );
      if (avarias.ok()) {
        const lista = (await avarias.json()) as Array<{ id?: number; status?: string }>;
        for (const avaria of lista) {
          if (avaria.id == null || avaria.status === 'ENCERRADA') continue;
          await request.post(`http://localhost:8080/api/v1/avarias/${avaria.id}/encerrar`, {
            headers: hOp,
            data: { justificativa: 'Encerramento do teste' },
          });
        }
      }
      await request.post(`http://localhost:8080/api/v1/pedidos/${pedido.id}/ocorrencias`, {
        headers: hOp,
        data: { tipo: 'ENTREGUE', descricao: 'Encerramento da entrega de teste' },
      });
    }
    await request.post(`http://localhost:8080/api/v1/viagens/${item.id}/finalizar`, {
      headers: hOp,
    });
  }
  const criarVeiculo = () => {
    const n = Math.floor(Math.random() * 1000000);
    return request.post('http://localhost:8080/api/v1/veiculos', {
      headers: { Authorization: `Bearer ${manut}` },
      data: {
        placa: `ENT${String(n % 10000).padStart(4, '0')}`,
        renavam: `4${String(n).padStart(9, '0')}0`,
        chassi: `9BWZZZ377EN${String(n).padStart(6, '0')}`,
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
  const clientes = await request.get('http://localhost:8080/api/v1/clientes?page=0&size=1', {
    headers: hOp,
  });
  const centros = await request.get(
    'http://localhost:8080/api/v1/centros-distribuicao?page=0&size=1',
    {
      headers: hOp,
    },
  );
  const idCliente = ((await clientes.json()) as { content: Array<{ id?: number }> }).content[0]?.id;
  const idCd = ((await centros.json()) as { content: Array<{ id?: number }> }).content[0]?.id;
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
      destinatario: { tipoPessoa: 'J', documento: '12345678000195', nome: 'Destino E2E', endereco },
      itens: [{ descricao: 'Volume', quantidade: 1, pesoKg: 10, volumeM3: 1, valorDeclarado: 10 }],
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
  const agora = new Date().toISOString();
  for (const dados of [
    {
      tipo: 'MDFE',
      serie: '1',
      numero: (Date.now() % 100000) + 1,
      chaveAcesso: chaveFiscal('58'),
      protocolo: 'PROTMDFE',
      dataEmissao: agora,
      valorTotal: 1000,
    },
    {
      tipo: 'CTE',
      serie: '1',
      numero: 1,
      chaveAcesso: chaveFiscal('57'),
      protocolo: 'PROTCTE',
      dataEmissao: agora,
      valorTotal: 800,
      pedidoId,
    },
  ]) {
    const doc = await request.post(
      `http://localhost:8080/api/v1/viagens/${viagem.id}/documentos-fiscais`,
      {
        headers: { Authorization: `Bearer ${fin}` },
        multipart: {
          dados: {
            name: 'dados.json',
            mimeType: 'application/json',
            buffer: Buffer.from(JSON.stringify(dados)),
          },
          xml: { name: 'doc.xml', mimeType: 'application/xml', buffer: Buffer.from('<doc/>') },
        },
      },
    );
    if (!doc.ok()) expect(doc.ok(), await doc.text()).toBeTruthy();
  }
  const iniciada = await request.post(`http://localhost:8080/api/v1/viagens/${viagem.id}/iniciar`, {
    headers: hOp,
  });
  if (!iniciada.ok()) expect(iniciada.ok(), await iniciada.text()).toBeTruthy();
  return { viagemId: viagem.id ?? '', pedidoId, tokenOp: op, tokenFin: fin };
}

async function entrar(page: Page) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill(EMAIL);
  await page.getByLabel('Senha').fill('Demo@12345');
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).toHaveURL(/\/motorista\/viagem$/);
}

async function encerrar(request: APIRequestContext, tokenOp: string, viagemId: string) {
  if (!viagemId) return;
  const h = { Authorization: `Bearer ${tokenOp}` };
  const atual = await request.get(`http://localhost:8080/api/v1/viagens/${viagemId}`, {
    headers: h,
  });
  if (!atual.ok()) return;
  const corpo = (await atual.json()) as { status?: string; pedidos?: Array<{ id?: string }> };
  if (corpo.status === 'PLANEJADA') {
    await request.post(`http://localhost:8080/api/v1/viagens/${viagemId}/cancelar`, { headers: h });
    return;
  }
  if (corpo.status === 'EM_ROTA') {
    for (const pedido of corpo.pedidos ?? []) {
      if (!pedido.id) continue;
      const avarias = await request.get(
        `http://localhost:8080/api/v1/pedidos/${pedido.id}/avarias`,
        { headers: h },
      );
      if (avarias.ok()) {
        const lista = (await avarias.json()) as Array<{ id?: number; status?: string }>;
        for (const avaria of lista) {
          if (avaria.id == null || avaria.status === 'ENCERRADA') continue;
          await request.post(`http://localhost:8080/api/v1/avarias/${avaria.id}/encerrar`, {
            headers: h,
            data: { justificativa: 'Encerramento do teste' },
          });
        }
      }
      await request.post(`http://localhost:8080/api/v1/pedidos/${pedido.id}/ocorrencias`, {
        headers: h,
        data: { tipo: 'ENTREGUE', descricao: 'Encerramento do teste' },
      });
    }
    await request.post(`http://localhost:8080/api/v1/viagens/${viagemId}/finalizar`, {
      headers: h,
    });
  }
}

const png = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==',
  'base64',
);

test.describe.configure({ mode: 'serial' });

test('entrega em até 3 toques (2 no caminho feliz)', async ({ page, request }) => {
  test.setTimeout(120_000);
  const viagem = await preparar(request);
  let contagemDeToques = 0;
  const toque = async (alvo: { click: () => Promise<void> }) => {
    contagemDeToques += 1;
    await alvo.click();
  };
  try {
    await entrar(page);
    await toque(page.getByRole('button', { name: 'Confirmar entrega' }));
    await expect(page.getByRole('heading', { name: 'Confirmar entrega' })).toBeVisible();
    await page.getByLabel('Nome de quem recebeu').fill('Recebedor E2E');
    await page.getByLabel('Documento de quem recebeu').fill('123');
    await page.getByLabel('Adicionar foto').setInputFiles({
      name: 'foto.png',
      mimeType: 'image/png',
      buffer: png,
    });
    await toque(page.getByRole('button', { name: 'Confirmar entrega' }));
    await expect(page.getByRole('heading', { name: 'Entrega concluída' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Voltar para minha viagem' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Próxima entrega' })).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Finalizar viagem' })).toHaveCount(0);
    const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
    const consulta = await request.get('http://localhost:8080/api/v1/motorista/minha-viagem', {
      headers: { Authorization: `Bearer ${token ?? ''}` },
    });
    expect(consulta.ok()).toBeTruthy();
    const corpo = (await consulta.json()) as { entregas?: Array<{ pendente?: boolean }> };
    expect(corpo.entregas?.every((item) => item.pendente === false)).toBe(true);
    console.log(`contagemDeToques=${contagemDeToques}`);
    expect(contagemDeToques).toBeLessThanOrEqual(3);
  } finally {
    await encerrar(request, viagem.tokenOp, viagem.viagemId);
  }
});

test(
  'falha só da foto mantém a entrega registrada',
  { annotation: { type: 'http', description: '422' } },
  async ({ page, request }) => {
    test.setTimeout(120_000);
    const viagem = await preparar(request);
    try {
      await page.route('**/api/v1/ocorrencias/**/comprovantes**', (rota) =>
        rota.fulfill({
          status: 422,
          contentType: 'application/json',
          body: '{"detail":"foto recusada"}',
        }),
      );
      await entrar(page);
      await page.getByRole('button', { name: 'Confirmar entrega' }).click();
      await page.getByLabel('Nome de quem recebeu').fill('Recebedor E2E');
      await page.getByLabel('Documento de quem recebeu').fill('123');
      await page.getByLabel('Adicionar foto').setInputFiles({
        name: 'foto.png',
        mimeType: 'image/png',
        buffer: png,
      });
      await page.getByRole('button', { name: 'Confirmar entrega' }).click();
      await expect(page.getByText('Entrega registrada. A foto não foi enviada.')).toBeVisible();
      await expect(page.getByRole('button', { name: 'Enviar foto de novo' })).toBeVisible();
      await page.getByRole('button', { name: 'Continuar sem foto' }).click();
      await expect(page.getByRole('heading', { name: 'Entrega concluída' })).toBeVisible();
    } finally {
      await encerrar(request, viagem.tokenOp, viagem.viagemId);
    }
  },
);

test(
  'falha do registro não envia a entrega',
  { annotation: { type: 'http', description: '422' } },
  async ({ page, request }) => {
    test.setTimeout(120_000);
    const viagem = await preparar(request);
    try {
      await page.route('**/entregar**', (rota) =>
        rota.fulfill({ status: 422, contentType: 'application/json', body: '{"detail":"falhou"}' }),
      );
      await entrar(page);
      await page.getByRole('button', { name: 'Confirmar entrega' }).click();
      await page.getByRole('button', { name: 'Confirmar entrega' }).click();
      await expect(page.getByText('Nada foi enviado')).toBeVisible();
      await expect(page.getByRole('button', { name: 'Tentar de novo' })).toBeVisible();
      const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
      const consulta = await request.get('http://localhost:8080/api/v1/motorista/minha-viagem', {
        headers: { Authorization: `Bearer ${token ?? ''}` },
      });
      const corpo = (await consulta.json()) as { entregas?: Array<{ pendente?: boolean }> };
      expect(corpo.entregas?.some((item) => item.pendente)).toBe(true);
    } finally {
      await encerrar(request, viagem.tokenOp, viagem.viagemId);
    }
  },
);

async function abrirProblema(page: Page) {
  await page.getByRole('button', { name: 'Registrar problema' }).click();
  await page.getByLabel('Descrição').fill('Volume avariado');
}

test('problema com foto registra a ocorrência e o comprovante', async ({ page, request }) => {
  test.setTimeout(120_000);
  const viagem = await preparar(request);
  try {
    await entrar(page);
    await abrirProblema(page);
    await page.getByLabel('Adicionar foto').setInputFiles({
      name: 'foto.png',
      mimeType: 'image/png',
      buffer: png,
    });
    await page.getByLabel('Nome de quem recebeu').fill('Recebedor E2E');
    await page.getByLabel('Documento de quem recebeu').fill('123');
    await page.getByRole('button', { name: 'Enviar problema' }).click();
    await expect(page.getByRole('button', { name: 'Enviar problema' })).toHaveCount(0);
    await expect(page.getByText('Ocorrência registrada. A foto não foi enviada.')).toHaveCount(0);
    const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
    const consulta = await request.get(
      `http://localhost:8080/api/v1/pedidos/${viagem.pedidoId}/ocorrencias`,
      { headers: { Authorization: `Bearer ${token ?? ''}` } },
    );
    expect(consulta.ok()).toBeTruthy();
    const itens = (await consulta.json()) as Array<{
      tipo?: string;
      comprovantes?: unknown[];
    }>;
    const avaria = itens.find((item) => item.tipo === 'AVARIA');
    expect(avaria?.comprovantes?.length).toBeGreaterThan(0);
  } finally {
    await encerrar(request, viagem.tokenOp, viagem.viagemId);
  }
});

test(
  'falha só da foto do problema mantém a ocorrência',
  { annotation: { type: 'http', description: '422' } },
  async ({ page, request }) => {
    test.setTimeout(120_000);
    const viagem = await preparar(request);
    try {
      await page.route('**/api/v1/ocorrencias/**/comprovantes**', (rota) =>
        rota.fulfill({
          status: 422,
          contentType: 'application/json',
          body: '{"detail":"foto recusada"}',
        }),
      );
      await entrar(page);
      await abrirProblema(page);
      await page.getByLabel('Adicionar foto').setInputFiles({
        name: 'foto.png',
        mimeType: 'image/png',
        buffer: png,
      });
      await page.getByLabel('Nome de quem recebeu').fill('Recebedor E2E');
      await page.getByLabel('Documento de quem recebeu').fill('123');
      await page.getByRole('button', { name: 'Enviar problema' }).click();
      await expect(page.getByText('Ocorrência registrada. A foto não foi enviada.')).toBeVisible();
      await expect(page.getByRole('button', { name: 'Enviar foto de novo' })).toBeVisible();
      await page.getByRole('button', { name: 'Continuar sem foto' }).click();
      const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
      const consulta = await request.get(
        `http://localhost:8080/api/v1/pedidos/${viagem.pedidoId}/ocorrencias`,
        { headers: { Authorization: `Bearer ${token ?? ''}` } },
      );
      const itens = (await consulta.json()) as Array<{ tipo?: string; comprovantes?: unknown[] }>;
      const avaria = itens.find((item) => item.tipo === 'AVARIA');
      expect(avaria).toBeTruthy();
      expect(avaria?.comprovantes?.length ?? 0).toBe(0);
    } finally {
      await encerrar(request, viagem.tokenOp, viagem.viagemId);
    }
  },
);

test(
  'falha do registro do problema não cria a ocorrência',
  { annotation: { type: 'http', description: '422' } },
  async ({ page, request }) => {
    test.setTimeout(120_000);
    const viagem = await preparar(request);
    try {
      await page.route('**/api/v1/pedidos/**/ocorrencias', (rota) => {
        if (rota.request().method() === 'POST') {
          return rota.fulfill({
            status: 422,
            contentType: 'application/json',
            body: '{"detail":"falhou"}',
          });
        }
        return rota.continue();
      });
      await entrar(page);
      await abrirProblema(page);
      await page.getByRole('button', { name: 'Enviar problema' }).click();
      await expect(page.getByText('Nada foi enviado')).toBeVisible();
      await expect(page.getByRole('button', { name: 'Tentar de novo' })).toBeVisible();
      const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
      const consulta = await request.get('http://localhost:8080/api/v1/motorista/minha-viagem', {
        headers: { Authorization: `Bearer ${token ?? ''}` },
      });
      const corpo = (await consulta.json()) as { entregas?: Array<{ pendente?: boolean }> };
      expect(corpo.entregas?.some((item) => item.pendente)).toBe(true);
    } finally {
      await encerrar(request, viagem.tokenOp, viagem.viagemId);
    }
  },
);

test('problema sem foto registra só tipo e descrição', async ({ page, request }) => {
  test.setTimeout(120_000);
  const viagem = await preparar(request);
  const corpos: string[] = [];
  page.on('request', (pedido) => {
    if (pedido.method() !== 'POST' || !pedido.url().includes('/pedidos/')) return;
    if (!pedido.url().includes('/ocorrencias')) return;
    corpos.push(pedido.postData() ?? '');
  });
  try {
    await entrar(page);
    await abrirProblema(page);
    await expect(page.getByLabel('Nome de quem recebeu')).toHaveCount(0);
    await expect(page.getByLabel('Documento de quem recebeu')).toHaveCount(0);
    await page.getByRole('radio', { name: 'Atraso' }).check();
    await page.getByRole('button', { name: 'Enviar problema' }).click();
    await expect(page.getByRole('button', { name: 'Enviar problema' })).toHaveCount(0);
    expect(corpos).toEqual([JSON.stringify({ tipo: 'ATRASO', descricao: 'Volume avariado' })]);
    const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
    const consulta = await request.get(
      `http://localhost:8080/api/v1/pedidos/${viagem.pedidoId}/ocorrencias`,
      { headers: { Authorization: `Bearer ${token ?? ''}` } },
    );
    expect(consulta.ok()).toBeTruthy();
    const itens = (await consulta.json()) as Array<{ tipo?: string }>;
    expect(itens.some((item) => item.tipo === 'ATRASO')).toBe(true);
  } finally {
    await encerrar(request, viagem.tokenOp, viagem.viagemId);
  }
});

test('problema com foto envia os dois POST com os campos', async ({ page, request }) => {
  test.setTimeout(120_000);
  const viagem = await preparar(request);
  const vistos: Array<{ url: string; corpo: string; tipo: string }> = [];
  page.on('request', (pedido) => {
    if (pedido.method() !== 'POST') return;
    const url = pedido.url();
    const eOcorrencia = url.includes('/pedidos/') && url.includes('/ocorrencias');
    if (!eOcorrencia && !url.includes('/comprovantes')) return;
    const buffer = pedido.postDataBuffer();
    vistos.push({
      url,
      corpo: buffer ? buffer.toString('utf8') : (pedido.postData() ?? ''),
      tipo: pedido.headers()['content-type'] ?? '',
    });
  });
  try {
    await entrar(page);
    await abrirProblema(page);
    await page.getByLabel('Adicionar foto').setInputFiles({
      name: 'foto.png',
      mimeType: 'image/png',
      buffer: png,
    });
    await page.getByLabel('Nome de quem recebeu').fill('Recebedor E2E');
    await page.getByLabel('Documento de quem recebeu').fill('123');
    await page.getByRole('button', { name: 'Enviar problema' }).click();
    await expect(page.getByRole('button', { name: 'Enviar problema' })).toHaveCount(0);
    const ocorrencia = vistos.find((item) => item.url.includes('/pedidos/'));
    const comprovante = vistos.find((item) => item.url.includes('/comprovantes'));
    expect(JSON.parse(ocorrencia?.corpo ?? '{}')).toEqual({
      tipo: 'AVARIA',
      descricao: 'Volume avariado',
    });
    const params = new URL(comprovante?.url ?? 'http://localhost/').searchParams;
    expect(params.get('tipo')).toBe('FOTO');
    expect(params.get('nomeRecebedor')).toBe('Recebedor E2E');
    expect(params.get('documentoRecebedor')).toBe('123');
    expect(comprovante?.tipo).toContain('multipart/form-data');
    const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
    const consulta = await request.get(
      `http://localhost:8080/api/v1/pedidos/${viagem.pedidoId}/ocorrencias`,
      { headers: { Authorization: `Bearer ${token ?? ''}` } },
    );
    const itens = (await consulta.json()) as Array<{ tipo?: string; comprovantes?: unknown[] }>;
    expect(itens.find((item) => item.tipo === 'AVARIA')?.comprovantes?.length).toBeGreaterThan(0);
  } finally {
    await encerrar(request, viagem.tokenOp, viagem.viagemId);
  }
});

test(
  'comprovante com nome e documento vazios',
  { annotation: { type: 'http', description: '400' } },
  async ({ page, request }) => {
    test.setTimeout(120_000);
    const viagem = await preparar(request);
    let statusComprovante = 0;
    let corpoComprovante = '';
    let urlVazia = '';
    await page.route('**/api/v1/ocorrencias/**/comprovantes**', async (rota) => {
      const url = new URL(rota.request().url());
      url.searchParams.set('nomeRecebedor', '');
      url.searchParams.set('documentoRecebedor', '');
      urlVazia = url.toString();
      const resposta = await rota.fetch({ url: urlVazia });
      statusComprovante = resposta.status();
      corpoComprovante = await resposta.text();
      await rota.fulfill({
        status: resposta.status(),
        contentType: resposta.headers()['content-type'] ?? 'application/json',
        body: corpoComprovante,
      });
    });
    try {
      await entrar(page);
      await abrirProblema(page);
      await page.getByLabel('Adicionar foto').setInputFiles({
        name: 'foto.png',
        mimeType: 'image/png',
        buffer: png,
      });
      await page.getByLabel('Nome de quem recebeu').fill('Recebedor E2E');
      await page.getByLabel('Documento de quem recebeu').fill('123');
      await page.getByRole('button', { name: 'Enviar problema' }).click();
      await expect(page.getByText('Ocorrência registrada. A foto não foi enviada.')).toBeVisible();
      console.log(
        `comprovanteVazio url=${urlVazia} status=${statusComprovante} corpo=${corpoComprovante}`,
      );
      expect(urlVazia).toContain('nomeRecebedor=&documentoRecebedor=');
      expect(statusComprovante).toBe(400);
      expect(corpoComprovante).toContain('Validation failure');
      await expect(page.getByText('Validation failure')).toHaveCount(0);
    } finally {
      await encerrar(request, viagem.tokenOp, viagem.viagemId);
    }
  },
);

type PosicaoViagem = {
  id?: string;
  viagemId?: string;
  latitude?: number;
  longitude?: number;
  capturadoEm?: string;
  recebidoEm?: string;
};

test.describe('posições de GPS', () => {
  test('trilha é gravada e volta em ordem cronológica, não na ordem de envio', async ({
    request,
  }) => {
    test.setTimeout(120_000);
    const viagem = await preparar(request);
    const posicoes = `http://localhost:8080/api/v1/motorista/viagens/${viagem.viagemId}/posicoes`;
    const h = { Authorization: `Bearer ${await tokenDe(request, EMAIL, 'Demo@12345')}` };
    try {
      const vazia = await request.get(posicoes, { headers: h });
      if (!vazia.ok()) expect(vazia.ok(), await vazia.text()).toBeTruthy();
      expect(await vazia.json()).toEqual([]);

      const agora = Date.now();
      const enviadas = [
        { latitude: -23.61, longitude: -46.71, capturadoEm: agora - 6 * 60_000 },
        { latitude: -23.62, longitude: -46.72, capturadoEm: agora },
        { latitude: -23.6, longitude: -46.7, capturadoEm: agora - 3 * 60_000 },
      ];
      for (const posicao of enviadas) {
        const resposta = await request.post(posicoes, {
          headers: h,
          data: { ...posicao, capturadoEm: new Date(posicao.capturadoEm).toISOString() },
        });
        if (!resposta.ok()) expect(resposta.ok(), await resposta.text()).toBeTruthy();
        expect(resposta.status()).toBe(201);
      }

      const leitura = await request.get(posicoes, { headers: h });
      if (!leitura.ok()) expect(leitura.ok(), await leitura.text()).toBeTruthy();
      const trilha = (await leitura.json()) as PosicaoViagem[];
      expect(trilha).toHaveLength(3);

      const capturas = trilha.map((posicao) => new Date(posicao.capturadoEm ?? 0).getTime());
      const ordemDeEnvio = enviadas.map((posicao) => posicao.capturadoEm);
      expect(capturas).toEqual([...ordemDeEnvio].sort((a, b) => a - b));
      expect(capturas).not.toEqual(ordemDeEnvio);
      expect(trilha.every((posicao) => posicao.viagemId === viagem.viagemId)).toBe(true);
      expect(
        trilha.every(
          (posicao) => typeof posicao.id === 'string' && typeof posicao.recebidoEm === 'string',
        ),
      ).toBe(true);
    } finally {
      await encerrar(request, viagem.tokenOp, viagem.viagemId);
    }
  });

  test(
    'outro motorista não lê nem grava posição desta viagem',
    { annotation: { type: 'http', description: '403' } },
    async ({ request }) => {
      test.setTimeout(120_000);
      const viagem = await preparar(request);
      const posicoes = `http://localhost:8080/api/v1/motorista/viagens/${viagem.viagemId}/posicoes`;
      const alheio = {
        Authorization: `Bearer ${await tokenDe(request, 'motorista2@translog.local', 'Demo@12345')}`,
      };
      const dono = { Authorization: `Bearer ${await tokenDe(request, EMAIL, 'Demo@12345')}` };
      try {
        const leitura = await request.get(posicoes, { headers: alheio });
        expect(leitura.status()).toBe(403);

        const escrita = await request.post(posicoes, {
          headers: alheio,
          data: { latitude: -23.5, longitude: -46.6, capturadoEm: new Date().toISOString() },
        });
        expect(escrita.status()).toBe(403);

        const trilha = await request.get(posicoes, { headers: dono });
        if (!trilha.ok()) expect(trilha.ok(), await trilha.text()).toBeTruthy();
        expect(await trilha.json()).toEqual([]);
      } finally {
        await encerrar(request, viagem.tokenOp, viagem.viagemId);
      }
    },
  );
});
