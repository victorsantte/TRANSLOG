import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { test, expect } from './fixture';
import { USUARIOS } from './usuarios';
import { rotasDoPerfil, type Perfil } from '../src/permissoes/menus';

const arquivo = 'e2e/.auth/tokens.json';

test.beforeAll(async ({ request }) => {
  mkdirSync('e2e/.auth', { recursive: true });
  const sessoes: Record<string, string> = {};
  for (const usuario of USUARIOS) {
    const resposta = await request.post('http://127.0.0.1:8080/api/v1/auth/login', {
      data: { email: usuario.email, senha: usuario.senha },
    });
    expect(resposta.ok()).toBeTruthy();
    const corpo = (await resposta.json()) as { accessToken?: string };
    if (!corpo.accessToken) throw new Error(`login sem token: ${usuario.perfil}`);
    sessoes[usuario.perfil] = corpo.accessToken;
  }
  writeFileSync(arquivo, JSON.stringify(sessoes));
});

test('botão sem ID nas rotas de cada perfil', async ({ browser }) => {
  const sessoes = JSON.parse(readFileSync(arquivo, 'utf8')) as Record<string, string>;
  for (const usuario of USUARIOS) {
    const contexto = await browser.newContext();
    await contexto.addInitScript((token) => {
      sessionStorage.setItem('translog.token', token);
    }, sessoes[usuario.perfil]);
    const pagina = await contexto.newPage();
    const rotas = rotasDoPerfil(usuario.perfil as Perfil);
    for (const rota of rotas) {
      await pagina.goto(rota);
      const faltas = await pagina
        .locator('button, a[href], [role=button], input[type=submit]')
        .evaluateAll((nos) =>
          nos
            .filter((no) => {
              const estilo = getComputedStyle(no);
              const visivel = estilo.visibility !== 'hidden' && estilo.display !== 'none';
              return visivel && !no.getAttribute('data-acao');
            })
            .map((no) => no.textContent?.trim() || no.tagName),
        );
      expect(faltas, `${usuario.perfil} ${rota}`).toEqual([]);
    }
    await contexto.close();
  }
  const galeria = await browser.newPage();
  await galeria.goto('/_dev/componentes');
  const faltasGaleria = await galeria
    .locator('button, a[href], [role=button], input[type=submit]')
    .evaluateAll((nos) =>
      nos
        .filter((no) => {
          const estilo = getComputedStyle(no);
          const visivel = estilo.visibility !== 'hidden' && estilo.display !== 'none';
          return visivel && !no.getAttribute('data-acao');
        })
        .map((no) => no.textContent?.trim() || no.tagName),
    );
  expect(faltasGaleria, '/_dev/componentes').toEqual([]);
  await galeria.close();
});
