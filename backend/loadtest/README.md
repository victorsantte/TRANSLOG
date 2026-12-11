# Teste de carga — TransLog backend

Evidência de execução real de teste de carga sobre a API do TransLog (`localhost:8080`),
usada como comprovação experimental no TCC. Nenhum número aqui foi simulado: os arquivos
`resultado-*.json` e `resumo-*.txt` são a saída bruta do k6.

## 1. Ferramenta

| Item | Valor |
|---|---|
| Ferramenta | k6 |
| Versão | `k6 v2.4.0 (commit/dd9395906d, go1.26.11, darwin/arm64)` |
| Origem | binário estático oficial do release do GitHub, extraído em `/tmp/k6bin/` |
| Instalação no host | nenhuma (nada via brew/npm; o binário não faz parte do repositório) |

Por que esse caminho: `k6` não está instalado no host (`command not found`) e, no momento
da execução, o daemon do Docker não estava acessível a partir do shell do agente
(`Cannot connect to the Docker daemon`), o que impedia `docker run grafana/k6`. O release
oficial para `macos-arm64` foi baixado e executado localmente, sem instalar nada no sistema.

Obtenção do binário (reprodutível):

```bash
curl -sL -o /tmp/k6.zip \
  https://github.com/grafana/k6/releases/download/v2.4.0/k6-v2.4.0-macos-arm64.zip
unzip -o /tmp/k6.zip -d /tmp/k6bin
/tmp/k6bin/k6-v2.4.0-macos-arm64/k6 version
```

## 2. Endpoints testados

Fonte de verdade: `docs/api/openapi.yaml` (linhas conferidas no arquivo).

| Endpoint | Método | Linha no openapi | Papel no teste |
|---|---|---|---|
| `/api/v1/auth/login` | POST | 2765 (schemas `LoginRequest` 6166, `LoginView` 6179) | autenticação (1x por execução, no `setup()`) |
| `/api/v1/viagens?page=0&size=20` | GET | 734 | carga (listagem paginada de viagens) |
| `/api/v1/pedidos?page=0&size=20` | GET | 1477 | carga (listagem paginada de pedidos) |
| `/api/v1/notificacoes` | GET | 2980 | carga (consulta leve de apoio) |
| `/api/v1/me` | GET | 3203 | carga (consulta trivial, serve de referência) |
| `/api/v1/dashboard` | GET | 3405 | **excluído do mix de carga** |

`/api/v1/dashboard` foi retirado depois da primeira execução: com o perfil `Operacional`
ele responde **403** (verificado isoladamente com `curl`), então medi-lo mediria rejeição de
autorização, não carga. A primeira execução ficou registrada com ele no mix e está
documentada abaixo.

## 3. Cenários e thresholds

Script: `backend/loadtest/k6/cenario-basico.js`.

- **Autenticação uma única vez** em `setup()`; todos os VUs reutilizam o mesmo JWT
  (`Authorization: Bearer <token>`). Não há login por requisição.
- **Cenário (a) `carga_constante`** — executor `constant-vus`: 10 VUs por 30 s.
- **Cenário (b) `ramp_up`** — executor `ramping-vus`: 0 → 20 VUs em 15 s, patamar de
  20 VUs por 30 s, descida para 0 em 10 s.
- Cada iteração sorteia um dos quatro endpoints de leitura e dorme 0,2–1,0 s.
- Parâmetros configuráveis por variável de ambiente: `BASE_URL`, `EMAIL`, `SENHA`,
  `VUS_CONSTANTE`, `DURACAO_CONSTANTE`, `VUS_RAMP`, `RAMP_SUBIDA`, `RAMP_PLATO`, `RAMP_DESCIDA`.

Thresholds declarados no script:

```js
http_req_failed:                       rate<0.01
http_req_duration:                     p(95)<500, p(99)<1000
http_req_duration{cenario:constante}:  p(95)<500
http_req_duration{cenario:rampup}:     p(95)<500
login_falhas:                          rate<0.01
checks:                                rate>0.99
```

## 4. Como executar

Pré-requisito: infraestrutura e backend no ar (`backend/scripts/subir-demo.sh`; checagens
`lsof -iTCP:8080 -sTCP:LISTEN` e login respondendo 200).

```bash
TS=$(date +%Y%m%d-%H%M%S)
/tmp/k6bin/k6-v2.4.0-macos-arm64/k6 run \
  --out json=backend/loadtest/resultados/resultado-$TS.json \
  backend/loadtest/k6/cenario-basico.js 2>&1 \
  | tee backend/loadtest/resultados/resumo-$TS.txt
```

Código de saída `99` é convenção do k6 para "threshold violado"; não é falha de execução.

## 5. Resultados reais

### Execução 1 — `20261210-223522` (mix com `/dashboard`)

Arquivos: `resultados/resultado-20261210-223522.json`, `resultados/resumo-20261210-223522.txt`.
Duração: 1 m 21,7 s. VUs máximos: 30 (10 constantes + 20 no pico do ramp-up).

| Threshold | Resultado | Valor real |
|---|---|---|
| `checks rate>0.99` | ✗ | 88,83 % (183/206) |
| `http_req_duration p(95)<500` | ✗ | 26,70 s |
| `http_req_duration p(99)<1000` | ✗ | 35,07 s |
| `{cenario:constante} p(95)<500` | ✗ | 21,42 s |
| `{cenario:rampup} p(95)<500` | ✗ | 26,79 s |
| `http_req_failed rate<0.01` | ✗ | 22,11 % (23/104) |
| `login_falhas rate<0.01` | ✓ | 0,00 % |

