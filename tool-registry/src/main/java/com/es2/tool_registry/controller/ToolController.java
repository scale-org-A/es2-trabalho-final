package com.es2.tool_registry.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.es2.tool_registry.dto.ToolExecutionRequest;
import com.es2.tool_registry.dto.ToolExecutionResponse;
import com.es2.tool_registry.dto.ToolsResponse;
import com.es2.tool_registry.model.Tool;
import com.es2.tool_registry.service.ToolService;

@RestController
@RequestMapping("/v1/tools")
public class ToolController {

    private final ToolService service;

    public ToolController(ToolService service) {
        this.service = service;
    }

    /*
     * Cadastra uma ferramenta no catálogo.
     */
    @PostMapping
    public Tool create(
            @RequestBody Tool tool) {

        return service.create(tool);
    }

    /*
     * Lista as ferramentas habilitadas no formato
     * público definido pelo contrato.
     */
    @GetMapping
    public ToolsResponse getAll() {
        return service.listAvailableTools();
    }

    /*
     * Busca uma ferramenta pelo identificador UUID.
     */
    @GetMapping("/{id}")
    public Tool getById(
            @PathVariable UUID id) {

        return service.getById(id);
    }

    /*
     * Busca uma ferramenta pelo nome.
     */
    @GetMapping("/name/{name}")
    public Tool getByName(
            @PathVariable String name) {

        return service.getByName(name);
    }

    /*
     * Executa uma ferramenta cadastrada e habilitada.
     */
    @PostMapping("/{toolName}/execute")
    public ToolExecutionResponse execute(
            @PathVariable String toolName,
            @RequestBody ToolExecutionRequest request) {

        return service.execute(
                toolName,
                request
        );
    }

    /*
     * Remove uma ferramenta do catálogo.
     */
    @DeleteMapping("/{id}")
    public void delete(
            @PathVariable UUID id) {

        service.delete(id);
    }
}