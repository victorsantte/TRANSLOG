import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Rate } from 'k6/metrics';

// Endpoints e contratos conferidos em docs/api/openapi.yaml:
//   POST /api/v1/auth/login         (linha 2765; schemas LoginRequest 6166 / LoginView 6179)
//   GET  /api/v1/viagens?page&size  (linha 734; exige pageable)
//   GET  /api/v1/pedidos?page&size  (linha 1477)
//   GET  /api/v1/notificacoes       (linha 2980)
//   GET  /api/v1/me                 (linha 3203)
//   GET  /api/v1/dashboard          (linha 3405)

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const EMAIL = __ENV.EMAIL || 'operacional@translog.local';
const SENHA = __ENV.SENHA || 'Demo@12345';
const SIZE = __ENV.PAGE_SIZE || '20';

const loginTrend = new Trend('login_duration', true);
const loginFalhas = new Rate('login_falhas');

export const options = {
  scenarios: {
    // (a) carga constante: VUs fixos por X segundos
    carga_constante: {
      executor: 'constant-vus',
      vus: Number(__ENV.VUS_CONSTANTE || 10),
      duration: __ENV.DURACAO_CONSTANTE || '30s',
      gracefulStop: '5s',
      tags: { cenario: 'constante' },
    },
    // (b) ramp-up gradual com patamar de sustentacao e descida
    ramp_up: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: __ENV.RAMP_SUBIDA || '15s', target: Number(__ENV.VUS_RAMP || 20) },
        { duration: __ENV.RAMP_PLATO || '30s', target: Number(__ENV.VUS_RAMP || 20) },
        { duration: __ENV.RAMP_DESCIDA || '10s', target: 0 },
      ],
      gracefulRampDown: '5s',
      tags: { cenario: 'rampup' },
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500', 'p(99)<1000'],
    'http_req_duration{cenario:constante}': ['p(95)<500'],
    'http_req_duration{cenario:rampup}': ['p(95)<500'],
    login_falhas: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
};

// Um unico login por execucao; todos os VUs reutilizam o mesmo token JWT.
export function setup() {
  const res = http.post(
    `${BASE_URL}/api/v1/auth/login`,
    JSON.stringify({ email: EMAIL, senha: SENHA }),
    { headers: { 'Content-Type': 'application/json' }, tags: { endpoint: 'login' } }
  );

  loginTrend.add(res.timings.duration);
  const ok = res.status === 200 && !!res.json('accessToken');
  loginFalhas.add(!ok);

  if (!ok) {
    console.error(`login falhou: status=${res.status} body=${String(res.body).slice(0, 300)}`);
    throw new Error(`Nao foi possivel autenticar (status ${res.status}); teste de carga abortado.`);
  }

  return { token: res.json('accessToken') };
}

// GET /api/v1/dashboard (linha 3405) fica fora do mix de carga: o perfil Operacional
// recebe 403 (verificado com curl), entao mediria rejeicao de autorizacao, nao carga.
const LEITURAS = [
  { nome: 'viagens', url: `${BASE_URL}/api/v1/viagens?page=0&size=${SIZE}` },
  { nome: 'pedidos', url: `${BASE_URL}/api/v1/pedidos?page=0&size=${SIZE}` },
  { nome: 'notificacoes', url: `${BASE_URL}/api/v1/notificacoes` },
  { nome: 'me', url: `${BASE_URL}/api/v1/me` },
];

export default function (data) {
  const headers = { Authorization: `Bearer ${data.token}`, Accept: 'application/json' };
  const alvo = LEITURAS[Math.floor(Math.random() * LEITURAS.length)];

  const res = http.get(alvo.url, { headers, tags: { endpoint: alvo.nome } });

  check(res, {
    'status 2xx': (r) => r.status >= 200 && r.status < 300,
    'sem 5xx': (r) => r.status < 500,
  });

  sleep(Math.random() * 0.8 + 0.2);
}
