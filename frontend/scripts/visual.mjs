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
} finally {
  servidor?.kill('SIGTERM');
}
