package com.translog.financeiro.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.translog.comum.domain.NaoEncontradoException;

/** Projeção atual dos cadastros, separada do documento fiscal versionado. */
@RestController
public class ConferenciaFiscalController {
    private final JdbcTemplate jdbc;

    public ConferenciaFiscalController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/v1/viagens/{viagemId}/conferencia-fiscal")
    @PreAuthorize("hasAuthority('FISCAL_GERENCIAR')")
    @Transactional(readOnly = true)
    public Map<String, List<Map<String, Object>>> consultar(@PathVariable UUID viagemId) {
        var grupos = new LinkedHashMap<String, List<Map<String, Object>>>();
        grupos.put("Viagem", jdbc.queryForList("""
            SELECT v.codigo_viagem "Viagem", v.status "Situação", cd.nome "CD de origem",
                   v.data_saida_prevista "Saída prevista", v.data_inicio_real "Saída real",
                   v.distancia_prevista_km "Distância (km)", v.peso_total_kg "Peso (kg)",
                   v.volume_total_m3 "Volume (m³)", m.nome "Condutor", m.cpf "CPF", m.tipo_vinculo "Vínculo"
            FROM viagem v LEFT JOIN motorista m ON m.id_motorista=v.id_motorista
            LEFT JOIN centro_distribuicao cd ON cd.id_cd=v.id_cd_origem WHERE v.public_id=?
            """, viagemId));
        if (grupos.get("Viagem").isEmpty()) throw new NaoEncontradoException("Viagem não encontrada");
        grupos.put("Estabelecimento de origem", jdbc.queryForList("""
            SELECT t.razao_social "Transportadora", e.nome "Estabelecimento", e.cnpj "CNPJ",
                   e.inscricao_estadual "IE", t.rntrc "RNTRC", d.logradouro "Logradouro", d.numero "Número",
                   d.complemento "Complemento", d.bairro "Bairro", d.cidade "Município", d.uf "UF",
                   d.codigo_ibge "IBGE", d.cep "CEP"
            FROM viagem v JOIN centro_distribuicao c ON c.id_cd=v.id_cd_origem
            JOIN estabelecimento e ON e.id_estabelecimento=c.id_estabelecimento
            LEFT JOIN transportadora t ON t.id_transportadora=e.id_transportadora
            LEFT JOIN endereco d ON d.id_endereco=e.id_endereco WHERE v.public_id=?
            """, viagemId));
        grupos.put("Pedidos", jdbc.queryForList("""
            SELECT p.numero_pedido "Pedido", c.razao_social "Embarcador", c.cnpj "CNPJ",
                   p.tomador "Tomador", p.tipo_carga "Carga", p.peso_total_kg "Peso (kg)",
                   p.volume_total_m3 "Volume (m³)", p.janela_entrega_inicio "Entrega a partir de",
                   p.janela_entrega_fim "Entrega até"
            FROM viagem v JOIN viagem_pedido vp ON vp.id_viagem=v.id_viagem AND vp.ativo
            JOIN pedido_transporte p ON p.id_pedido=vp.id_pedido
            LEFT JOIN cliente_embarcador c ON c.id_cliente=p.id_cliente WHERE v.public_id=? ORDER BY 1
            """, viagemId));
        grupos.put("Partes", jdbc.queryForList("""
            SELECT p.numero_pedido "Pedido", x.papel "Papel", r.nome "Nome", r.documento "CPF/CNPJ",
                   r.inscricao_estadual "IE", d.logradouro "Logradouro", d.numero "Número",
                   d.complemento "Complemento", d.bairro "Bairro", d.cidade "Município", d.uf "UF",
                   d.codigo_ibge "IBGE", d.cep "CEP", r.telefone "Telefone", r.email "E-mail"
            FROM viagem v JOIN viagem_pedido vp ON vp.id_viagem=v.id_viagem AND vp.ativo
            JOIN pedido_transporte p ON p.id_pedido=vp.id_pedido
            CROSS JOIN LATERAL (VALUES ('Remetente',p.id_remetente),('Destinatário',p.id_destinatario),
              ('Tomador',p.id_tomador)) x(papel,id) JOIN parte r ON r.id_parte=x.id
            LEFT JOIN endereco d ON d.id_endereco=r.id_endereco WHERE v.public_id=? ORDER BY 1,2 DESC
            """, viagemId));
        grupos.put("Mercadorias", jdbc.queryForList("""
            SELECT p.numero_pedido "Pedido", i.descricao "Descrição", i.quantidade "Quantidade",
                   i.peso_kg "Peso (kg)", i.volume_m3 "Volume (m³)", i.valor_declarado "Valor declarado (R$)"
            FROM viagem v JOIN viagem_pedido vp ON vp.id_viagem=v.id_viagem AND vp.ativo
            JOIN pedido_transporte p ON p.id_pedido=vp.id_pedido JOIN item_carga i ON i.id_pedido=p.id_pedido
            WHERE v.public_id=? ORDER BY 1,i.id_item
            """, viagemId));
        grupos.put("Percurso", jdbc.queryForList("""
            SELECT coalesce(p.sequencia,p.sequencia_sugerida) "Ordem", p.tipo "Parada",
                   d.cidade "Município", d.uf "UF", d.codigo_ibge "IBGE", d.cep "CEP",
                   d.logradouro "Logradouro", d.numero "Número", d.bairro "Bairro", d.complemento "Complemento"
            FROM viagem v JOIN parada_viagem p ON p.id_viagem=v.id_viagem
            LEFT JOIN endereco d ON d.id_endereco=p.id_endereco WHERE v.public_id=? ORDER BY 1,p.id_parada
            """, viagemId));
        grupos.put("Veículos", jdbc.queryForList("""
            SELECT f.placa "Placa", f.uf_licenciamento "UF", f.renavam "RENAVAM", f.tipo "Tipo",
                   f.marca "Marca", f.modelo "Modelo", f.tipo_rodado "Rodado", f.tipo_carroceria "Carroceria",
                   f.tara_kg "Tara (kg)", f.capacidade_max_kg "Capacidade (kg)", f.capacidade_max_m3 "Capacidade (m³)",
                   f.origem_frota "Frota", pr.nome "Proprietário", pr.documento "CPF/CNPJ", pr.rntrc "RNTRC"
            FROM viagem v JOIN veiculo tr ON tr.id_veiculo=v.id_veiculo
            JOIN veiculo f ON f.id_veiculo IN (tr.id_veiculo,tr.id_veiculo_acoplado)
            LEFT JOIN proprietario_veiculo pr ON pr.id_proprietario=f.id_proprietario
            WHERE v.public_id=? ORDER BY (f.id_veiculo=v.id_veiculo) DESC
            """, viagemId));
        grupos.put("Seguro do veículo", jdbc.queryForList("""
            SELECT f.placa "Placa", s.seguradora "Seguradora", s.numero_apolice "Apólice",
                   s.data_inicio "Início", s.data_vencimento "Vencimento", s.valor_cobertura "Cobertura (R$)"
            FROM viagem v JOIN veiculo tr ON tr.id_veiculo=v.id_veiculo
            JOIN veiculo f ON f.id_veiculo IN (tr.id_veiculo,tr.id_veiculo_acoplado)
            JOIN apolice_seguro s ON s.id_veiculo=f.id_veiculo WHERE v.public_id=? ORDER BY s.data_vencimento DESC
            """, viagemId));
        grupos.put("Documentos vinculados", jdbc.queryForList("""
            SELECT d.tipo "Documento", p.numero_pedido "Pedido", d.modelo "Modelo", d.serie "Série",
                   d.numero "Número", d.chave_acesso "Chave de acesso", d.protocolo_autorizacao "Protocolo",
                   d.status "Situação", d.data_emissao "Emissão", d.valor_total "Total (R$)",
                   CASE WHEN d.id_arquivo_xml IS NULL THEN 'Ausente' ELSE 'Registrado' END "XML"
            FROM viagem v JOIN documento_fiscal d ON d.id_viagem=v.id_viagem OR
              (d.id_viagem IS NULL AND EXISTS (SELECT 1 FROM viagem_pedido vp
               WHERE vp.id_viagem=v.id_viagem AND vp.ativo AND vp.id_pedido=d.id_pedido))
            LEFT JOIN pedido_transporte p ON p.id_pedido=d.id_pedido WHERE v.public_id=? ORDER BY 1,2
            """, viagemId));
        return grupos;
    }
}
