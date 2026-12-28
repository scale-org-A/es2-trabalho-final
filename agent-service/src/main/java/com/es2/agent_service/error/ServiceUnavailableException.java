package com.es2.agent_service.error;

import java.util.Map;

public class ServiceUnavailableException extends ServiceException {

    public ServiceUnavailableException(String code, String message) {
        this(code, message, Map.of("provider", "ollama"));
    }

    public ServiceUnavailableException(String code, String message, Map<String, Object> details) {
        super(code, message, details);
    }
}
