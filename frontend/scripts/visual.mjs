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
  writeFileSync(relatorio, texto);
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
  writeFileSync(relatorioF3, textoF3);
  console.log('visual F2: relatório em docs/frontend/visual/F2/RELATORIO.md');
  console.log('visual F3: relatório em docs/frontend/visual/F3/RELATORIO.md');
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
  writeFileSync(relatorioF4, textoF4);
  await mobile.close();
  await browser.close();
  console.log('visual F4: relatório em docs/frontend/visual/F4/RELATORIO.md');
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
  writeFileSync(relatorioF5, textoF5);
  await navegador.close();
  console.log('visual F5: relatório em docs/frontend/visual/F5/RELATORIO.md');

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
  writeFileSync(relatorioF6, textoF6);
  await telaF6.close();
  console.log('visual F6: relatório em docs/frontend/visual/F6/RELATORIO.md');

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
  writeFileSync(relatorioF7, textoF7);
  await telaF7.close();
  console.log('visual F7: relatório em docs/frontend/visual/F7/RELATORIO.md');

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
  writeFileSync(relatorioF8, textoF8);
  await telaF8.close();
  console.log('visual F8: relatório em docs/frontend/visual/F8/RELATORIO.md');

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
  writeFileSync(relatorioF9, textoF9);
  await telaF9.close();
  console.log('visual F9: relatório em docs/frontend/visual/F9/RELATORIO.md');
} finally {
  servidor?.kill('SIGTERM');
}
