import { mkdirSync, writeFileSync } from 'node:fs';
import { spawn } from 'node:child_process';
import { chromium } from 'playwright';

const pastaPng = new URL('../.visual/F2/', import.meta.url).pathname;
const relatorio = new URL('../../docs/frontend/visual/F2/RELATORIO.md', import.meta.url).pathname;
mkdirSync(pastaPng, { recursive: true });
mkdirSync(new URL('../../docs/frontend/visual/F2/', import.meta.url).pathname, { recursive: true });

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
  servidor = spawn('npm', ['run', 'dev', '--', '--host', '127.0.0.1', '--port', '5173'], {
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
  await browser.close();
  const texto = `# Relatório visual F2

Captura por variante, com o viewport em 1280×800. Os PNG ficam em \`frontend/.visual/F2/\` e o git ignora essa pasta.

## login

Arquivo: \`login.png\`. Textos fixos: TRANSLOG, E-mail, Senha, Entrar.
Medidas lidas na captura: cartão ${login?.largura ?? '—'}×${login?.altura ?? '—'} px, campo ${campo?.largura ?? '—'}×${campo?.altura ?? '—'} px, botão ${entrar?.largura ?? '—'}×${entrar?.altura ?? '—'} px, raio do cartão ${login?.raio ?? '—'}, borda ${login?.borda ?? '—'}.
Tokens: superficie/card, borda/padrao (2 px), raio/8, sombra dura card 4/4, campo-altura 44, espacamento/16 e espacamento/24.

## sem permissão

Arquivo: \`sem-permissao.png\`. Textos fixos: Sem permissão, Você não pode abrir esta tela., Voltar.
Medidas lidas na captura: título ${sem?.largura ?? '—'}×${sem?.altura ?? '—'} px, link ${voltar?.largura ?? '—'}×${voltar?.altura ?? '—'} px.
Tokens: texto/primario, espacamento/24 no miolo da casca.

## erro

Arquivo: \`erro.png\`. Textos fixos: Erro, Algo deu errado, Tentar de novo.
Medidas lidas na captura: título ${erro?.largura ?? '—'}×${erro?.altura ?? '—'} px, botão ${tentar?.largura ?? '—'}×${tentar?.altura ?? '—'} px.
Tokens: texto/primario, borda/padrao, superficie/pagina.
`;
  writeFileSync(relatorio, texto);
  console.log('visual F2: relatório em docs/frontend/visual/F2/RELATORIO.md');
} finally {
  servidor?.kill('SIGTERM');
}
