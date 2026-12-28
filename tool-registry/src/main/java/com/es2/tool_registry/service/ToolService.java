package com.es2.tool_registry.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.es2.tool_registry.dto.ToolExecutionRequest;
import com.es2.tool_registry.dto.ToolExecutionResponse;
import com.es2.tool_registry.dto.ToolSummaryResponse;
import com.es2.tool_registry.dto.ToolsResponse;
import com.es2.tool_registry.exception.ToolNotFoundException;
import com.es2.tool_registry.exception.ToolUnavailableException;
import com.es2.tool_registry.model.Tool;
import com.es2.tool_registry.repository.ToolRepository;

@Service
public class ToolService {

    private final ToolRepository repository;
    private final CalculatorService calculatorService;

    public ToolService(
            ToolRepository repository,
            CalculatorService calculatorService) {

        this.repository = repository;
        this.calculatorService = calculatorService;
    }

    public Tool create(Tool tool) {

        validateToolForCreation(tool);

        tool.setName(
                tool.getName()
                        .trim()
                        .toLowerCase()
        );

        return repository.save(tool);
    }

    /*
     * Retorna todas as entidades do banco.
     *
     * Esse método pode continuar sendo usado internamente,
     * mas não será retornado diretamente para o agente.
     */
    public List<Tool> getAll() {
        return repository.findAll();
    }

    /*
     * Retorna apenas as ferramentas habilitadas no formato
     * público definido pelo contrato.
     */
    public ToolsResponse listAvailableTools() {

        List<ToolSummaryResponse> availableTools =
                repository.findAll()
                        .stream()
                        .filter(tool ->
                                Boolean.TRUE.equals(
                                        tool.getEnabled()
                                )
                        )
                        .map(this::toSummaryResponse)
                        .toList();

        return new ToolsResponse(availableTools);
    }

    public Tool getById(UUID id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new ToolNotFoundException(
                            "Ferramenta não encontrada para o ID: " + id
                        )
                );
    }

    public Tool getByName(String name) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome da ferramenta deve ser informado."
            );
        }

        return repository
                .findByNameIgnoreCase(name.trim())
                .orElseThrow(() ->
                        new ToolNotFoundException(
                            "Ferramenta não encontrada: " + name
                        )
                );
    }

    /*
     * Localiza a ferramenta cadastrada e encaminha
     * a execução para o serviço correspondente.
     */
    public ToolExecutionResponse execute(
            String toolName,
            ToolExecutionRequest request) {

        Tool tool = getByName(toolName);

        if (!Boolean.TRUE.equals(tool.getEnabled())) {
            throw new ToolUnavailableException(
                    "A ferramenta está desativada: " + toolName
            );
        }

        if ("calculator".equalsIgnoreCase(tool.getName())) {
            return executeCalculator(tool, request);
        }

        throw new ToolUnavailableException(
                "A ferramenta '" + toolName
                        + "' está cadastrada, mas ainda não possui "
                        + "uma implementação para execução."
        );
    }

    private ToolExecutionResponse executeCalculator(
            Tool tool,
            ToolExecutionRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "O corpo da requisição deve ser informado."
            );
        }

        Map<String, Object> input = request.input();

        if (input == null) {
            throw new IllegalArgumentException(
                    "O campo 'input' deve ser informado."
            );
        }

        Object expressionValue =
                input.get("expression");

        if (!(expressionValue instanceof String expression)) {
            throw new IllegalArgumentException(
                    "O campo 'input.expression' deve ser uma string."
            );
        }

        String result =
                calculatorService.calculate(expression);

        return new ToolExecutionResponse(
                tool.getName(),
                result,
                "SUCCESS"
        );
    }

    public void delete(UUID id) {

        if (!repository.existsById(id)) {
            throw new ToolNotFoundException(
                    "Ferramenta não encontrada para o ID: " + id
            );
        }

        repository.deleteById(id);
    }

    /*
     * Converte a entidade do banco para a resposta pública
     * apresentada ao Agent Service.
     */
    private ToolSummaryResponse toSummaryResponse(
            Tool tool) {

        Map<String, String> inputSchema;

        if ("calculator".equalsIgnoreCase(tool.getName())) {
            inputSchema = Map.of(
                    "expression",
                    "string"
            );
        } else {
            inputSchema = Map.of();
        }

        return new ToolSummaryResponse(
                tool.getName(),
                tool.getDescription(),
                inputSchema
        );
    }

    private void validateToolForCreation(Tool tool) {

        if (tool == null) {
            throw new IllegalArgumentException(
                    "Os dados da ferramenta devem ser informados."
            );
        }

        if (tool.getName() == null
                || tool.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "O nome da ferramenta deve ser informado."
            );
        }

        String normalizedName =
                tool.getName().trim();

        if (repository.existsByNameIgnoreCase(normalizedName)) {
            throw new IllegalArgumentException(
                    "Já existe uma ferramenta cadastrada com o nome: "
                            + normalizedName
            );
        }

        if (tool.getDescription() == null
                || tool.getDescription().isBlank()) {

            throw new IllegalArgumentException(
                    "A descrição da ferramenta deve ser informada."
            );
        }

        if (tool.getEnabled() == null) {
            tool.setEnabled(true);
        }
    }
}