Métricas HTTP: `avg=9,90 s  min=3,06 ms  med=9,54 s  max=37,04 s  p(90)=22,11 s  p(95)=26,70 s  p(99)=35,07 s`;
`http_reqs` 104 (1,27/s); iterações 102 (1,25/s); login (setup) 21,57 s.

As 23 falhas são **403** de `/api/v1/dashboard` para o perfil `Operacional`
(o check `sem 5xx` passou: não houve nenhum 5xx nesta execução).

### Execução 2 — `20261210-223733` (mix sem `/dashboard`)

Arquivos: `resultados/resultado-20261210-223733.json`, `resultados/resumo-20261210-223733.txt`.
Duração: 1 m 00,9 s. VUs máximos: 30.

| Threshold | Resultado | Valor real |
|---|---|---|
| `checks rate>0.99` | ✓ | 100,00 % (1322/1322) |
| `http_req_duration p(95)<500` | ✗ | 6,83 s |
| `http_req_duration p(99)<1000` | ✗ | 9,85 s |
| `{cenario:constante} p(95)<500` | ✗ | 9,70 s |
| `{cenario:rampup} p(95)<500` | ✗ | 4,99 s |
| `http_req_failed rate<0.01` | ✓ | 0,00 % (0/662) |
| `login_falhas rate<0.01` | ✓ | 0,00 % |

Métricas HTTP: `avg=1,17 s  min=2,99 ms  med=135,15 ms  max=12,51 s  p(90)=4,44 s  p(95)=6,83 s  p(99)=9,85 s`;
`http_reqs` 662 (10,87/s); iterações 661 (10,86/s); rede 3,0 MB recebidos / 424 kB enviados;
`iteration_duration` `avg=1,76 s  med=881,68 ms  p(95)=7,44 s`; login (setup) 5,49 s.

Por cenário: `constante` `avg=2,68 s med=1,24 s p(90)=7,54 s p(95)=9,70 s max=12,51 s`;
`rampup` `avg=906,65 ms med=83,78 ms p(90)=3,70 s p(95)=4,99 s max=12,28 s`.

Latência por endpoint (calculada dos pontos `http_req_duration` do JSON da execução 2):

| Endpoint | n | avg | p50 | p95 | max |
|---|---|---|---|---|---|
| `viagens` | 180 | 2.156 ms | 513 ms | 9.405 ms | 12.510 ms |
| `notificacoes` | 171 | 733 ms | 83 ms | 4.308 ms | 7.966 ms |
| `pedidos` | 155 | 787 ms | 52 ms | 4.395 ms | 6.879 ms |
| `me` | 155 | 866 ms | 165 ms | 5.114 ms | 7.527 ms |
| `login` | 1 | 5.496 ms | — | — | 5.496 ms |

### Controle sem carga concorrente

Requisições sequenciais com `curl`, token do mesmo usuário, imediatamente após as execuções:

```
/api/v1/viagens?page=0&size=20   HTTP=200  time=0,671 s
/api/v1/pedidos?page=0&size=20   HTTP=200  time=0,449 s
/api/v1/dashboard                HTTP=403  time=0,012 s
/api/v1/notificacoes             HTTP=200  time=0,148 s
/api/v1/me                       HTTP=200  time=0,122 s
```

Ou seja: sem concorrência o backend responde em 0,1–0,7 s; a degradação aparece só sob carga.

## 6. Ressalvas metodológicas (importantes)

1. **Gerador e servidor na mesma máquina.** O k6, o backend Java, o Docker (PostgreSQL,
   RabbitMQ, MongoDB) e o Vite rodaram no mesmo MacBook de **8 CPUs e 8 GB de RAM**. O load
   average medido durante as execuções ficou entre **22 e 30** (em 8 núcleos), com dezenas de
   outros processos ativos (`node`, `com.docke`, `Spotify`, o próprio agente). Boa parte da
   latência reportada é disputa de CPU/RAM do ambiente, não custo da aplicação.
2. **Limiares escolhidos no início, não ajustados depois.** Os thresholds (p95 < 500 ms,
   p99 < 1 s, erros < 1 %) foram declarados antes das execuções e não foram afrouxados;
   os resultados acima são os que o k6 imprimiu, inclusive as violações.
3. **Execuções não são réplicas limpas.** A execução 1 incluiu `/api/v1/dashboard`, que
   retorna 403 para o perfil `Operacional`; isso responde pelos ~22 % de falha e não foi
   tratado como falha de infraestrutura. A execução 2 removeu esse endpoint para isolar carga.
4. **Um único usuário e um token.** Todas as VUs usam o mesmo JWT do usuário de demonstração
   `operacional@translog.local`, então não há teste de contenção de sessão/usuário.
5. **Resultado honesto:** os thresholds de latência **não foram atingidos** em nenhuma das
   execuções. O que se comprova é que, nesta máquina saturada, a API mantém **0 % de erros
   e nenhum 5xx** até 30 VUs, absorvendo ~10,9 req/s, porém com cauda de latência muito acima
   do alvo.

## 7. Formato dos arquivos de resultado

O k6 grava `--out json` em **JSON Lines** (um objeto por linha). Para deixar os artefatos
consumíveis por qualquer parser JSON, cada `resultado-*.json` foi convertido em um **array
JSON** com os mesmos 1762 e 10066 pontos, sem alterar nenhum valor; os `.txt` são o stdout
original do k6, sem edição.

## 8. Arquivos

```
backend/loadtest/
├── README.md
├── k6/cenario-basico.js
└── resultados/
    ├── resultado-20261210-223522.json   (470 KB, k6 --out json, execução 1)
    ├── resumo-20261210-223522.txt       (14 KB, stdout da execução 1)
    ├── resultado-20261210-223733.json   (2,8 MB, k6 --out json, execução 2)
    └── resumo-20261210-223733.txt       (12 KB, stdout da execução 2)
```
