package com.es2.tool_registry.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.es2.tool_registry.model.Tool;
import com.es2.tool_registry.repository.ToolRepository;

@Component
public class ToolInitializer implements CommandLineRunner {

    private final ToolRepository repository;

    public ToolInitializer(ToolRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {

        if (repository.existsByNameIgnoreCase("calculator")) {
            return;
        }

        Tool calculator = new Tool();

        calculator.setName("calculator");
        calculator.setDescription(
                "Executa calculos matematicos simples."
        );
        calculator.setEndpoint("internal://calculator");
        calculator.setMethod("POST");
        calculator.setEnabled(true);

        repository.save(calculator);
    }
}