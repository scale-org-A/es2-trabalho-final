package com.es2.tool_registry.model;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tools")
public class Tool {

    @Id
    @GeneratedValue
    private UUID id;

    private String name;

    private String description;

    private String endpoint;

    private String method;

    private Boolean enabled;

    /*
     * Construtor vazio exigido pelo JPA/Hibernate.
     */
    public Tool() {
    }

    /*
     * Construtor completo, útil para testes e criação manual.
     */
    public Tool(
            UUID id,
            String name,
            String description,
            String endpoint,
            String method,
            Boolean enabled) {

        this.id = id;
        this.name = name;
        this.description = description;
        this.endpoint = endpoint;
        this.method = method;
        this.enabled = enabled;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}