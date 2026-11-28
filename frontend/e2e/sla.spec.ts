import { expect, test } from './fixture';
import type { APIRequestContext, Page } from 'playwright';

const EMAIL = 'e2e.sla@translog.local';
const NOME = 'Motorista E2E SLA';
const CPF = '52998224725';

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

async function motorista(request: APIRequestContext) {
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
        telefone: '81999990021',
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
  const criado = await request.post('http://localhost:8080/api/v1/motoristas', {
    headers: hOp,
    data: {
      idUsuario,
      nome: NOME,
      cpf: CPF,
      telefone: '81999990021',
      email: EMAIL,
      tipoVinculo: 'TERCEIRIZADO',
      empresaTerceirizada: 'E2E',
      idRegraJornada: idRegra,
    },
  });
  if (!criado.ok()) expect(criado.ok(), await criado.text()).toBeTruthy();
  const id = ((await criado.json()) as { id?: string }).id ?? '';
  for (const documento of [
    {
      tipo: 'CNH',
      numero: 'E2ESLA1',
      categoria: 'E',
      dataEmissao: '2026-01-01',
      dataValidade: '2028-01-01',
    },
    {
      tipo: 'EXAME_TOXICOLOGICO',
      numero: 'E2ESLA2',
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

async function pedidoDe(
  request: APIRequestContext,
  hOp: { Authorization: string },
  idCliente: number,
  idCd: number,
) {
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
  return (await pedido.json()) as { id?: string; numeroPedido?: string };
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
  if (corpo.status !== 'EM_ROTA') return;
  for (const pedido of corpo.pedidos ?? []) {
    if (!pedido.id) continue;
    const avarias = await request.get(`http://localhost:8080/api/v1/pedidos/${pedido.id}/avarias`, {
      headers: h,
    });
    if (avarias.ok()) {
      const lista = (await avarias.json()) as Array<{ id?: number; status?: string }>;
      for (const avaria of lista) {
        if (avaria.id == null || avaria.status === 'ENCERRADA') continue;
        await request.post(`http://localhost:8080/api/v1/avarias/${avaria.id}/encerrar`, {
          headers: h,
          data: { justificativa: 'Encerramento do teste de SLA' },
        });
      }
    }
    const ocorrencias = await request.get(
      `http://localhost:8080/api/v1/pedidos/${pedido.id}/ocorrencias`,
      { headers: h },
    );
    const tipos = ((await ocorrencias.json()) as Array<{ tipo?: string }>).map((item) => item.tipo);
    if (!tipos.includes('ENTREGUE') && !tipos.includes('AVARIA') && !tipos.includes('DEVOLUCAO')) {
      await request.post(`http://localhost:8080/api/v1/pedidos/${pedido.id}/ocorrencias`, {
        headers: h,
        data: { tipo: 'ENTREGUE', descricao: 'Encerramento do teste de SLA' },
      });
    }
  }
  await request.post(`http://localhost:8080/api/v1/viagens/${viagemId}/finalizar`, { headers: h });
}

async function entrar(page: Page, email: string) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill(email);
  await page.getByLabel('Senha').fill('Demo@12345');
  await page.getByRole('button', { name: 'Entrar' }).click();
}

test('a diretoria não abre a tela de SLA', async ({ page }) => {
  await entrar(page, 'diretoria@translog.local');
  await expect(page).not.toHaveURL(/\/login$/);
  await expect(page.getByRole('link', { name: 'SLA e ocorrências' })).toHaveCount(0);
  await page.goto('/sla');
  await expect(page).toHaveURL(/\/sem-permissao$/);
});

test(
  'a trilha mostra o atraso uma vez, a avaria uma vez e a entrega sem pontos vazios',
  { annotation: { type: 'http', description: '404' } },
  async ({ page, request }) => {
    test.setTimeout(120_000);
    const op = await tokenDe(request, 'operacional@translog.local', 'Demo@12345');
    const fin = await tokenDe(request, 'financeiro@translog.local', 'Demo@12345');
    const manut = await tokenDe(request, 'manutencao@translog.local', 'Demo@12345');
    const hOp = { Authorization: `Bearer ${op}` };
    const motoristaId = await motorista(request);
    const presas = await request.get(
      `http://localhost:8080/api/v1/viagens?page=0&size=20&status=EM_ROTA&motoristaId=${motoristaId}`,
      { headers: hOp },
    );
    for (const item of (
      (await presas.json()) as { content: Array<{ id?: string; codigoViagem?: string }> }
    ).content) {
      if (!item.id || item.codigoViagem === 'VG-DEMO-1') continue;
      await encerrar(request, op, item.id);
    }
    const n = Date.now() % 10000;
    const veiculo = await request.post('http://localhost:8080/api/v1/veiculos', {
      headers: { Authorization: `Bearer ${manut}` },
      data: {
        placa: `SLA${String(n).padStart(4, '0')}`,
        renavam: `5${String(n).padStart(9, '0')}1`,
        chassi: `9BWZZZ377SL${String(n).padStart(6, '0')}`,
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
    const idCliente =
      ((await clientes.json()) as { content: Array<{ id?: number }> }).content[0]?.id ?? 0;
    const idCd =
      ((await centros.json()) as { content: Array<{ id?: number }> }).content[0]?.id ?? 0;
    const comAvaria = await pedidoDe(request, hOp, idCliente, idCd);
    const semOcorrencia = await pedidoDe(request, hOp, idCliente, idCd);
    const criada = await request.post('http://localhost:8080/api/v1/viagens', {
      headers: hOp,
      data: {
        pedidos: [comAvaria.id, semOcorrencia.id],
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
    const documentos = [
      {
        tipo: 'MDFE',
        serie: '1',
        numero: (Date.now() % 100000) + 3,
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
        protocolo: 'PROTCTE1',
        dataEmissao: agora,
        valorTotal: 800,
        pedidoId: comAvaria.id,
      },
      {
        tipo: 'CTE',
        serie: '1',
        numero: 2,
        chaveAcesso: chaveFiscal('57'),
        protocolo: 'PROTCTE2',
        dataEmissao: agora,
        valorTotal: 800,
        pedidoId: semOcorrencia.id,
      },
    ];
    for (const dados of documentos) {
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
    const iniciada = await request.post(
      `http://localhost:8080/api/v1/viagens/${viagem.id}/iniciar`,
      {
        headers: hOp,
      },
    );
    if (!iniciada.ok()) expect(iniciada.ok(), await iniciada.text()).toBeTruthy();
    const primeiro = await request.post(
      `http://localhost:8080/api/v1/pedidos/${comAvaria.id}/ocorrencias`,
      { headers: hOp, data: { tipo: 'ATRASO', descricao: 'Primeiro atraso' } },
    );
    const repetido = await request.post(
      `http://localhost:8080/api/v1/pedidos/${comAvaria.id}/ocorrencias`,
      { headers: hOp, data: { tipo: 'ATRASO', descricao: 'Segundo atraso' } },
    );
    expect(primeiro.status()).toBe(201);
    expect(repetido.status()).toBe(200);
    expect(((await repetido.json()) as { id?: number }).id).toBe(
      ((await primeiro.json()) as { id?: number }).id,
    );
    const avaria = await request.post(
      `http://localhost:8080/api/v1/pedidos/${comAvaria.id}/ocorrencias`,
      {
        headers: hOp,
        data: { tipo: 'AVARIA', descricao: 'Avaria da trilha' },
      },
    );
    expect(avaria.status()).toBe(201);
    const entrega = await request.post(
      `http://localhost:8080/api/v1/pedidos/${semOcorrencia.id}/ocorrencias`,
      { headers: hOp, data: { tipo: 'ENTREGUE', descricao: 'Entrega sem outros pontos' } },
    );
    expect(entrega.status()).toBe(201);
    try {
      await entrar(page, 'operacional@translog.local');
      await expect(page).toHaveURL(/\/inicio$/);
      await page.goto('/sla');
      await expect(page.getByRole('heading', { name: 'SLA e ocorrências' })).toBeVisible();
      await page
        .getByRole('textbox', { name: 'Buscar pedidos' })
        .fill(comAvaria.numeroPedido ?? '');
      const trilha = page.getByRole('list', { name: 'Trilha de rastreamento' });
      await expect(trilha.locator('[data-trilha="Atraso"]')).toHaveCount(1);
      await expect(trilha.locator('[data-trilha="Avaria"]')).toHaveCount(1);
      await expect(trilha.locator('[data-trilha="Entrega concluída"]')).toHaveCount(0);
      await expect(page.locator('img[alt^="Comprovante"]')).toHaveCount(0);
      await page
        .getByRole('textbox', { name: 'Buscar pedidos' })
        .fill(semOcorrencia.numeroPedido ?? '');
      await expect
        .poll(async () =>
          trilha
            .locator('[data-trilha]')
            .evaluateAll((nos) => nos.map((no) => no.getAttribute('data-trilha'))),
        )
        .toEqual(['Registrado', 'Consolidado', 'Em rota', 'Entrega concluída']);
      const totais = await page
        .locator('[data-contagem]')
        .evaluateAll((nos) => nos.map((no) => Number(no.getAttribute('data-total'))));
      expect(totais.reduce((soma, valor) => soma + valor, 0)).toBe(1);
    } finally {
      await encerrar(request, op, viagem.id ?? '');
    }
  },
);
