package com.translog.iam.api;

import com.translog.iam.application.EstruturaService.DadosSetor;
import com.translog.iam.application.EstruturaService.DadosUnidade;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.translog.iam.application.EstruturaService;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
public class EstruturaController {
    private final EstruturaService service;

    public EstruturaController(EstruturaService service) {
        this.service = service;
    }

    @PostMapping("/setores")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> criarSetor(@Valid @RequestBody DadosSetor dados) {
        return service.setor(null, dados);
    }

    @PutMapping("/setores/{id}")
    public Map<String,Object> editarSetor(@PathVariable Long id, @Valid @RequestBody DadosSetor dados) {
        return service.setor(id, dados);
    }

    @DeleteMapping("/setores/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirSetor(@PathVariable Long id) {
        service.excluirSetor(id);
    }

    @GetMapping("/estabelecimentos/administracao")
    public List<Map<String,Object>> listarUnidades() {
        return service.listar();
    }

    @PostMapping("/estabelecimentos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> criarUnidade(@Valid @RequestBody DadosUnidade dados) {
        return service.unidade(null, dados);
    }

    @PutMapping("/estabelecimentos/{id}")
    public Map<String,Object> editarUnidade(@PathVariable Long id, @Valid @RequestBody DadosUnidade dados) {
        return service.unidade(id, dados);
    }

    @DeleteMapping("/estabelecimentos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirUnidade(@PathVariable Long id) {
        service.excluirUnidade(id);
    }
}
