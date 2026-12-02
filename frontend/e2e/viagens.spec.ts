import { expect, test } from './fixture';
import type { APIRequestContext, Page } from 'playwright';

const EMAIL_MOTORISTA = 'e2e.viagem@translog.local';
const NOME_MOTORISTA = 'Motorista E2E Viagem';
const CPF_MOTORISTA = '81234567865';

async function entrar(page: Page, email: string) {
  const conta = page.getByRole('button', { name: 'Conta' });
  if (await conta.count()) {
    await conta.click();
    await page.getByRole('button', { name: 'Sair' }).click();
    await page.getByLabel('E-mail').waitFor();
  } else {
    await page.goto('/login');
  }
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
        nome: NOME_MOTORISTA,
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
  const existente = lista.find((item) => item.nome === NOME_MOTORISTA)?.id;
  if (existente) {
    const aptidao = await request.get(
      `http://localhost:8080/api/v1/motoristas/${existente}/aptidao`,
      { headers: hOp },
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
      nome: NOME_MOTORISTA,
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
      numero: 'E2EVIAGEM1',
      categoria: 'E',
      dataEmissao: '2026-01-01',
      dataValidade: '2028-01-01',
    },
    {
      tipo: 'EXAME_TOXICOLOGICO',
      numero: 'E2EVIAGEM2',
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
    const aleatorio = Math.floor(Math.random() * 1e6);
    return request.post('http://localhost:8080/api/v1/veiculos', {
      headers: cabecalho,
      data: {
        placa: `TLG${String(Math.floor(Math.random() * 10000)).padStart(4, '0')}`,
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

async function criarViagem(request: APIRequestContext, token: string, motoristaId: string) {
  const cabecalho = { Authorization: `Bearer ${token}` };
  const pedido = await pedidoExclusivo(request, token);
  const lista = [{ id: await veiculoExclusivo(request) }];
  expect(pedido?.id && pedido.idCd).toBeTruthy();
  let ultimoErro = 'nenhum veículo apto';
  for (const veiculo of lista) {
    const criada = await request.post('http://localhost:8080/api/v1/viagens', {
      headers: cabecalho,
      data: {
        pedidos: [pedido?.id],
        veiculoId: veiculo.id,
        motoristaId,
        idCd: pedido?.idCd,
        dataSaidaPrevista: '2026-12-21T12:00:00Z',
      },
    });
    if (!criada.ok()) {
      ultimoErro = await criada.text();
      continue;
    }
    const corpo = (await criada.json()) as {
      id?: string;
      codigoViagem?: string;
      motorista?: { nome?: string };
    };
    expect(corpo.codigoViagem).not.toBe('VG-DEMO-1');
    expect(corpo.motorista?.nome).toBe(NOME_MOTORISTA);
    return corpo.id ?? '';
  }
  throw new Error(ultimoErro);
}

function chaveFiscal(modelo: string) {
  const entropia = `${Date.now()}${Math.floor(Math.random() * 1e12)}`.replace(/\D/g, '');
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
  const digito = resto < 2 ? 0 : 11 - resto;
  return corpo + String(digito);
}

async function registrarDocumento(
  request: APIRequestContext,
  token: string,
  viagemId: string,
  dados: Record<string, string | number>,
) {
  const resposta = await request.post(
    `http://localhost:8080/api/v1/viagens/${viagemId}/documentos-fiscais`,
    {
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
    },
  );
  if (!resposta.ok()) expect(resposta.ok(), await resposta.text()).toBeTruthy();
}

async function prepararFiscais(
  request: APIRequestContext,
  token: string,
  viagemId: string,
  pedidos: string[],
) {
  const agora = new Date().toISOString();
  await registrarDocumento(request, token, viagemId, {
    tipo: 'MDFE',
    serie: '1',
    numero: (Date.now() % 100000000) + 1,
    chaveAcesso: chaveFiscal('58'),
    protocolo: 'PROTMDFE',
    dataEmissao: agora,
    valorTotal: 1000,
  });
  for (const [indice, pedidoId] of pedidos.entries()) {
    await registrarDocumento(request, token, viagemId, {
      tipo: 'CTE',
      serie: '1',
      numero: indice + 1,
      chaveAcesso: chaveFiscal('57'),
      protocolo: 'PROTCTE',
      dataEmissao: agora,
      valorTotal: 800,
      pedidoId,
    });
  }
}

async function garantirFrete(
  request: APIRequestContext,
  tokenOp: string,
  tokenFin: string,
  pedidoId: string,
) {
  const pedido = await request.get(`http://localhost:8080/api/v1/pedidos/${pedidoId}`, {
    headers: { Authorization: `Bearer ${tokenOp}` },
  });
  expect(pedido.ok()).toBeTruthy();
  const dados = (await pedido.json()) as {
    idCliente?: number;
    pesoTotalKg?: number;
    origem?: { uf?: string };
    destino?: { uf?: string };
  };
  const ufOrigem = dados.origem?.uf ?? '';
  const ufDestino = dados.destino?.uf ?? '';
  const peso = dados.pesoTotalKg ?? 0;
  const cliente = await request.get(`http://localhost:8080/api/v1/clientes/${dados.idCliente}`, {
    headers: { Authorization: `Bearer ${tokenFin}` },
  });
  expect(cliente.ok()).toBeTruthy();
  const completo = (await cliente.json()) as {
    contratos?: Array<{
      id?: number;
      status?: string;
      tabelasFrete?: Array<{
        id?: number;
        nome?: string;
        vigenciaInicio?: string;
        vigenciaFim?: string;
        ativa?: boolean;
        regras?: Array<{
          tipoCalculo?: string;
          ufOrigem?: string;
          ufDestino?: string;
          pesoMinKg?: number;
          pesoMaxKg?: number;
          valorBase?: number;
          valorPorKm?: number;
          valorPorKg?: number;
          percentualAdValorem?: number;
        }>;
      }>;
    }>;
  };
  const contrato =
    completo.contratos?.find((item) => item.status === 'ATIVO') ?? completo.contratos?.[0];
  const tabela = contrato?.tabelasFrete?.find((item) => item.ativa) ?? contrato?.tabelasFrete?.[0];
  expect(contrato?.id && tabela?.id).toBeTruthy();
  const cobre = (tabela?.regras ?? []).some(
    (regra) =>
      regra.ufOrigem === ufOrigem &&
      regra.ufDestino === ufDestino &&
      (regra.pesoMinKg ?? 0) <= peso &&
      peso <= (regra.pesoMaxKg ?? 0),
  );
  if (cobre) return;
  const regras = (tabela?.regras ?? []).map((regra) => ({
    tipoCalculo: regra.tipoCalculo,
    ufOrigem: regra.ufOrigem,
    ufDestino: regra.ufDestino,
    pesoMinKg: regra.pesoMinKg,
    pesoMaxKg: regra.pesoMaxKg,
    valorBase: regra.valorBase ?? 0,
    valorPorKm: regra.valorPorKm ?? 0,
    valorPorKg: regra.valorPorKg ?? 0,
    percentualAdValorem: regra.percentualAdValorem ?? 0,
  }));
  regras.push({
    tipoCalculo: 'FIXO',
    ufOrigem,
    ufDestino,
    pesoMinKg: 0,
    pesoMaxKg: Math.max(peso, 1),
    valorBase: 10,
    valorPorKm: 0,
    valorPorKg: 0,
    percentualAdValorem: 0,
  });
  const atualizada = await request.put(
    `http://localhost:8080/api/v1/clientes/${dados.idCliente}/contratos/${contrato?.id}/tabelas-frete/${tabela?.id}`,
    {
      headers: { Authorization: `Bearer ${tokenFin}` },
      data: {
        nome: tabela?.nome,
        vigenciaInicio: tabela?.vigenciaInicio,
        ...(tabela?.vigenciaFim ? { vigenciaFim: tabela.vigenciaFim } : {}),
        ativa: true,
        regras,
      },
    },
  );
  if (!atualizada.ok()) expect(atualizada.ok(), await atualizada.text()).toBeTruthy();
}

async function statusDa(request: APIRequestContext, token: string, viagemId: string) {
  const resposta = await request.get(`http://localhost:8080/api/v1/viagens/${viagemId}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  expect(resposta.ok()).toBeTruthy();
  return (await resposta.json()) as {
    status?: string;
    codigoViagem?: string;
    motorista?: { nome?: string };
    pedidos?: Array<{ id?: string }>;
  };
}

test('operacional inicia e finaliza; gestão não vê os botões e o iniciar responde 403', async ({
  page,
  request,
}) => {
  test.setTimeout(120_000);
  const criadas: string[] = [];
  let tokenOp = '';
  try {
    tokenOp = await tokenDe(request, 'operacional@translog.local', 'Demo@12345');
    const tokenFin = await tokenDe(request, 'financeiro@translog.local', 'Demo@12345');
    const emRota = await request.get(
      'http://localhost:8080/api/v1/viagens?page=0&size=20&status=EM_ROTA',
      { headers: { Authorization: `Bearer ${tokenOp}` } },
    );
    expect(emRota.ok()).toBeTruthy();
    const presas = (
      (await emRota.json()) as {
        content: Array<{ id?: string; codigoViagem?: string; motorista?: { nome?: string } }>;
      }
    ).content.filter(
      (item) => item.codigoViagem !== 'VG-DEMO-1' && item.motorista?.nome === NOME_MOTORISTA,
    );
    for (const presa of presas) {
      if (!presa.id) continue;
      const detalhe = await statusDa(request, tokenOp, presa.id);
      for (const pedido of detalhe.pedidos ?? []) {
        if (!pedido.id) continue;
        await garantirFrete(request, tokenOp, tokenFin, pedido.id);
        await request.post(`http://localhost:8080/api/v1/pedidos/${pedido.id}/ocorrencias`, {
          headers: { Authorization: `Bearer ${tokenOp}` },
          data: { tipo: 'ENTREGUE', descricao: 'Encerramento da viagem presa' },
        });
      }
      await request.post(`http://localhost:8080/api/v1/viagens/${presa.id}/finalizar`, {
        headers: { Authorization: `Bearer ${tokenOp}` },
      });
    }
    const motoristaId = await motoristaExclusivo(request);
    const primeira = await criarViagem(request, tokenOp, motoristaId);
    expect(primeira).toBeTruthy();
    criadas.push(primeira);
    await entrar(page, 'operacional@translog.local');
    await page.goto('/viagens');
    await expect(page.getByRole('link', { name: 'Montar viagem' })).toBeVisible();
    await page.goto(`/viagens/${primeira}`);
    await expect(page.getByRole('button', { name: 'Iniciar' })).toBeEnabled();
    await expect(page.getByRole('button', { name: 'Finalizar' })).toBeDisabled();
    await expect(page.getByText(/não pode ser finalizada \(exige EM_ROTA\)/)).toBeVisible();
    await expect(page.getByText('Coordenadas indisponíveis.')).toBeVisible();
    await entrar(page, 'gestao@translog.local');
    await page.goto('/viagens');
    await expect(page.getByRole('link', { name: 'Montar viagem' })).toHaveCount(0);
    await page.goto(`/viagens/${primeira}`);
    await expect(page.getByRole('button', { name: 'Iniciar' })).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Finalizar' })).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Cancelar' })).toHaveCount(0);
    const token = await page.evaluate(() => sessionStorage.getItem('translog.token'));
    const resposta = await page.request.post(
      `http://localhost:8080/api/v1/viagens/${primeira}/iniciar`,
      { headers: { Authorization: `Bearer ${token ?? ''}` } },
    );
    expect(resposta.status()).toBe(403);
    const corpo = (await resposta.json()) as { detail?: string };
    expect(corpo.detail).toBe('Sem permissão para esta operação');

    const antes = await statusDa(request, tokenOp, primeira);
    expect(antes.status).toBe('PLANEJADA');
    expect(antes.codigoViagem).not.toBe('VG-DEMO-1');
    expect(antes.motorista?.nome).toBe(NOME_MOTORISTA);
    const pedidosDaViagem = (antes.pedidos ?? []).map((item) => item.id ?? '').filter(Boolean);
    expect(pedidosDaViagem.length).toBeGreaterThan(0);
    await prepararFiscais(request, tokenFin, primeira, pedidosDaViagem);

    const iniciada = await request.post(
      `http://localhost:8080/api/v1/viagens/${primeira}/iniciar`,
      {
        headers: { Authorization: `Bearer ${tokenOp}` },
      },
    );
    if (!iniciada.ok()) expect(iniciada.ok(), await iniciada.text()).toBeTruthy();
    expect(((await iniciada.json()) as { status?: string }).status).toBe('EM_ROTA');
    expect((await statusDa(request, tokenOp, primeira)).status).toBe('EM_ROTA');

    await entrar(page, 'operacional@translog.local');
    await page.goto(`/viagens/${primeira}`);
    await expect(page.getByRole('button', { name: 'Finalizar' })).toBeEnabled();
    for (const pedidoId of pedidosDaViagem) {
      await garantirFrete(request, tokenOp, tokenFin, pedidoId);
      const ocorrencia = await request.post(
        `http://localhost:8080/api/v1/pedidos/${pedidoId}/ocorrencias`,
        {
          headers: { Authorization: `Bearer ${tokenOp}` },
          data: { tipo: 'ENTREGUE', descricao: 'Entrega da viagem de teste' },
        },
      );
      expect(ocorrencia.status()).toBe(201);
    }
    const finalizada = await request.post(
      `http://localhost:8080/api/v1/viagens/${primeira}/finalizar`,
      { headers: { Authorization: `Bearer ${tokenOp}` } },
    );
    if (!finalizada.ok()) expect(finalizada.ok(), await finalizada.text()).toBeTruthy();
    expect(((await finalizada.json()) as { status?: string }).status).toBe('CONCLUIDA');
    expect((await statusDa(request, tokenOp, primeira)).status).toBe('CONCLUIDA');
  } finally {
    if (tokenOp) {
      for (const id of criadas) {
        const atual = await request
          .get(`http://localhost:8080/api/v1/viagens/${id}`, {
            headers: { Authorization: `Bearer ${tokenOp}` },
          })
          .catch(() => null);
        const status = atual?.ok()
          ? ((await atual.json()) as { status?: string; pedidos?: Array<{ id?: string }> })
          : null;
        if (status?.status === 'PLANEJADA') {
          await request
            .post(`http://localhost:8080/api/v1/viagens/${id}/cancelar`, {
              headers: { Authorization: `Bearer ${tokenOp}` },
            })
            .catch(() => undefined);
        }
        if (status?.status === 'EM_ROTA') {
          const tokenFinLimpeza = await tokenDe(request, 'financeiro@translog.local', 'Demo@12345');
          for (const pedido of status.pedidos ?? []) {
            if (!pedido.id) continue;
            await garantirFrete(request, tokenOp, tokenFinLimpeza, pedido.id).catch(
              () => undefined,
            );
            await request
              .post(`http://localhost:8080/api/v1/pedidos/${pedido.id}/ocorrencias`, {
                headers: { Authorization: `Bearer ${tokenOp}` },
                data: { tipo: 'ENTREGUE', descricao: 'Encerramento do teste' },
              })
              .catch(() => undefined);
          }
          await request
            .post(`http://localhost:8080/api/v1/viagens/${id}/finalizar`, {
              headers: { Authorization: `Bearer ${tokenOp}` },
            })
            .catch(() => undefined);
        }
      }
    }
  }
});
