package com.es2.agent_service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agent")
public class AgentProperties {

    private boolean useMocks = true;
    private String defaultModel = "llama3";
    private int timeoutMs = 5000;
    private boolean llmAvailable = true;
    private String fallbackMessage = "Não consegui acessar o modelo de linguagem agora. Tente novamente em instantes.";

    public boolean isUseMocks() {
        return useMocks;
    }

    public void setUseMocks(boolean useMocks) {
        this.useMocks = useMocks;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(int timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public boolean isLlmAvailable() {
        return llmAvailable;
    }

    public void setLlmAvailable(boolean llmAvailable) {
        this.llmAvailable = llmAvailable;
    }

    public String getFallbackMessage() {
        return fallbackMessage;
    }

    public void setFallbackMessage(String fallbackMessage) {
        this.fallbackMessage = fallbackMessage;
    }
}
