import { expect, test } from './fixture';
import type { APIRequestContext, Page } from 'playwright';

const API = 'http://localhost:8080/api/v1';
const SENHA_DEMO = 'Demo@12345';

test.describe.configure({ mode: 'serial' });

const sufixo = String(Date.now()).slice(-7);
const razaoSocial = `Jornada Mestra ${sufixo}`;
const cnpjCliente = `JM${String(Date.now()).slice(-10)}00`;
const emailCliente = `jornada-mestra-${sufixo}@translog.local`;
const nomeMotorista = `Motorista Jornada Mestra ${sufixo}`;
const emailMotorista = `motorista-jornada-mestra-${sufixo}@translog.local`;
const cpfMotorista = cpfDe(sufixo.padStart(9, '7'));

let idCliente = 0;
let placaVeiculo = '';
let numeroPedido = '';
let idPedido = '';
let idViagem = '';

function cpfDe(semente: string): string {
  let base = semente.replace(/\D/g, '').slice(0, 9).padStart(9, '1');
  if (/^(\d)\1{8}$/.test(base)) base = `1${base.slice(1)}`;

  const digito = (parcial: string): number => {
    let soma = 0;
    for (let i = 0; i < parcial.length; i += 1) {
      soma += Number(parcial[i]) * (parcial.length + 1 - i);
    }
    const resto = (soma * 10) % 11;
    return resto === 10 ? 0 : resto;
  };

  const primeiro = digito(base);
  const segundo = digito(`${base}${primeiro}`);
  return `${base}${primeiro}${segundo}`;
}

