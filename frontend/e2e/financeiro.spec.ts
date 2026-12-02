import { expect, test } from './fixture';
import type { APIRequestContext, Page } from 'playwright';

const EMAIL_MOTORISTA = 'e2e.financeiro.viagem@translog.local';
const CPF_MOTORISTA = '90123456770';

async function entrar(page: Page, email: string) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill(email);
  await page.getByLabel('Senha').fill('Demo@12345');
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}

async function tokenDe(request: APIRequestContext, email: string, senha: string) {
  const login = await request.post('http://localhost:8080/api/v1/auth/login', {
    data: { email, senha },
  });
  expect(login.ok()).toBeTruthy();
  return ((await login.json()) as { accessToken?: string }).accessToken ?? '';
}

async function motoristaExclusivo(request: APIRequestContext) {
  const admin = await tokenDe(request, 'admin@translog.local', 'Admin@12345');
  const operacional = await tokenDe(request, 'operacional@translog.local', 'Demo@12345');
  const hAdmin = { Authorization: `Bearer ${admin}` };
  const hOp = { Authorization: `Bearer ${operacional}` };
  const usuarios = await request.get('http://localhost:8080/api/v1/usuarios?page=0&size=100', {
    headers: hAdmin,
  });
  expect(usuarios.ok()).toBeTruthy();
  const listaUsuarios = (
    (await usuarios.json()) as { content: Array<{ id?: number; email?: string }> }
  ).content;
  let idUsuario = listaUsuarios.find((item) => item.email === EMAIL_MOTORISTA)?.id;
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
        nome: 'Motorista E2E Financeiro',
        email: EMAIL_MOTORISTA,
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
  const motoristas = await request.get('http://localhost:8080/api/v1/motoristas?page=0&size=100', {
    headers: hOp,
  });
  expect(motoristas.ok()).toBeTruthy();
  const lista = ((await motoristas.json()) as { content: Array<{ id?: string; nome?: string }> })
    .content;
  const existente = lista.find((item) => item.nome === 'Motorista E2E Financeiro')?.id;
  if (existente) {
    const aptidao = await request.get(
      `http://localhost:8080/api/v1/motoristas/${existente}/aptidao`,
      {
        headers: hOp,
      },
    );
    expect(aptidao.ok()).toBeTruthy();
    if (((await aptidao.json()) as { apto?: boolean }).apto) return existente;
  }
  const regras = await request.get('http://localhost:8080/api/v1/regras-jornada', { headers: hOp });
  expect(regras.ok()).toBeTruthy();
  const idRegra = ((await regras.json()) as Array<{ id?: number }>)[0]?.id;
  const motorista = await request.post('http://localhost:8080/api/v1/motoristas', {
    headers: hOp,
    data: {
      idUsuario,
      nome: 'Motorista E2E Financeiro',
      cpf: CPF_MOTORISTA,
      telefone: '81999990000',
      email: EMAIL_MOTORISTA,
      tipoVinculo: 'TERCEIRIZADO',
      empresaTerceirizada: 'E2E',
      idRegraJornada: idRegra,
    },
  });
  expect(motorista.ok()).toBeTruthy();
  const id = ((await motorista.json()) as { id?: string }).id ?? '';
  for (const documento of [
    {
      tipo: 'CNH',
      numero: 'E2EFINANCEIRO1',
      categoria: 'E',
      dataEmissao: '2026-01-01',
      dataValidade: '2028-01-01',
    },
    {
      tipo: 'EXAME_TOXICOLOGICO',
      numero: 'E2EFINANCEIRO2',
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

async function pedidoExclusivo(request: APIRequestContext, token: string) {
  const cabecalho = { Authorization: `Bearer ${token}` };
  const clientes = await request.get('http://localhost:8080/api/v1/clientes?page=0&size=1', {
    headers: cabecalho,
  });
  const centros = await request.get(
    'http://localhost:8080/api/v1/centros-distribuicao?page=0&size=1',
    { headers: cabecalho },
  );
  expect(clientes.ok() && centros.ok()).toBeTruthy();
  const idCliente = ((await clientes.json()) as { content: Array<{ id?: number }> }).content[0]?.id;
  const idCd = ((await centros.json()) as { content: Array<{ id?: number }> }).content[0]?.id;
  const endereco = {
    logradouro: 'Rua do Teste',
    numero: '100',
    bairro: 'Centro',
    cidade: 'Recife',
    uf: 'PE',
    cep: '50010000',
    latitude: -8.05,
    longitude: -34.9,
    codigoIbge: '2611606',
  };
  const criado = await request.post('http://localhost:8080/api/v1/pedidos', {
    headers: cabecalho,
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
      itens: [
        {
          descricao: 'Volume de teste',
          quantidade: 1,
          pesoKg: 10,
          volumeM3: 1,
          valorDeclarado: 10,
        },
      ],
    },
  });
  if (!criado.ok()) expect(criado.ok(), await criado.text()).toBeTruthy();
  return (await criado.json()) as { id?: string; idCd?: number };
}

async function veiculoExclusivo(request: APIRequestContext) {
  const token = await tokenDe(request, 'manutencao@translog.local', 'Demo@12345');
  const cabecalho = { Authorization: `Bearer ${token}` };
  const criarVeiculo = () => {
    const n = Math.floor(Math.random() * 1000000);
    return request.post('http://localhost:8080/api/v1/veiculos', {
      headers: cabecalho,
      data: {
        placa: `FIN${String(n % 10000).padStart(4, '0')}`,
        renavam: `1${String(n).padStart(9, '0')}0`,
        chassi: `9BWZZZ377VF${String(n).padStart(6, '0')}`,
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

test('financeiro registra um pagamento e o status muda', async ({ page, request }) => {
  let viagemId = '';
  let tokenOp = '';
  try {
    const loginOp = await request.post('http://localhost:8080/api/v1/auth/login', {
      data: { email: 'operacional@translog.local', senha: 'Demo@12345' },
    });
    expect(loginOp.ok()).toBeTruthy();
    tokenOp = ((await loginOp.json()) as { accessToken?: string }).accessToken ?? '';
    const cabecalho = { Authorization: `Bearer ${tokenOp}` };
    const pedido = await pedidoExclusivo(request, tokenOp);
    const veiculoId = await veiculoExclusivo(request);
    const motoristaId = await motoristaExclusivo(request);
    expect(pedido?.id && pedido.idCd && motoristaId && veiculoId).toBeTruthy();
    const presas = await request.get(
      `http://localhost:8080/api/v1/viagens?page=0&size=20&status=PLANEJADA&motoristaId=${motoristaId}`,
      { headers: cabecalho },
    );
    expect(presas.ok()).toBeTruthy();
    for (const presa of (
      (await presas.json()) as { content: Array<{ id?: string; codigoViagem?: string }> }
    ).content) {
      if (!presa.id || presa.codigoViagem === 'VG-DEMO-1') continue;
      await request.post(`http://localhost:8080/api/v1/viagens/${presa.id}/cancelar`, {
        headers: cabecalho,
      });
    }
    const criada = await request.post('http://localhost:8080/api/v1/viagens', {
      headers: cabecalho,
      data: {
        pedidos: [pedido?.id],
        veiculoId,
        motoristaId,
        idCd: pedido?.idCd,
        dataSaidaPrevista: '2026-12-20T12:00:00Z',
      },
    });
    if (!criada.ok()) expect(criada.ok(), await criada.text()).toBeTruthy();
    viagemId = ((await criada.json()) as { id?: string }).id ?? '';
    expect(viagemId).toBeTruthy();

    await entrar(page, 'financeiro@translog.local');
    await page.goto('/faturamento');
    await expect(page.getByRole('heading', { name: 'Faturamento' })).toBeVisible();
    await expect(page.getByText('Não há seleção de pedidos elegíveis.')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Nova fatura' })).toHaveCount(0);
    const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
    const descricao = `e2e-pagamento-${Date.now()}`;
    const custo = await page.request.post(
      `http://localhost:8080/api/v1/viagens/${viagemId}/custos`,
      {
        headers: { Authorization: `Bearer ${token ?? ''}` },
        data: { tipo: 'OUTRO', descricao, valorEstimado: 15 },
      },
    );
    expect(custo.ok()).toBeTruthy();
    const criado = (await custo.json()) as { id: number };
    const realizado = await page.request.put(
      `http://localhost:8080/api/v1/viagens/${viagemId}/custos/${criado.id}/realizado`,
      {
        headers: { Authorization: `Bearer ${token ?? ''}` },
        data: { valorRealizado: 15 },
      },
    );
    expect(realizado.ok()).toBeTruthy();
    await page.goto('/lancamentos');
    await page.getByRole('button', { name: 'A pagar' }).click();
    const linha = page.getByRole('row', { name: descricao });
    await linha.getByRole('button', { name: descricao }).click();
    const hoje = new Date();
    const data = `${hoje.getFullYear()}-${String(hoje.getMonth() + 1).padStart(2, '0')}-${String(hoje.getDate()).padStart(2, '0')}`;
    await page.getByLabel('Data de liquidação').fill(data);
    await page.getByRole('button', { name: 'Marcar como pago' }).click();
    await expect(linha.getByText('PAGO')).toBeVisible();
  } finally {
    if (viagemId && tokenOp) {
      await request.post(`http://localhost:8080/api/v1/viagens/${viagemId}/cancelar`, {
        headers: { Authorization: `Bearer ${tokenOp}` },
      });
    }
  }
});

test('gestão não vê o financeiro e o liquidar direto responde 403', async ({ page }) => {
  await entrar(page, 'gestao@translog.local');
  await expect(page.getByRole('link', { name: 'Faturamento' })).toHaveCount(0);
  await expect(page.getByRole('link', { name: 'Lançamentos' })).toHaveCount(0);
  const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
  const resposta = await page.request.put('http://localhost:8080/api/v1/lancamentos/1/liquidar', {
    headers: { Authorization: `Bearer ${token ?? ''}` },
    data: { dataLiquidacao: '2026-11-25' },
  });
  expect(resposta.status()).toBe(403);
  const corpo = (await resposta.json()) as { detail?: string };
  expect(corpo.detail).toBe('Sem permissão para esta operação');
});
