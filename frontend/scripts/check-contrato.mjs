import { readFileSync } from 'node:fs';

const yaml = readFileSync(new URL('../../docs/api/openapi.yaml', import.meta.url), 'utf8');
const vivo = await fetch('http://127.0.0.1:8080/v3/api-docs').then((resposta) => {
  if (!resposta.ok) throw new Error(`GET /v3/api-docs respondeu ${resposta.status}`);
  return resposta.json();
});

function extrairYaml(texto) {
  const linhas = texto.split('\n');
  const operacoes = new Map();
  const obrigatorios = new Map();
  let secao = '';
  let caminho = '';
  let metodo = '';
  let schema = '';
  let lendoObrigatorio = false;
  let noCorpo = false;
  let nosParametros = false;
  let esquemaDireto = false;
  let listaCorpo = false;
  for (const linha of linhas) {
    if (linha === 'paths:') {
      secao = 'paths';
      continue;
    }
    if (linha === 'components:') {
      secao = 'components';
      caminho = '';
      metodo = '';
      continue;
    }
    if (secao === 'paths') {
      const caminhoLinha = /^  (?:"([^"]+)"|(\/[^\s:]+)):\s*$/.exec(linha);
      if (caminhoLinha) {
        caminho = caminhoLinha[1] || caminhoLinha[2];
        metodo = '';
        continue;
      }
      const metodoLinha = /^    (get|post|put|patch|delete):\s*$/.exec(linha);
      if (caminho && metodoLinha) {
        metodo = metodoLinha[1];
        noCorpo = false;
        nosParametros = false;
        esquemaDireto = false;
        listaCorpo = false;
        operacoes.set(`${metodo.toUpperCase()} ${caminho}`, {
          parametros: [],
          corpo: '',
          campos: [],
        });
        continue;
      }
      if (!metodo) continue;
      const atual = operacoes.get(`${metodo.toUpperCase()} ${caminho}`);
      if (!atual) continue;
      if (linha.trim() === 'parameters:') {
        nosParametros = true;
        noCorpo = false;
      }
      if (linha.trim() === 'requestBody:') {
        noCorpo = true;
        nosParametros = false;
      }
      if (linha.trim().startsWith('responses:')) {
        noCorpo = false;
        nosParametros = false;
      }
      if (noCorpo && linha.trim() === 'schema:') esquemaDireto = true;
      if (noCorpo && (linha.trim().startsWith('type:') || linha.trim() === 'properties:')) {
        esquemaDireto = false;
      }
      if (noCorpo && esquemaDireto && linha.includes('$ref:') && !atual.corpo) {
        atual.corpo = linha.split('/').pop()?.replaceAll('"', '') ?? '';
        esquemaDireto = false;
      }
      if (noCorpo && linha.trim() === 'required:') {
        listaCorpo = true;
        continue;
      }
      if (listaCorpo && linha.trim().startsWith('- ')) {
        atual.campos.push(linha.trim().slice(2));
        continue;
      }
      if (listaCorpo) listaCorpo = false;
      if (nosParametros && linha.includes('name:')) {
        atual.parametros.push({ nome: linha.split('name:')[1].trim(), required: false });
      }
      if (nosParametros && /required:\s*true/.test(linha)) {
        const ultimo = atual.parametros.at(-1);
        if (ultimo) ultimo.required = true;
      }
      continue;
    }
    if (secao === 'components' && /^    [A-Za-z0-9]+:$/.test(linha)) {
      schema = linha.trim().replace(':', '');
      lendoObrigatorio = false;
      if (!obrigatorios.has(schema)) obrigatorios.set(schema, []);
      continue;
    }
    if (secao === 'components' && schema && /^      required:$/.test(linha)) {
      lendoObrigatorio = true;
      continue;
    }
    if (lendoObrigatorio && /^        - /.test(linha)) {
      obrigatorios.get(schema)?.push(linha.trim().slice(2));
      continue;
    }
    if (lendoObrigatorio && !/^        - /.test(linha)) lendoObrigatorio = false;
  }
  return { operacoes, obrigatorios };
}

function extrairVivo(doc) {
  const operacoes = new Map();
  const obrigatorios = new Map();
  for (const [nome, schema] of Object.entries(doc.components?.schemas ?? {})) {
    obrigatorios.set(nome, [...(schema.required ?? [])].sort());
  }
  for (const [caminho, item] of Object.entries(doc.paths ?? {})) {
    for (const metodo of ['get', 'post', 'put', 'patch', 'delete']) {
      const op = item[metodo];
      if (!op) continue;
      const conteudo =
        op.requestBody?.content?.['application/json'] ??
        op.requestBody?.content?.['multipart/form-data'];
      const schema = conteudo?.schema;
      const ref = schema?.$ref ?? '';
      const corpo = ref.split('/').pop() ?? '';
      const campos = schema?.required ?? [];
      const parametros = (op.parameters ?? [])
        .filter((parametro) => parametro.required)
        .map((parametro) => parametro.name)
        .sort();
      operacoes.set(`${metodo.toUpperCase()} ${caminho}`, { corpo, campos, parametros });
    }
  }
  return { operacoes, obrigatorios };
}

const local = extrairYaml(yaml);
const remoto = extrairVivo(vivo);
const falhas = [];
const chaves = new Set([...local.operacoes.keys(), ...remoto.operacoes.keys()]);
for (const chave of chaves) {
  if (!local.operacoes.has(chave)) falhas.push(`só no vivo: ${chave}`);
  if (!remoto.operacoes.has(chave)) falhas.push(`só no YAML: ${chave}`);
}
for (const [chave, op] of remoto.operacoes) {
  const doYaml = local.operacoes.get(chave);
  if (!doYaml) continue;
  const paramsYaml = doYaml.parametros
    .filter((item) => item.required)
    .map((item) => item.nome)
    .sort();
  if (paramsYaml.join(',') !== op.parametros.join(',')) {
    falhas.push(
      `${chave} parâmetros obrigatórios YAML=${paramsYaml.join(',')} vivo=${op.parametros.join(',')}`,
    );
  }
  const corpoYaml = (
    doYaml.campos.length ? doYaml.campos : (local.obrigatorios.get(doYaml.corpo) ?? [])
  )
    .slice()
    .sort();
  const corpoVivo = (
    op.campos.length ? op.campos : op.corpo ? (remoto.obrigatorios.get(op.corpo) ?? []) : []
  )
    .slice()
    .sort();
  if (corpoYaml.join(',') !== corpoVivo.join(',')) {
    falhas.push(
      `${chave} corpo obrigatório YAML=${corpoYaml.join(',')} vivo=${corpoVivo.join(',')}`,
    );
  }
}
if (falhas.length) {
  falhas.slice(0, 30).forEach((item) => console.error(item));
  console.error(`check:contrato ${falhas.length} divergências`);
  process.exit(1);
}
console.log(`check:contrato ok (${remoto.operacoes.size} operações, campos obrigatórios iguais)`);
