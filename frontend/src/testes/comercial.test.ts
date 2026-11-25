import { describe, expect, it } from 'vitest';
import { normalizarErro } from '../api/erros';
import { diferencas, mostrarFaixaFrete } from '../paginas/comercial';

describe('diferenças da auditoria', () => {
  it('mostra só o campo que mudou e esconde senha', () => {
    const linhas = diferencas(
      { telefone: '81999990000', nome: 'e2e', senha_hash: 'segredo' },
      { telefone: '81988880000', nome: 'e2e', senha_hash: 'outro' },
    );
    expect(linhas).toEqual([{ campo: 'telefone', antes: '81999990000', depois: '81988880000' }]);
  });
});

describe('faixa de tabela de frete', () => {
  it('só aparece para quem precifica e não tem tabela ativa', () => {
    expect(mostrarFaixaFrete(true, [])).toBe(true);
    expect(mostrarFaixaFrete(true, [{ ativa: true }])).toBe(false);
    expect(mostrarFaixaFrete(false, [])).toBe(false);
  });
});

describe('erro no campo', () => {
  it('guarda o mapa erros do 400', async () => {
    const resposta = new Response(
      JSON.stringify({ detail: 'Um ou mais campos são inválidos', erros: { email: 'inválido' } }),
      { status: 400, statusText: 'Bad Request' },
    );
    const erro = await normalizarErro(resposta);
    expect(erro.status).toBe(400);
    expect(erro.campos.email).toBe('inválido');
  });
});