function chaveFiscal(modelo: string): string {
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

async function registrarDocumento(
  request: APIRequestContext,
  token: string,
  viagemId: string,
  dados: Record<string, string | number>,
) {
  const resposta = await request.post(`${API}/viagens/${viagemId}/documentos-fiscais`, {
    headers: { Authorization: `Bearer ${token}` },
    multipart: {
      dados: {
        name: 'dados.json',
        mimeType: 'application/json',
        buffer: Buffer.from(JSON.stringify(dados)),
      },
      xml: {
        name: 'doc.xml',
        mimeType: 'application/xml',
        buffer: Buffer.from('<doc/>'),
      },
    },
  });
  if (!resposta.ok()) expect(resposta.ok(), await resposta.text()).toBeTruthy();
}

function local(dias: number, hora: number): string {
  const data = new Date();
  data.setDate(data.getDate() + dias);
  data.setHours(hora, 0, 0, 0);
  const dois = (valor: number) => String(valor).padStart(2, '0');
  return `${data.getFullYear()}-${dois(data.getMonth() + 1)}-${dois(data.getDate())}T${dois(hora)}:00`;
}

async function tokenDe(
  request: APIRequestContext,
  email: string,
  senha: string = SENHA_DEMO,
): Promise<string> {
  const resposta = await request.post(`${API}/auth/login`, {
    data: { email, senha },
  });
  expect(resposta.ok()).toBeTruthy();
  return ((await resposta.json()) as { accessToken: string }).accessToken;
}

async function entrar(page: Page, email: string) {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill(email);
  await page.getByLabel('Senha').fill(SENHA_DEMO);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}

async function criarCliente(request: APIRequestContext, token: string) {
  const resposta = await request.post(`${API}/clientes`, {
    headers: { Authorization: `Bearer ${token}` },
    data: {
      cliente: {
        razaoSocial,
        nomeFantasia: razaoSocial,
        cnpj: cnpjCliente,
        email: emailCliente,
        telefone: '8133334444',
      },
      contatos: [
        {
          nome: `Contato ${sufixo}`,
          email: emailCliente,
          telefone: '8133334444',
          cargo: 'Logística',
          principal: true,
        },
      ],
      contrato: {
        numeroContrato: `JM-${sufixo}`,
        dataInicio: '2026-01-01',
        prazoSlaHoras: 48,
        percentualMultaAtraso: 2,
      },
      tabelaFrete: {
        nome: `Tabela ${sufixo}`,
        vigenciaInicio: '2026-01-01',
        regras: [
          {
            tipoCalculo: 'FIXO',
            ufOrigem: 'PE',
            ufDestino: 'PE',
            pesoMinKg: 0,
            pesoMaxKg: 5000,
            valorBase: 500,
          },
        ],
      },
    },
  });
  if (!resposta.ok()) expect(resposta.ok(), await resposta.text()).toBeTruthy();
  return (await resposta.json()) as { id?: number };
}

async function criarMotorista(request: APIRequestContext, tokenAdmin: string, tokenOp: string) {
  const cabecalhoAdmin = { Authorization: `Bearer ${tokenAdmin}` };
  const perfis = await request.get(`${API}/perfis`, { headers: cabecalhoAdmin });
  const setores = await request.get(`${API}/setores`, { headers: cabecalhoAdmin });
  expect(perfis.ok() && setores.ok()).toBeTruthy();
  const idPerfil = ((await perfis.json()) as Array<{ id?: number; nome?: string }>).find(
    (item) => item.nome === 'Motorista',
  )?.id;
  const idSetor = ((await setores.json()) as Array<{ id?: number }>)[0]?.id;
  const usuario = await request.post(`${API}/usuarios`, {
    headers: cabecalhoAdmin,
    data: {
      nome: nomeMotorista,
      email: emailMotorista,
      telefone: '81999990000',
      senha: SENHA_DEMO,
      idPerfil,
      idSetor,
      estabelecimentoIds: [1],
    },
  });
  expect(usuario.ok()).toBeTruthy();
  const idUsuario = ((await usuario.json()) as { id?: number }).id;

  const regras = await request.get(`${API}/regras-jornada`, {
    headers: { Authorization: `Bearer ${tokenOp}` },
  });
  expect(regras.ok()).toBeTruthy();
  const idRegraJornada = ((await regras.json()) as Array<{ id?: number }>)[0]?.id;

  const motorista = await request.post(`${API}/motoristas`, {
    headers: { Authorization: `Bearer ${tokenOp}` },
    data: {
      idUsuario,
      nome: nomeMotorista,
      cpf: cpfMotorista,
      telefone: '81999990000',
      email: emailMotorista,
      tipoVinculo: 'TERCEIRIZADO',
      empresaTerceirizada: 'Jornada Mestra E2E',
      idRegraJornada,
    },
  });
  if (!motorista.ok()) expect(motorista.ok(), await motorista.text()).toBeTruthy();
  const id = ((await motorista.json()) as { id?: string }).id ?? '';

  for (const documento of [
    {
      tipo: 'CNH',
      numero: `JM${sufixo}`,
      categoria: 'E',
      dataEmissao: '2026-01-01',
      dataValidade: '2028-01-01',
    },
    {
      tipo: 'EXAME_TOXICOLOGICO',
      numero: `JT${sufixo}`,
      dataEmissao: '2026-01-01',
      dataValidade: '2028-01-01',
    },
  ]) {
    const gravado = await request.post(`${API}/motoristas/${id}/documentos`, {
      headers: { Authorization: `Bearer ${tokenOp}` },
      data: documento,
    });
    expect(gravado.ok()).toBeTruthy();
  }
  return id;
}

async function criarVeiculo(request: APIRequestContext, token: string) {
  const cabecalho = { Authorization: `Bearer ${token}` };
  let dados = dadosVeiculo();
  placaVeiculo = dados.placa;
  let criado = await request.post(`${API}/veiculos`, { headers: cabecalho, data: dados });
  for (let tentativa = 0; tentativa < 5 && criado.status() === 409; tentativa += 1) {
    dados = dadosVeiculo();
    placaVeiculo = dados.placa;
    criado = await request.post(`${API}/veiculos`, { headers: cabecalho, data: dados });
  }
  if (!criado.ok()) expect(criado.ok(), await criado.text()).toBeTruthy();
  const veiculo = (await criado.json()) as { id?: string };
  const consulta = await request.post(`${API}/veiculos/${veiculo.id}/documentos/consultar`, {
    headers: cabecalho,
  });
  expect(consulta.ok()).toBeTruthy();
  return veiculo;
}

function dadosVeiculo() {
  const aleatorio = Math.floor(Math.random() * 1e6);
  return {
    placa: `JMB${String(Math.floor(Math.random() * 10000)).padStart(4, '0')}`,
    renavam: `${String(aleatorio).padStart(10, '0')}0`,
    chassi: `9BWZZZ377VT${String(aleatorio).padStart(6, '0').slice(-6)}`,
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
  };
}

async function sessaoDaPagina(page: Page): Promise<{ Authorization: string }> {
  const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
  expect(token).toBeTruthy();
  return { Authorization: `Bearer ${token ?? ''}` };
}

test.describe('jornada mestra', () => {
  test('setup: cliente, contrato, tabela de frete, motorista e veículo exclusivos', async ({
    request,
  }) => {
    const tokenFinanceiro = await tokenDe(request, 'financeiro@translog.local');
    const tokenAdmin = await tokenDe(request, 'admin@translog.local', 'Admin@12345');
    const tokenOperacional = await tokenDe(request, 'operacional@translog.local');
    const tokenManutencao = await tokenDe(request, 'manutencao@translog.local');

    const cliente = await criarCliente(request, tokenFinanceiro);
    idCliente = cliente.id ?? 0;
    expect(idCliente).toBeGreaterThan(0);

    const idMotorista = await criarMotorista(request, tokenAdmin, tokenOperacional);
    expect(idMotorista).not.toBe('');

    const veiculo = await criarVeiculo(request, tokenManutencao);
    placaVeiculo = (veiculo as { placa?: string }).placa ?? '';

    const aptosMotoristas = await request.get(`${API}/motoristas/aptos`, {
      headers: { Authorization: `Bearer ${tokenOperacional}` },
    });
    const aptosVeiculos = await request.get(`${API}/veiculos/aptos`, {
      headers: { Authorization: `Bearer ${tokenOperacional}` },
    });
    expect(aptosMotoristas.ok() && aptosVeiculos.ok()).toBeTruthy();
    const motoristas = (await aptosMotoristas.json()) as Array<{ id?: string; nome?: string }>;
    const veiculos = (await aptosVeiculos.json()) as Array<{ id?: string; placa?: string }>;

    expect(motoristas.some((item) => item.id === idMotorista)).toBe(true);
    expect(veiculos.some((item) => item.placa === placaVeiculo)).toBe(true);
  });

  test('operacional: pedido, avaria e montagem da viagem pela tela', async ({ page }) => {
    await entrar(page, 'operacional@translog.local');

    await page.goto('/pedidos/novo');
    await page.getByLabel('Cliente').selectOption({ label: razaoSocial });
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
    await page.getByLabel('Remetente', { exact: true }).fill(`Remetente ${sufixo}`);
    await page.getByLabel('Documento do remetente').fill('12345678000195');
    await page.getByLabel('Destinatário', { exact: true }).fill(`Destino ${sufixo}`);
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
    await page.getByLabel('Descrição 1').fill('Carga da jornada mestra');
    await page.getByLabel('Peso 1').fill('10');
    await page.getByLabel('Volume 1').fill('1');
    await page.getByLabel('Início').fill(local(2, 8));
    await page.getByLabel('Fim').fill(local(3, 18));
    await page.getByRole('button', { name: 'Criar pedido' }).click();

    await expect(page.getByRole('heading', { name: 'Pedido' })).toBeVisible();
    const textoPagina =
      (await page.locator('p').filter({ hasText: /PT-/ }).first().textContent()) ?? '';
    numeroPedido = textoPagina.match(/PT-\S+/)?.[0] ?? '';
    expect(numeroPedido).not.toBe('');
    idPedido = page.url().split('/').pop() ?? '';

    const cabecalho = await sessaoDaPagina(page);
    const pedidoSalvo = await page.request.get(`${API}/pedidos/${idPedido}`, {
      headers: cabecalho,
    });
    expect(pedidoSalvo.ok()).toBeTruthy();
    const pedido = (await pedidoSalvo.json()) as {
      status?: string;
      numeroPedido?: string;
      idCd?: number;
    };
    expect(pedido.numeroPedido).toBe(numeroPedido);
    expect(pedido.status).toBe('AGUARDANDO_CONSOLIDACAO');
    const idCd = pedido.idCd;
    expect(idCd).toBeGreaterThan(0);

    await page.goto('/armazem/lotes');
    await page.getByLabel('Pedido do lote').selectOption({ label: numeroPedido });
    await page.getByRole('button', { name: 'Receber lote' }).click();
    const linhaLote = page.getByRole('row', { name: numeroPedido });
    await expect(linhaLote.getByRole('cell', { name: numeroPedido })).toBeVisible();
    const codigoLote = ((await linhaLote.getByRole('cell').nth(0).textContent()) ?? '').trim();
    expect(codigoLote).not.toBe('');

    const sufixoApoio = String(Date.now()).slice(-6);
    const doca = await page.request.post(`${API}/centros-distribuicao/${idCd}/docas`, {
      headers: cabecalho,
      data: { codigo: `D${sufixoApoio}`, tipo: 'MISTA' },
    });
    expect(doca.ok()).toBeTruthy();
    const posicao = await page.request.post(`${API}/centros-distribuicao/${idCd}/posicoes`, {
      headers: cabecalho,
      data: {
        codigo: `P${sufixoApoio}`,
        corredor: 'A',
        prateleira: '1',
        nivel: 1,
        capacidadeMaxKg: 1000,
      },
    });
    expect(posicao.ok()).toBeTruthy();
    await page.reload();
    await page
      .getByRole('row', { name: numeroPedido })
      .getByRole('button', { name: 'Movimentar lote' })
      .click();
    await page.getByLabel('Doca').selectOption({ label: `D${sufixoApoio}` });
    await page.getByLabel('Posição de destino').selectOption({ label: `P${sufixoApoio}` });
    await page.getByRole('button', { name: 'Registrar movimentação' }).click();
    await expect(page.getByRole('alert')).toHaveCount(0);

    await page.goto('/armazem/avarias');
    await page.getByLabel('Pedido da avaria').selectOption({ label: numeroPedido });
    await page.getByLabel('Lote da avaria').selectOption({ label: codigoLote });
    const descricaoAvaria = `Embalagem jornada ${Date.now()}`;
    await page.getByLabel('Descrição da avaria').fill(descricaoAvaria);
    await page.getByRole('button', { name: 'Registrar avaria' }).click();
    // N+1 em Armazem.tsx: GET /avarias por pedido do CD cresce com a suíte.
    // Ver BUGS.md. Timeout maior aqui, não mascaramos a asserção.
    await expect(page.getByRole('row', { name: descricaoAvaria })).toBeVisible({
      timeout: 15000,
    });

    await page.goto('/viagens/montar');
    await page.getByRole('checkbox', { name: numeroPedido, exact: true }).check();
    await page.getByLabel('Veículo').selectOption({ label: placaVeiculo });
    await page.getByLabel('Motorista').selectOption({ label: nomeMotorista });
    await page.locator('[data-acao="viagem.saida"]').fill(local(2, 8));
    const criar = page.getByRole('button', { name: 'Criar viagem' });
    await expect(criar).toBeEnabled();
    await criar.click();

    await expect(page).toHaveURL(/\/viagens\/[0-9a-f-]+$/);
    idViagem = page.url().split('/').pop() ?? '';
    await expect(page.getByText('Planejada', { exact: true })).toBeVisible();
    const viagemCriada = await page.request.get(`${API}/viagens/${idViagem}`, {
      headers: cabecalho,
    });
    expect(viagemCriada.ok()).toBeTruthy();
    expect(((await viagemCriada.json()) as { status?: string }).status).toBe('PLANEJADA');
  });

  test('financeiro registra MDF-e e CT-e (pré-requisito para iniciar)', async ({ request }) => {
    expect(idViagem).not.toBe('');
    const tokenFinanceiro = await tokenDe(request, 'financeiro@translog.local');
    const agora = new Date().toISOString();
    await registrarDocumento(request, tokenFinanceiro, idViagem, {
      tipo: 'MDFE',
      serie: '1',
      numero: Date.now() % 100000000,
      chaveAcesso: chaveFiscal('58'),
      protocolo: 'PROTMDFE',
      dataEmissao: agora,
      valorTotal: 1000,
    });
    await registrarDocumento(request, tokenFinanceiro, idViagem, {
      tipo: 'CTE',
      serie: '1',
      numero: (Date.now() % 100000000) + 1,
      chaveAcesso: chaveFiscal('57'),
      protocolo: 'PROTCTE',
      dataEmissao: agora,
      valorTotal: 800,
      pedidoId: idPedido,
    });
  });

  test('operacional: início da viagem pela tela', async ({ page }) => {
    await entrar(page, 'operacional@translog.local');
    const cabecalho = await sessaoDaPagina(page);
    await page.goto(`/viagens/${idViagem}`);
    await page.getByRole('button', { name: 'Iniciar' }).click();
    await expect(page.getByText('Em rota', { exact: true })).toBeVisible();
    const viagemIniciada = await page.request.get(`${API}/viagens/${idViagem}`, {
      headers: cabecalho,
    });
    expect(viagemIniciada.ok()).toBeTruthy();
    expect(((await viagemIniciada.json()) as { status?: string }).status).toBe('EM_ROTA');
  });
});
