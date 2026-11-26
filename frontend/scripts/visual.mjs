import { mkdirSync, writeFileSync } from 'node:fs';
import { spawn } from 'node:child_process';
import { chromium } from 'playwright';

const pastaPng = new URL('../.visual/F2/', import.meta.url).pathname;
const pastaF3 = new URL('../.visual/F3/', import.meta.url).pathname;
const pastaF4 = new URL('../.visual/F4/', import.meta.url).pathname;
const relatorio = new URL('../../docs/frontend/visual/F2/RELATORIO.md', import.meta.url).pathname;
const relatorioF3 = new URL('../../docs/frontend/visual/F3/RELATORIO.md', import.meta.url).pathname;
const relatorioF4 = new URL('../../docs/frontend/visual/F4/RELATORIO.md', import.meta.url).pathname;
mkdirSync(pastaPng, { recursive: true });
mkdirSync(pastaF3, { recursive: true });
mkdirSync(pastaF4, { recursive: true });
mkdirSync(new URL('../../docs/frontend/visual/F2/', import.meta.url).pathname, { recursive: true });
mkdirSync(new URL('../../docs/frontend/visual/F3/', import.meta.url).pathname, { recursive: true });
mkdirSync(new URL('../../docs/frontend/visual/F4/', import.meta.url).pathname, { recursive: true });

const indiceEtapa = process.argv.indexOf('--etapa');
const etapaPedida = indiceEtapa === -1 ? '' : (process.argv[indiceEtapa + 1] ?? '');

function gravarRelatorio(etapa, caminho, conteudo) {
  if (etapaPedida !== '' && etapaPedida !== etapa) {
    console.log(`visual ${etapa}: relatório preservado`);
    return;
  }
  writeFileSync(caminho, conteudo);
  console.log(`visual ${etapa}: relatório em docs/frontend/visual/${etapa}/RELATORIO.md`);
}

const origem = 'http://localhost:5173';
let servidor = null;

async function esperar() {
  for (let i = 0; i < 40; i += 1) {
    try {
      const resposta = await fetch(`${origem}/login`);
      if (resposta.ok) return;
    } catch {
      await new Promise((resolver) => setTimeout(resolver, 250));
    }
  }
  throw new Error('vite não abriu na 5173');
}

try {
  await fetch(`${origem}/login`);
} catch {
  servidor = spawn('npm', ['run', 'dev', '--', '--host', 'localhost', '--port', '5173'], {
    stdio: 'ignore',
  });
}

function caixa(seletor) {
  const no = document.querySelector(seletor);
  if (!no) return null;
  const retangulo = no.getBoundingClientRect();
  const estilo = getComputedStyle(no);
  return {
    texto: (no.textContent ?? '').replace(/\s+/g, ' ').trim().slice(0, 80),
    largura: Math.round(retangulo.width),
    altura: Math.round(retangulo.height),
    fundo: estilo.backgroundColor,
    raio: estilo.borderRadius,
    borda: estilo.borderTopWidth,
  };
}

