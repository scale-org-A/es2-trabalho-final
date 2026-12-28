package com.es2.tool_registry.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.es2.tool_registry.model.Tool;

public interface ToolRepository
        extends JpaRepository<Tool, UUID> {

    Optional<Tool> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}