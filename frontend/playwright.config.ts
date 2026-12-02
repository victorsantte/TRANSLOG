import { existsSync, readdirSync } from 'node:fs';

import { defineConfig } from 'playwright/test';

const configurado = process.env.PLAYWRIGHT_BROWSERS_PATH;

if (configurado && configurado !== '0' && existsSync(configurado)) {
  const instalados = readdirSync(configurado, { withFileTypes: true }).some(
    (entrada) => entrada.isDirectory() && entrada.name.startsWith('chromium'),
  );
  if (!instalados) {
    delete process.env.PLAYWRIGHT_BROWSERS_PATH;
  }
}

export default defineConfig({
  testDir: 'e2e',
  timeout: 60_000,
  workers: 1,
  use: { baseURL: 'http://localhost:5173', viewport: { width: 390, height: 844 } },
  webServer: {
    command: 'npm run dev -- --host localhost --port 5173',
    url: 'http://localhost:5173/login',
    reuseExistingServer: true,
  },
});
