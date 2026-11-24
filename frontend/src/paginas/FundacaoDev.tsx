import { CATALOGO_CHIPS } from '../componentes/chips';
import {
  Abas,
  Avatar,
  Card,
  CardKpi,
  Contador,
  EtiquetaCategoria,
  FaixaAlerta,
  ItemChecklist,
  ItemLinhaTempo,
  ItemLista,
  ItemNotificacao,
} from '../componentes/Pecas';
import { BarraCapacidade } from '../componentes/BarraCapacidade';
import { Botao, BotaoIcone, BotaoSimples, BotaoSobreposicao } from '../componentes/Botao';
import {
  AreaTexto,
  Busca,
  CaixaSelecao,
  CampoData,
  CampoTexto,
  EnvioArquivo,
  Interruptor,
  Opcao,
  Selecao,
} from '../componentes/Campos';
import { ChipEstado } from '../componentes/ChipEstado';
import { Icone } from '../componentes/icones';
import { Modal } from '../componentes/Modal';
import { BarraLateral, GrupoMenu, ItemMenu, Migalhas } from '../componentes/Navegacao';
import { DialogoConfirmacao, Toast } from '../componentes/Sobreposicao';
import {
  BotaoAcao,
  BotaoPagina,
  EstadoTabela,
  LinhaTabela,
  Paginacao,
} from '../componentes/Tabela';
import estilos from './FundacaoDev.module.css';

export function FundacaoDev() {
  return (
    <main className={estilos.pagina}>
      <h1>Fundação</h1>
      <section id="barra" className={estilos.faixa}>
        <BarraLateral>
          <GrupoMenu grupo="Visão geral">
            <ItemMenu icone="grade" rotulo="Dashboard" estado="Ativo" />
          </GrupoMenu>
          <GrupoMenu grupo="Operação">
            <ItemMenu icone="pacote" rotulo="Pedidos" mostrarContador contador="12" />
            <ItemMenu icone="relogio" rotulo="SLA e ocorrências" mostrarContador contador="3" />
          </GrupoMenu>
        </BarraLateral>
        <div id="barra-capacidade">
          <BarraCapacidade rotulo="Dentro do limite" estado="Verde" percentual={64} />
          <BarraCapacidade rotulo="Perto do limite" estado="Amarelo" percentual={92} />
          <BarraCapacidade rotulo="Excedido" estado="Vermelho" percentual={108} />
        </div>
      </section>
      <section id="chip" className={estilos.chips}>
        {Object.entries(CATALOGO_CHIPS).map(([dominio, estados]) =>
          Object.keys(estados).map((estado) => (
            <ChipEstado key={`${dominio}-${estado}`} dominio={dominio} estado={estado} />
          )),
        )}
      </section>
      <section id="modal" className={estilos.modais}>
        <Modal tipo="Formulário" titulo="Novo usuário" aberto galeria aoFechar={() => undefined}>
          <div className={estilos.grade}>
            <CampoTexto rotulo="Nome" estado="Padrão" />
            <CampoTexto rotulo="E-mail" estado="Erro" ajuda="Informe um e-mail válido." />
            <Selecao rotulo="Perfil" opcoes={['Operacional']} estado="Padrão" />
            <Selecao rotulo="Estabelecimento" opcoes={['Matriz']} estado="Padrão" />
          </div>
          <CaixaSelecao rotulo="Matriz" marcado />
          <CaixaSelecao rotulo="Filial" />
        </Modal>
        <Modal
          tipo="Confirmação"
          titulo="Inativar usuário?"
          aberto
          galeria
          aoFechar={() => undefined}
        >
          Confirme a inativação.
        </Modal>
        <Modal tipo="Bloqueio" titulo="Bloquear veículo" aberto galeria aoFechar={() => undefined}>
          <AreaTexto rotulo="Motivo" estado="Erro" ajuda="Informe o motivo do bloqueio." />
          <CaixaSelecao rotulo="Confirmo o bloqueio." />
        </Modal>
      </section>
      <Abas abas={['Pedidos', 'Viagens']} ativa="Pedidos" />
      <Avatar iniciais="TL" tom="Cobalto-claro" />
      <Botao acao="exemplo">Primário</Botao>
      <BotaoSimples acao="simples" tipo="Secundário">
        Secundário
      </BotaoSimples>
      <BotaoIcone acao="icone" rotulo="Caminhão">
        <Icone nome="caminhao" />
      </BotaoIcone>
      <BotaoSobreposicao acao="sobreposicao" tipo="Perigo">
        Perigo
      </BotaoSobreposicao>
      <Busca rotulo="Busca" estado="Padrão" />
      <CaixaSelecao rotulo="Marcado" marcado />
      <CampoTexto rotulo="Campo" estado="Padrão" />
      <Card titulo="Card" descricao="Descrição" fundo="Papel" />
      <CardKpi rotulo="Viagens" icone="caminhao" valor="12" />
      <Contador numero="3" tom="Marca" />
      <CampoData rotulo="Data" estado="Padrão" />
      <EnvioArquivo rotulo="Arquivo" estado="Padrão" />
      <EtiquetaCategoria texto="Seca" fundo="Aço" />
      <FaixaAlerta mensagem="Atenção ao prazo" nivel="Atenção" />
      <Interruptor rotulo="Ligado" ligado />
      <ItemChecklist titulo="CIOT" nivel="OK" />
      <ItemLinhaTempo data="24/11" titulo="Saída" descricao="CD" estado="Atual" />
      <ItemNotificacao titulo="Aviso" descricao="Fila" tipo="Info" />
      <ItemLista rotulo="Opção" estado="Selecionado" />
      <Migalhas niveis={['Início', 'Viagens']} />
      <Opcao rotulo="Opção" marcado />
      <Selecao rotulo="Perfil" opcoes={['Operacional']} estado="Padrão" />
      <DialogoConfirmacao tipo="Padrão" titulo="Confirmar" mensagem="Seguir?" />
      <Toast tipo="Sucesso" mensagem="Salvo" />
      <BotaoAcao acao="Ver" />
      <BotaoPagina tipo="Número" numero="1" estado="Ativa" />
      <EstadoTabela estado="Vazio" titulo="Nada por aqui" mensagem="Sem registros." />
      <table>
        <tbody>
          <LinhaTabela codigo="VG-1" cliente="Cliente" valor="R$ 10" />
        </tbody>
      </table>
      <Paginacao pagina={1} total={2} />
      <AreaTexto rotulo="Notas" estado="Padrão" />
    </main>
  );
}
