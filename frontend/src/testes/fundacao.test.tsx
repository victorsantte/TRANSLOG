import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { MemoryRouter } from 'react-router';
import { BarraCapacidade } from '../componentes/BarraCapacidade';
import { ItemLinhaTempo } from '../componentes/Pecas';
import { Botao } from '../componentes/Botao';
import { Chip } from '../componentes/ChipEstado';
import { EstadoVazio } from '../componentes/EstadoVazio';
import { Modal } from '../componentes/Modal';
import { Skeleton, type EstiloLinha } from '../componentes/Skeleton';
import botaoCss from '../componentes/Botao.module.css?raw';
import skeletonCss from '../componentes/Skeleton.module.css?raw';

test('chip sem ícone e sem texto falha', () => {
  expect(() => render(<Chip texto="" icone={null} tom="neutro" />)).toThrow(
    'Chip de estado exige ícone e texto',
  );
});

test('barra 108% trava em 100% e mostra +8%', () => {
  render(<BarraCapacidade rotulo="Peso" estado="Vermelho" percentual={108} />);
  expect(screen.getByText('+8%')).toBeInTheDocument();
  expect(screen.getByTestId('preenchimento')).toHaveStyle({ width: '100%' });
});

test('botão primário usa texto branco sobre cobalto e foco visível', () => {
  render(
    <MemoryRouter>
      <Botao acao="salvar">Salvar</Botao>
    </MemoryRouter>,
  );
  const botao = screen.getByRole('button', { name: 'Salvar' });
  const sonda = document.createElement('div');
  sonda.style.color = 'var(--texto-sobre-acao)';
  sonda.style.backgroundColor = 'var(--acao-primaria)';
  document.body.append(sonda);
  const estilo = getComputedStyle(botao);
  const referencia = getComputedStyle(sonda);
  expect(estilo.color).toBe(referencia.color);
  expect(estilo.backgroundColor).toBe(referencia.backgroundColor);
  sonda.remove();
  expect(botaoCss).toMatch(/:focus-visible/);
  expect(botaoCss).toContain('var(--foco-anel)');
});

test('modal fecha com Esc e devolve o foco', async () => {
  const usuario = userEvent.setup();
  render(<Gatilho />);
  const abrir = screen.getByRole('button', { name: 'Abrir' });
  await usuario.click(abrir);
  expect(screen.getByRole('dialog')).toBeInTheDocument();
  await usuario.keyboard('{Escape}');
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(abrir).toHaveFocus();
});

const ALTURA_LINHA: Record<EstiloLinha, number> = {
  H1: 40,
  H2: 32,
  H3: 24,
  Corpo: 20,
  'Corpo mobile': 24,
  Rótulo: 16,
  Código: 20,
  KPI: 44,
  Botão: 20,
  Motorista: 24,
};

function caixaDe(no: Element) {
  const estilo = getComputedStyle(no);
  return { largura: estilo.width, altura: estilo.height };
}

test('skeleton conserva a largura e a altura do que substitui', () => {
  expect(skeletonCss).toMatch(/prefers-reduced-motion:\s*reduce/);
  for (const [estilo, altura] of Object.entries(ALTURA_LINHA) as [EstiloLinha, number][]) {
    const { unmount } = render(
      <div style={{ width: 240 }}>
        <div data-testid="original" style={{ width: '100%', height: altura }} />
        <Skeleton tamanho="linha" estilo={estilo} />
      </div>,
    );
    const original = screen.getByTestId('original');
    const substituto = original.nextElementSibling;
    if (!substituto) throw new Error('skeleton ausente');
    const antes = caixaDe(original);
    const depois = caixaDe(substituto);
    expect(antes.altura).toBe(`${altura}px`);
    expect(depois).toEqual(antes);
    unmount();
  }

  const { unmount: soltarCard } = render(
    <div style={{ width: 240 }}>
      <div data-testid="original" style={{ boxSizing: 'border-box', width: '100%', height: 60 }} />
      <Skeleton tamanho="card" />
    </div>,
  );
  const card = screen.getByTestId('original');
  const cardSkeleton = card.nextElementSibling;
  if (!cardSkeleton) throw new Error('skeleton ausente');
  expect(caixaDe(card).altura).not.toBe('auto');
  expect(caixaDe(cardSkeleton)).toEqual(caixaDe(card));
  soltarCard();

  const { unmount: soltarLinha } = render(
    <table style={{ width: 240, borderCollapse: 'collapse' }}>
      <tbody>
        <tr>
          <td style={{ padding: 0 }}>
            <div data-testid="original" style={{ width: '100%', height: 20 }} />
            <Skeleton tamanho="linhaTabela" />
          </td>
        </tr>
      </tbody>
    </table>,
  );
  const linha = screen.getByTestId('original');
  const linhaSkeleton = linha.nextElementSibling;
  if (!linhaSkeleton) throw new Error('skeleton ausente');
  expect(caixaDe(linha).altura).toBe('20px');
  expect(caixaDe(linhaSkeleton)).toEqual(caixaDe(linha));
  soltarLinha();
});

test('item da linha do tempo mantém o estado sem o conector', () => {
  const { rerender } = render(
    <ItemLinhaTempo
      mostrarConector={false}
      data="24/11"
      titulo="Saída"
      descricao="CD"
      estado="Pendente"
    />,
  );
  expect(screen.getByText('Pendente')).toBeInTheDocument();
  expect(screen.queryByTestId('conector')).not.toBeInTheDocument();
  rerender(
    <ItemLinhaTempo
      mostrarConector
      data="24/11"
      titulo="Saída"
      descricao="CD"
      estado="Concluído"
    />,
  );
  expect(screen.getByText('Concluído')).toBeInTheDocument();
  expect(screen.getByTestId('conector')).toBeInTheDocument();
  rerender(
    <ItemLinhaTempo mostrarConector data="24/11" titulo="Saída" descricao="CD" estado="Atual" />,
  );
  expect(screen.getByText('Atual')).toBeInTheDocument();
});

test('estado vazio sempre tem título', () => {
  render(<EstadoVazio icone="caixa" titulo="Nada por aqui" descricao="A lista está sem itens." />);
  expect(screen.getByRole('heading', { name: 'Nada por aqui' })).toBeInTheDocument();
  expect(() => render(<EstadoVazio icone="caixa" titulo="   " descricao="Sem título." />)).toThrow(
    'Estado vazio exige título',
  );
});

function Gatilho() {
  const [aberto, setAberto] = useState(false);
  return (
    <>
      <button type="button" data-acao="modal.teste.abrir" onClick={() => setAberto(true)}>
        Abrir
      </button>
      <Modal
        tipo="Confirmação"
        titulo="Confirmar"
        aberto={aberto}
        aoFechar={() => setAberto(false)}
      >
        Texto
      </Modal>
    </>
  );
}