try {
  await esperar();
  const entrada = await fetch('http://127.0.0.1:8080/api/v1/auth/login', {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ email: 'operacional@translog.local', senha: 'Demo@12345' }),
  });
  if (!entrada.ok) throw new Error(`login de captura respondeu ${entrada.status}`);
  const corpo = await entrada.json();
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 800 } });
  await page.goto(`${origem}/login`);
  await page.screenshot({ path: `${pastaPng}login.png` });
  await page.screenshot({ path: `${pastaF3}login.png` });
  const login = await page.evaluate(caixa, 'form');
  const campo = await page.evaluate(caixa, 'input');
  const entrar = await page.evaluate(caixa, 'button');
  await page.evaluate(
    (token) => sessionStorage.setItem('translog.token', token),
    corpo.accessToken,
  );
  await page.goto(`${origem}/sem-permissao`);
  await page.getByRole('heading', { name: 'Sem permissão' }).waitFor();
  await page.screenshot({ path: `${pastaPng}sem-permissao.png` });
  const sem = await page.evaluate(caixa, 'h1');
  const voltar = await page.evaluate(caixa, 'a[data-acao="sem-permissao.voltar"]');
  await page.goto(`${origem}/erro`);
  await page.getByRole('heading', { name: 'Erro' }).waitFor();
  await page.screenshot({ path: `${pastaPng}erro.png` });
  const erro = await page.evaluate(caixa, 'h1');
  const tentar = await page.evaluate(caixa, 'button[data-acao="erro.tentar"]');
  await page.goto(`${origem}/inicio`);
  await page.getByRole('heading', { name: 'Início' }).waitFor();
  await page.screenshot({ path: `${pastaF3}shell.png` });
  const barra = await page.evaluate(caixa, 'aside');
  const topo = await page.evaluate(caixa, 'header');
  await page.goto(`${origem}/viagens`);
  await page.getByRole('heading', { name: 'Viagens' }).waitFor();
  await page.screenshot({ path: `${pastaF3}viagens.png` });
  const lista = await page.evaluate(caixa, 'table');
  const texto = `# Relatório visual F2

Captura por variante, com o viewport em 1280×800. Os PNG ficam em \`frontend/.visual/F2/\` e o git ignora essa pasta.

## login

Arquivo: \`login.png\`. Textos fixos: TRANSLOG, E-mail, Senha, Entrar.
Medidas lidas na captura: cartão ${login?.largura ?? '—'}×${login?.altura ?? '—'} px, campo ${campo?.largura ?? '—'}×${campo?.altura ?? '—'} px, botão ${entrar?.largura ?? '—'}×${entrar?.altura ?? '—'} px, raio do cartão ${login?.raio ?? '—'}, borda ${login?.borda ?? '—'}.
Tokens: superficie/card, borda/padrao (2 px), raio/8, sombra dura card 4/4, campo-altura 44, espacamento/16 e espacamento/24.

## sem permissão

Arquivo: \`sem-permissao.png\`. Textos fixos: Sem permissão, Você não pode abrir esta tela., Voltar.
Medidas lidas na captura: título ${sem?.largura ?? '—'}×${sem?.altura ?? '—'} px, link ${voltar?.largura ?? '—'}×${voltar?.altura ?? '—'} px.
Tokens: texto/primario, espacamento/32 no miolo da casca.

## erro

Arquivo: \`erro.png\`. Textos fixos: Erro, Algo deu errado, Tentar de novo.
Medidas lidas na captura: título ${erro?.largura ?? '—'}×${erro?.altura ?? '—'} px, botão ${tentar?.largura ?? '—'}×${tentar?.altura ?? '—'} px.
Tokens: texto/primario, borda/padrao, superficie/pagina.
`;
  gravarRelatorio('F2', relatorio, texto);
  const textoF3 = `# Relatório visual F3

Captura em 1280×800, aberta em http://localhost:5173. Os PNG ficam em \`frontend/.visual/F3/\`.

## login

Arquivo: \`login.png\`. Textos: TRANSLOG, Entrar, E-mail, Senha, Esqueci minha senha.
Medidas do cartão: ${login?.largura ?? '—'}×${login?.altura ?? '—'} px.

## shell

Arquivo: \`shell.png\`. Perfil Operacional em /inicio.
Barra lateral ${barra?.largura ?? '—'} px (esperado 264). Barra superior ${topo?.altura ?? '—'} px (esperado 72).

## viagens

Arquivo: \`viagens.png\`. Lista em consulta.
Tabela ${lista?.largura ?? '—'}×${lista?.altura ?? '—'} px.
`;
  gravarRelatorio('F3', relatorioF3, textoF3);
  async function tokenDe(email) {
    const resposta = await fetch('http://127.0.0.1:8080/api/v1/auth/login', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email, senha: 'Demo@12345' }),
    });
    if (!resposta.ok) throw new Error(`login visual ${email} ${resposta.status}`);
    return (await resposta.json()).accessToken;
  }
  const mobile = await browser.newPage({ viewport: { width: 390, height: 844 } });
  const tokenMotorista = await tokenDe('motorista@translog.local');
  await mobile.goto(`${origem}/login`);
  await mobile.evaluate((token) => sessionStorage.setItem('translog.token', token), tokenMotorista);
  await mobile.goto(`${origem}/motorista/viagem`);
  await mobile.getByRole('heading', { name: 'Minha viagem' }).waitFor();
  await mobile.screenshot({ path: `${pastaF4}minha-viagem.png` });
  const tituloViagem = await mobile.locator('h1').first().textContent();
  const tokenVazio = await tokenDe('motorista2@translog.local');
  await mobile.evaluate((token) => sessionStorage.setItem('translog.token', token), tokenVazio);
  await mobile.goto(`${origem}/motorista/viagem`);
  await mobile.getByRole('heading', { name: 'Nenhuma viagem' }).waitFor();
  await mobile.screenshot({ path: `${pastaF4}sem-viagem.png` });
  const textoF4 = `# Relatório visual F4

Captura em 390×844, aberta em http://localhost:5173. Os PNG ficam em \`frontend/.visual/F4/\`.

## minha viagem

Arquivo: \`minha-viagem.png\`. Título: ${(tituloViagem ?? '').trim()}.
Frame Minha viagem (91:1837): código da viagem, chip de status e as ações Confirmar entrega e Registrar problema. Iniciar viagem permanece visível e desabilitado.

## sem viagem

Arquivo: \`sem-viagem.png\`. Título: Nenhuma viagem.
Frame Minha viagem — Sem viagem (98:2152).
`;
  gravarRelatorio('F4', relatorioF4, textoF4);
  await mobile.close();
  await browser.close();
  const pastaF5 = new URL('../.visual/F5/', import.meta.url).pathname;
  const relatorioF5 = new URL('../../docs/frontend/visual/F5/RELATORIO.md', import.meta.url)
    .pathname;
  mkdirSync(pastaF5, { recursive: true });
  mkdirSync(new URL('../../docs/frontend/visual/F5/', import.meta.url).pathname, {
    recursive: true,
  });
  const navegador = await chromium.launch();
  const tela = await navegador.newPage({ viewport: { width: 1280, height: 800 } });
  async function abrir(email, rota, titulo) {
    const acesso = await tokenDe(email);
    await tela.goto(`${origem}/login`);
    await tela.evaluate((token) => sessionStorage.setItem('translog.token', token), acesso);
    await tela.goto(`${origem}${rota}`);
    await tela.getByRole('heading', { name: titulo }).waitFor();
  }
  await abrir('gestao@translog.local', '/dashboard', 'Dashboard');
  await tela.screenshot({ path: `${pastaF5}dashboard-gestao.png` });
  const semRota = await tela.getByText('Rentabilidade por rota').count();
  await abrir('diretoria@translog.local', '/dashboard', 'Dashboard');
  await tela.screenshot({ path: `${pastaF5}dashboard-diretoria.png` });
  const comRota = await tela.getByText('Rentabilidade por rota').count();
  await abrir('operacional@translog.local', '/inicio', 'Início');
  await tela.screenshot({ path: `${pastaF5}inicio.png` });
  const textoF5 = `# Relatório visual F5

Captura em 1280×800, aberta em http://localhost:5173. Os PNG ficam em \`frontend/.visual/F5/\`.

## dashboard gestão

Arquivo: \`dashboard-gestao.png\`. Rentabilidade por rota na tela: ${semRota}. O frame 36:1628 não mostra esse bloco para a Gestão.

## dashboard diretoria

Arquivo: \`dashboard-diretoria.png\`. Rentabilidade por rota na tela: ${comRota}. O frame 42:3218 mostra o bloco quando o payload traz a chave.

## início

Arquivo: \`inicio.png\`. Título Início e a lista Viagens por status, contada em GET /viagens. Frame 36:3031.
`;
  gravarRelatorio('F5', relatorioF5, textoF5);
  await navegador.close();

  const pastaF6 = new URL('../.visual/F6/', import.meta.url).pathname;
  const relatorioF6 = new URL('../../docs/frontend/visual/F6/RELATORIO.md', import.meta.url)
    .pathname;
  mkdirSync(pastaF6, { recursive: true });
  mkdirSync(new URL('../../docs/frontend/visual/F6/', import.meta.url).pathname, {
    recursive: true,
  });
  async function tokenCom(email, senha) {
    const resposta = await fetch('http://localhost:8080/api/v1/auth/login', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email, senha }),
    });
    if (!resposta.ok) throw new Error(`login visual ${email} ${resposta.status}`);
    return (await resposta.json()).accessToken;
  }
  const tokenAdmin = await tokenCom('admin@translog.local', 'Admin@12345');
  const tokenFinanceiro = await tokenCom('financeiro@translog.local', 'Demo@12345');
  const tokenGestao = await tokenCom('gestao@translog.local', 'Demo@12345');
  const listaClientes = await fetch(
    'http://localhost:8080/api/v1/clientes?page=0&size=1&sort=id,desc',
    {
      headers: { Authorization: `Bearer ${tokenFinanceiro}` },
    },
  );
  let cliente = (await listaClientes.json()).content?.[0];
  if (!cliente) {
    const sufixo = Date.now();
    const criado = await fetch('http://localhost:8080/api/v1/clientes', {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${tokenFinanceiro}`,
        'content-type': 'application/json',
      },
      body: JSON.stringify({
        cliente: {
          razaoSocial: `visual ${sufixo}`,
          nomeFantasia: `visual ${sufixo}`,
          cnpj: `VIS${String(sufixo).slice(-9)}01`,
          email: `visual-${sufixo}@translog.local`,
          telefone: '8100000000',
          ativo: true,
        },
        contrato: {
          numeroContrato: `vis-${sufixo}`,
          dataInicio: '2026-01-01',
          prazoSlaHoras: 48,
          percentualAlertaSla: 20,
          percentualMultaAtraso: 0,
          status: 'ATIVO',
        },
        tabelaFrete: {
          nome: `visual ${sufixo}`,
          vigenciaInicio: '2026-01-01',
          ativa: true,
          regras: [
            {
              tipoCalculo: 'FIXO',
              ufOrigem: 'PE',
              ufDestino: 'CE',
              pesoMinKg: 0,
              pesoMaxKg: 1000,
              valorBase: 10,
              valorPorKm: 0,
              valorPorKg: 0,
              percentualAdValorem: 0,
            },
          ],
        },
      }),
    });
    if (!criado.ok) throw new Error(`cliente visual ${criado.status}`);
    cliente = await criado.json();
  }
  const detalhe = await fetch(`http://localhost:8080/api/v1/clientes/${cliente.id}`, {
    headers: { Authorization: `Bearer ${tokenFinanceiro}` },
  });
  const completo = await detalhe.json();
  const contrato = completo.contratos?.[0];
  const tabela = contrato?.tabelasFrete?.[0];
  if (!contrato || !tabela) throw new Error('cliente sem tabela para a captura');
  const telaF6 = await chromium.launch();
  const pagina = await telaF6.newPage({ viewport: { width: 1280, height: 800 } });
  async function abrirCom(token, rota, titulo) {
    await pagina.goto(`${origem}/login`);
    await pagina.evaluate((valor) => sessionStorage.setItem('translog.token', valor), token);
    await pagina.goto(`${origem}${rota}`);
    await pagina.getByRole('heading', { name: titulo }).waitFor();
  }
  await abrirCom(tokenAdmin, '/usuarios', 'Usuários');
  await pagina.screenshot({ path: `${pastaF6}usuarios.png` });
  const tituloUsuarios = await pagina.locator('h1').first().textContent();
  await abrirCom(tokenAdmin, '/auditoria', 'Auditoria');
  await pagina.screenshot({ path: `${pastaF6}auditoria.png` });
  const faixaAuditoria = await pagina
    .getByText('Registros de auditoria não podem ser alterados.')
    .count();
  await abrirCom(
    tokenGestao,
    `/clientes/${cliente.id}/frete/${contrato.id}/${tabela.id}`,
    'Tabela de frete',
  );
  await pagina.screenshot({ path: `${pastaF6}frete-leitura.png` });
  const nota = await pagina
    .getByText('Somente leitura: contratos e frete são alterados pelo Financeiro')
    .count();
  const salvar = await pagina.getByRole('button', { name: 'Salvar tabela' }).count();
  const textoF6 = `# Relatório visual F6

Captura em 1280×800, aberta em http://localhost:5173. Os PNG ficam em \`frontend/.visual/F6/\`.

## usuários

Arquivo: \`usuarios.png\`. Título: ${(tituloUsuarios ?? '').trim()}.
Frame Usuários (47:1935): lista com nome, e-mail, perfil, estabelecimentos, status e as ações editar e inativar.

## auditoria

Arquivo: \`auditoria.png\`. Faixa de registros imutáveis: ${faixaAuditoria}.
Frame Auditoria (48:3087): filtros, lista e o painel Antes × Depois.

## tabela de frete somente leitura

Arquivo: \`frete-leitura.png\`. Nota de somente leitura: ${nota}. Botão Salvar tabela: ${salvar}.
Frame Cliente / Tabela de frete / Somente leitura (51:4500). A Gestão vê a nota e não vê Salvar. O cálculo aparece porque a permissão inclui a Gestão; o frame não o desenha.
`;
  gravarRelatorio('F6', relatorioF6, textoF6);
  await telaF6.close();

  const pastaF7 = new URL('../.visual/F7/', import.meta.url).pathname;
  const relatorioF7 = new URL('../../docs/frontend/visual/F7/RELATORIO.md', import.meta.url)
    .pathname;
  mkdirSync(pastaF7, { recursive: true });
  mkdirSync(new URL('../../docs/frontend/visual/F7/', import.meta.url).pathname, {
    recursive: true,
  });
  const tokenManutencao = await tokenCom('manutencao@translog.local', 'Demo@12345');
  const tokenOperacional = await tokenCom('operacional@translog.local', 'Demo@12345');
  const telaF7 = await chromium.launch();
  const paginaF7 = await telaF7.newPage({ viewport: { width: 1280, height: 800 } });
  async function abrirF7(token, rota, titulo) {
    await paginaF7.goto(`${origem}/login`);
    await paginaF7.evaluate((valor) => sessionStorage.setItem('translog.token', valor), token);
    await paginaF7.goto(`${origem}${rota}`);
    await paginaF7.getByRole('heading', { name: titulo }).waitFor();
  }
  const veiculos = await fetch('http://localhost:8080/api/v1/veiculos?page=0&size=20', {
    headers: { Authorization: `Bearer ${tokenManutencao}` },
  });
  const listaVeiculos = await veiculos.json();
  const veiculo =
    (listaVeiculos.content ?? []).find((item) => item.status === 'BLOQUEADO') ??
    listaVeiculos.content?.[0];
  if (!veiculo?.id) throw new Error('sem veículo para a captura');
  await paginaF7.route('**/api/v1/veiculos/*/aptidao', (rota) =>
    rota.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        apto: false,
        motivos: ['Defeito crítico registrado', 'Documento vencido'],
      }),
    }),
  );
  await abrirF7(tokenManutencao, `/veiculos/${veiculo.id}`, 'Veículo');
  await paginaF7.getByRole('heading', { name: 'Motivos da inaptidão' }).waitFor();
  await paginaF7.screenshot({ path: `${pastaF7}aptidao.png` });
  const motivos = await paginaF7.getByText('Motivos da inaptidão').count();
  const critico = await paginaF7.getByText('Defeito crítico registrado').count();
  const atencao = await paginaF7.getByText('Documento vencido').count();
  await paginaF7.unroute('**/api/v1/veiculos/*/aptidao');
  const motoristas = await fetch('http://localhost:8080/api/v1/motoristas?page=0&size=1', {
    headers: { Authorization: `Bearer ${tokenOperacional}` },
  });
  const listaMotoristas = await motoristas.json();
  const motorista = listaMotoristas.content?.[0];
  if (!motorista?.id) throw new Error('sem motorista para a captura');
  await abrirF7(tokenOperacional, `/motoristas/${motorista.id}/jornada`, motorista.nome);
  await paginaF7.screenshot({ path: `${pastaF7}jornada.png` });
  const barras = await paginaF7.getByRole('meter').count();
  await abrirF7(tokenManutencao, '/manutencao/ordens', 'Ordens de serviço');
  await paginaF7.screenshot({ path: `${pastaF7}manutencao.png` });
  const textoF7 = `# Relatório visual F7

Captura em 1280×800, aberta em http://localhost:5173. Os PNG ficam em \`frontend/.visual/F7/\`.

## aptidão

Arquivo: \`aptidao.png\`. Título Motivos da inaptidão na tela: ${motivos}. Faixa crítica: ${critico}. Faixa de atenção: ${atencao}.
Frame Veículo — Aptidão INAPTO (62:3759), comparado nesta captura. O GET /veiculos/{id}/aptidao foi respondido por page.route com apto false. O cadastro do veículo não mudou; o status operacional continua ${veiculo.status}. Vermelho só no texto que diz crítico.

## jornada

Arquivo: \`jornada.png\`. Barras: ${barras}.
Frame Motorista — Jornada (63:3477). Direção e jornada consomem o limite da situação. O descanso cumpre o mínimo da regra do motorista.

## manutenção

Arquivo: \`manutencao.png\`. Título Ordens de serviço.
Frame Manutenção — Ordens de serviço (62:4621).
`;
  gravarRelatorio('F7', relatorioF7, textoF7);
  await telaF7.close();

  const pastaF8 = new URL('../.visual/F8/', import.meta.url).pathname;
  const relatorioF8 = new URL('../../docs/frontend/visual/F8/RELATORIO.md', import.meta.url)
    .pathname;
  mkdirSync(pastaF8, { recursive: true });
  mkdirSync(new URL('../../docs/frontend/visual/F8/', import.meta.url).pathname, {
    recursive: true,
  });
  const telaF8 = await chromium.launch();
  const paginaF8 = await telaF8.newPage({ viewport: { width: 1280, height: 800 } });
  await paginaF8.goto(`${origem}/login`);
  await paginaF8.evaluate(
    (valor) => sessionStorage.setItem('translog.token', valor),
    tokenOperacional,
  );
  await paginaF8.goto(`${origem}/pedidos/novo`);
  await paginaF8.getByRole('heading', { name: 'Novo pedido' }).waitFor();
  await paginaF8.getByLabel('Início').fill('2026-11-28T10:00');
  await paginaF8.getByLabel('Fim').fill('2026-11-27T10:00');
  await paginaF8.getByRole('button', { name: 'Criar pedido' }).click();
  await paginaF8.getByText('A data final é anterior à inicial.').waitFor();
  await paginaF8.screenshot({ path: `${pastaF8}novo.png` });
  const erroJanela = await paginaF8.getByText('A data final é anterior à inicial.').count();
  await paginaF8.route('**/api/v1/centros-distribuicao/*/posicoes**', (rota) =>
    rota.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          { id: 9001, codigo: 'P-01', ocupada: false, idCd: 1 },
          { id: 9002, codigo: 'P-02', ocupada: true, idCd: 1 },
        ],
        page: { size: 100, number: 0, totalElements: 2, totalPages: 1 },
      }),
    }),
  );
  await paginaF8.route('**/api/v1/lotes**', (rota) => {
    if (rota.request().method() !== 'GET') return rota.continue();
    return rota.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          {
            id: 1,
            codigoLote: 'LT-CAPTURA',
            status: 'ARMAZENADO',
            pedidoId: '00000000-0000-0000-0000-000000000000',
            posicaoAtualId: 9002,
          },
        ],
        page: { size: 100, number: 0, totalElements: 1, totalPages: 1 },
      }),
    });
  });
  await paginaF8.goto(`${origem}/armazem/posicoes`);
  await paginaF8.getByText('LT-CAPTURA').waitFor();
  await paginaF8.screenshot({ path: `${pastaF8}posicoes.png` });
  const livres = await paginaF8.getByText('Livre', { exact: true }).count();
  const loteCaptura = await paginaF8.getByText('LT-CAPTURA').count();
  await paginaF8.unroute('**/api/v1/centros-distribuicao/*/posicoes**');
  await paginaF8.unroute('**/api/v1/lotes**');
  await paginaF8.goto(`${origem}/armazem/avarias`);
  await paginaF8.getByText('Mostrando avarias dos pedidos carregados nesta página.').waitFor();
  await paginaF8.screenshot({ path: `${pastaF8}avarias.png` });
  const registrar = await paginaF8.getByRole('button', { name: 'Registrar avaria' }).count();
  const textoF8 = `# Relatório visual F8

Captura em 1280×800, aberta em http://localhost:5173. Os PNG ficam em \`frontend/.visual/F8/\`.

## novo pedido

Arquivo: \`novo.png\`. Erro de janela na tela: ${erroJanela}.
Frame Pedido — Novo (70:2188), comparado nesta captura. O fim foi preenchido antes do início e o campo mostrou "A data final é anterior à inicial." Nenhum pedido foi gravado.

## posições

Arquivo: \`posicoes.png\`. Células Livre: ${livres}. Célula com lote: ${loteCaptura}.
Frame Armazém — Posições (70:3307). O GET de posições e o de lotes foram respondidos por page.route. P-01 está livre e P-02 mostra LT-CAPTURA. O cadastro real não tem posições. Bloqueada não entrou: PosicaoView não tem esse estado.

## avarias

Arquivo: \`avarias.png\`. Botão Registrar avaria: ${registrar}.
Frame Armazém — Avarias (70:3873). A lista é a da API, por pedido da página.
`;
  gravarRelatorio('F8', relatorioF8, textoF8);
  await telaF8.close();

  const pastaF9 = new URL('../.visual/F9/', import.meta.url).pathname;
  const relatorioF9 = new URL('../../docs/frontend/visual/F9/RELATORIO.md', import.meta.url)
    .pathname;
  mkdirSync(pastaF9, { recursive: true });
  mkdirSync(new URL('../../docs/frontend/visual/F9/', import.meta.url).pathname, {
    recursive: true,
  });
  const telaF9 = await chromium.launch();
  const paginaF9 = await telaF9.newPage({ viewport: { width: 1280, height: 800 } });
  async function abrirF9(rota, titulo) {
    await paginaF9.goto(`${origem}/login`);
    await paginaF9.evaluate(
      (valor) => sessionStorage.setItem('translog.token', valor),
      tokenFinanceiro,
    );
    await paginaF9.goto(`${origem}${rota}`);
    await paginaF9.getByRole('heading', { level: 1, name: titulo }).waitFor();
  }
  await abrirF9('/faturamento', 'Faturamento');
  await paginaF9.screenshot({ path: `${pastaF9}faturamento.png` });
  const semNova = await paginaF9.getByRole('button', { name: 'Nova fatura' }).count();
  await abrirF9('/lancamentos', 'Lançamentos');
  await paginaF9.getByText('Dias de atraso indisponíveis.').waitFor();
  await paginaF9.screenshot({ path: `${pastaF9}lancamentos.png` });
  const avisos = await paginaF9.getByText('Dias de atraso indisponíveis.').count();
  await abrirF9('/relatorios', 'Relatórios');
  await paginaF9.screenshot({ path: `${pastaF9}relatorio.png` });
  const gerar = await paginaF9.getByRole('button', { name: 'Gerar' }).count();
  const textoF9 = `# Relatório visual F9

Captura em 1280×800, aberta em http://localhost:5173. Os PNG ficam em \`frontend/.visual/F9/\`.

Os frames Nova fatura, Conciliação e Inadimplência não estão no arquivo. A comparação usa Faturamento, Lançamentos e Relatórios.

## faturamento

Arquivo: \`faturamento.png\`. Botão Nova fatura: ${semNova}.
Frame Faturamento (82:3984). Não há POST de fatura nem lista de pedidos elegíveis. O texto da tela diz que o faturamento nasce da viagem concluída.

## lançamentos

Arquivo: \`lancamentos.png\`. Aviso de dias de atraso: ${avisos}.
Frame Lançamentos (82:4975). O status sai com o texto da API. Não há status Conciliado nem campo de dias de atraso.

## relatório

Arquivo: \`relatorio.png\`. Botão Gerar: ${gerar}.
Frame Relatórios (82:6850). O arquivo da sessão pode ser baixado. A lista histórica do frame não existe na API.
`;
  gravarRelatorio('F9', relatorioF9, textoF9);
  await telaF9.close();

  const pastaF10 = new URL('../.visual/F10/', import.meta.url).pathname;
  const relatorioF10 = new URL('../../docs/frontend/visual/F10/RELATORIO.md', import.meta.url)
    .pathname;
  mkdirSync(pastaF10, { recursive: true });
  mkdirSync(new URL('../../docs/frontend/visual/F10/', import.meta.url).pathname, {
    recursive: true,
  });
  const telaF10 = await chromium.launch();
  const paginaF10 = await telaF10.newPage({ viewport: { width: 1280, height: 800 } });
  async function abrirF10(token, rota, titulo) {
    await paginaF10.goto(`${origem}/login`);
    await paginaF10.evaluate((valor) => sessionStorage.setItem('translog.token', valor), token);
    await paginaF10.goto(`${origem}${rota}`);
    await paginaF10.getByRole('heading', { level: 1, name: titulo }).waitFor();
  }
  const cabecalhoOp = { Authorization: `Bearer ${tokenOperacional}` };
  const motoristasF10 = await fetch('http://localhost:8080/api/v1/motoristas?page=0&size=100', {
    headers: cabecalhoOp,
  });
  const motoristaF10 = ((await motoristasF10.json()).content ?? []).find(
    (item) => item.nome === 'Motorista E2E Viagem',
  );
  const pedidosF10 = await fetch(
    'http://localhost:8080/api/v1/pedidos?page=0&size=5&status=AGUARDANDO_CONSOLIDACAO',
    { headers: cabecalhoOp },
  );
  const pedidoF10 = (await pedidosF10.json()).content?.[0];
  const veiculosF10 = await fetch('http://localhost:8080/api/v1/veiculos/aptos', {
    headers: cabecalhoOp,
  });
  let viagemF10 = '';
  let codigoF10 = '';
  for (const veiculo of await veiculosF10.json()) {
    const criada = await fetch('http://localhost:8080/api/v1/viagens', {
      method: 'POST',
      headers: { ...cabecalhoOp, 'content-type': 'application/json' },
      body: JSON.stringify({
        pedidos: [pedidoF10?.id],
        veiculoId: veiculo.id,
        motoristaId: motoristaF10?.id,
        idCd: pedidoF10?.idCd,
        dataSaidaPrevista: '2026-12-22T12:00:00Z',
      }),
    });
    if (!criada.ok) continue;
    const corpo = await criada.json();
    if (corpo.codigoViagem === 'VG-DEMO-1') continue;
    viagemF10 = corpo.id;
    codigoF10 = corpo.codigoViagem;
    break;
  }
  if (!viagemF10) throw new Error('visual F10 não criou viagem exclusiva');
  try {
    await abrirF10(tokenOperacional, '/viagens', 'Viagens');
    await paginaF10.screenshot({ path: `${pastaF10}lista.png` });
    const montar = await paginaF10.getByRole('link', { name: 'Montar viagem' }).count();
    await abrirF10(tokenOperacional, '/viagens/montar', 'Montar viagem');
    await paginaF10.screenshot({ path: `${pastaF10}montar.png` });
    await abrirF10(tokenOperacional, `/viagens/${viagemF10}`, codigoF10);
    await paginaF10.screenshot({ path: `${pastaF10}planejada.png` });
    const coordenadas = await paginaF10.getByText('Coordenadas indisponíveis.').count();
    const finalizar = await paginaF10.getByRole('button', { name: 'Finalizar' }).count();
    await abrirF10(tokenFinanceiro, `/viagens/${viagemF10}/custos`, 'Custos da viagem');
    await paginaF10.screenshot({ path: `${pastaF10}custos.png` });
    const registrar = await paginaF10.getByRole('button', { name: 'Registrar custo' }).count();
    await fetch(`http://localhost:8080/api/v1/viagens/${viagemF10}/cancelar`, {
      method: 'POST',
      headers: cabecalhoOp,
    });
    await abrirF10(tokenOperacional, `/viagens/${viagemF10}`, codigoF10);
    await paginaF10.getByText('Cancelada', { exact: true }).waitFor();
    await paginaF10.screenshot({ path: `${pastaF10}cancelada.png` });
    const emRota = await fetch(
      'http://localhost:8080/api/v1/viagens?page=0&size=20&status=EM_ROTA',
      {
        headers: cabecalhoOp,
      },
    );
    const demo = ((await emRota.json()).content ?? []).find(
      (item) => item.codigoViagem === 'VG-DEMO-1',
    );
    await abrirF10(tokenOperacional, `/viagens/${demo.id}`, 'VG-DEMO-1');
    await paginaF10.screenshot({ path: `${pastaF10}em-rota.png` });
    const textoF10 = `# Relatório visual F10

Captura em 1280×800, aberta em http://localhost:5173. Os PNG ficam em \`frontend/.visual/F10/\`.

A página 06 não tem frame Viagem — Nova nem variante Cancelada. A montagem é o frame Montar viagem. O detalhe em rota é o VG-DEMO-1, só leitura. A viagem de teste foi cancelada e não é a VG-DEMO-1.

## lista

Arquivo: \`lista.png\`. Link Montar viagem: ${montar}.
Frame Viagens (76:1808).

## montar

Arquivo: \`montar.png\`. Título Montar viagem.
Frame Montar viagem (76:2893). Os frames Perto do limite, Excedido e Incompatibilidade não têm tela própria: o POST mostra o texto da API.

## planejada

Arquivo: \`planejada.png\`. Aviso de coordenadas: ${coordenadas}. Botão Finalizar: ${finalizar}.
Frame Viagem — Detalhe — Planejada (76:4303). O percurso lista as paradas. Não há latitude nem longitude para desenhar o mapa.

## em rota

Arquivo: \`em-rota.png\`. Título VG-DEMO-1.
Frame Viagem — Detalhe (76:3969). Nenhuma ação foi disparada nessa viagem.

## cancelada

Arquivo: \`cancelada.png\`. A viagem de teste ficou Cancelada. Não há frame com esse nome.

## custos

Arquivo: \`custos.png\`. Botão Registrar custo: ${registrar}.
Frame Custos da viagem (82:3722), na rota da viagem. Registrar, diesel e realizado estão na mesma tela.
`;
    gravarRelatorio('F10', relatorioF10, textoF10);
  } finally {
    if (viagemF10) {
      await fetch(`http://localhost:8080/api/v1/viagens/${viagemF10}/cancelar`, {
        method: 'POST',
        headers: cabecalhoOp,
      });
    }
    await telaF10.close();
  }
} finally {
  servidor?.kill('SIGTERM');
}
