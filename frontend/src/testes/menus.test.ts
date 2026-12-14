import { itensDoPerfil, PERFIS } from '../permissoes/menus';

function rotulos(perfil: (typeof PERFIS)[number]) {
  return itensDoPerfil(perfil).map((item) => item.rotulo);
}

test('os sete menus seguem a regra', () => {
  expect(PERFIS).toHaveLength(7);
  for (const nome of ['Dashboard', 'Veículos', 'Clientes']) {
    expect(rotulos('Operacional')).not.toContain(nome);
  }
  expect(itensDoPerfil('Gestão').find((item) => item.rotulo === 'Armazém')?.acesso.Gestão).toBe(
    'consulta',
  );
  for (const nome of ['Pedidos', 'Armazém', 'Veículos', 'Manutenção', 'Motoristas']) {
    expect(rotulos('Diretoria')).not.toContain(nome);
  }
  expect(
    itensDoPerfil('Financeiro').find((item) => item.rotulo === 'Viagens')?.acesso.Financeiro,
  ).toBe('consulta');
  expect(
    itensDoPerfil('Administração')
      .filter((item) => item.grupo === 'Frota')
      .map((item) => item.rotulo),
  ).toEqual(['Motoristas']);
  expect(rotulos('Manutenção')).toEqual(expect.arrayContaining(['Veículos', 'Manutenção']));
  expect(rotulos('Motorista')).toEqual(['Minha viagem']);
});

test('somente Administração pode gerenciar setores e estabelecimentos', () => {
  for (const rota of ['/setores', '/estabelecimentos']) {
    expect(PERFIS.filter((perfil) => itensDoPerfil(perfil).some((i) => i.rota === rota))).toEqual([
      'Administração',
    ]);
  }
});
