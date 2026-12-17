// Node 24+. Verificações rápidas sem autenticação nem gravação no banco.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { MENU } from '../src/permissoes/menus.ts';
import { estadoDaMontagem } from '../src/paginas/regrasMontagem.ts';
import { motivoDaAcao } from '../src/paginas/regrasViagem.ts';
import { montarItem } from '../src/paginas/operacao.ts';
const tela = (n) => readFileSync(new URL('../src/paginas/' + n + '.tsx', import.meta.url), 'utf8');
test('Diretoria cobre todas as ações financeiras do menu', () => {
  for (const { acesso, rota } of MENU)
    if (acesso.Financeiro) assert.equal(acesso.Diretoria, acesso.Financeiro, rota);
});
test('A autorização fiscal usa a permissão e não o nome do perfil', () => {
  for (const n of ['CiotVale', 'DocumentosFiscais']) {
    assert.match(tela(n), /usePode\('FISCAL_GERENCIAR'\)/);
    assert.doesNotMatch(tela(n), /perfil === 'Financeiro'/);
  }
});
test('Controle de capacidade por peso', () =>
  assert.equal(estadoDaMontagem([{ pesoKg: 70 }, { pesoKg: 35 }], { kg: 100 }), 'excedido'));
test('Controle de capacidade por volume', () =>
  assert.equal(estadoDaMontagem([{ volumeM3: 11 }], { kg: 200, m3: 10 }), 'excedido'));
test('Carga incompatível', () =>
  assert.equal(
    estadoDaMontagem([{ tipo: 'PERIGOSA' }, { tipo: 'SECA' }], { kg: 100 }),
    'incompativel',
  ));
test('Início e encerramento obedecem à situação da viagem', () => {
  assert.equal(motivoDaAcao('iniciada', 'PLANEJADA', 'V'), null);
  assert.ok(motivoDaAcao('finalizada', 'PLANEJADA', 'V'));
  assert.equal(motivoDaAcao('finalizada', 'EM_ROTA', 'V'), null);
});
test('O envio do pedido usa a coleção inteira', () => {
  assert.match(tela('Pedido'), /itens: cargas.map\(montarItem\)/);
  const itens = ['água', 'suco'].map((descricao) =>
    montarItem({ descricao, quantidade: '1', pesoKg: '10', volumeM3: '2', valorDeclarado: '25' }),
  );
  assert.deepEqual(
    itens.map((i) => i.descricao),
    ['água', 'suco'],
  );
});
test('A edição de frete preserva percentual e situação', () => {
  const t = tela('TabelaFrete');
  assert.match(t, /regra.percentualAdValorem \?\? 0/);
  assert.match(t, /tabela\?\.ativa \?\? true/);
  assert.doesNotMatch(t, /\.\.\.regra, percentualAdValorem: 0/);
});
